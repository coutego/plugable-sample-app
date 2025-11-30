(ns plugins.file-navigator
  "Core file system navigation and management plugin"
  (:require [malli.core :as m]
            [malli.error :as me]
            [pluggable.core :refer [defplugin]]
            [clojure.java.io :as io]
            [clojure.string :as str]))

(def handler-schema
  [:map
   [:id keyword?]
   [:name string?]
   [:handler fn?]
   [:supports? fn?]])

(def action-schema
  [:map
   [:id keyword?]
   [:name string?]
   [:action fn?]
   [:enabled? {:optional true} fn?]])

(def filter-schema
  [:map
   [:id keyword?]
   [:name string?]
   [:predicate fn?]])

(def sorter-schema
  [:map
   [:id keyword?]
   [:name string?]
   [:comparator fn?]])

(defn- validate-handlers [handlers]
  (when-let [errors (m/explain [:sequential handler-schema] handlers)]
    (throw (ex-info "Invalid handlers" {:errors (me/humanize errors)}))))

(defn- validate-actions [actions]
  (when-let [errors (m/explain [:sequential action-schema] actions)]
    (throw (ex-info "Invalid actions" {:errors (me/humanize errors)}))))

(defn- validate-filters [filters]
  (when-let [errors (m/explain [:sequential filter-schema] filters)]
    (throw (ex-info "Invalid filters" {:errors (me/humanize errors)}))))

(defn- validate-sorters [sorters]
  (when-let [errors (m/explain [:sequential sorter-schema] sorters)]
    (throw (ex-info "Invalid sorters" {:errors (me/humanize errors)}))))

(defn- process-handlers [db handlers-lists]
  (let [all-handlers (apply concat handlers-lists)
        _ (validate-handlers all-handlers)
        handlers-map (reduce (fn [acc handler]
                             (assoc acc (:id handler) handler))
                           {}
                           all-handlers)]
    (-> db
        (assoc :navigator/handlers handlers-map)
        (update :beans assoc :navigator/handlers [:= handlers-map]))))

(defn- process-actions [db actions-lists]
  (let [all-actions (apply concat actions-lists)
        _ (validate-actions all-actions)
        actions-map (reduce (fn [acc action]
                            (assoc acc (:id action) action))
                          {}
                          all-actions)]
    (-> db
        (assoc :navigator/actions actions-map)
        (update :beans assoc :navigator/actions [:= actions-map]))))

(defn- process-filters [db filters-lists]
  (let [all-filters (apply concat filters-lists)
        _ (validate-filters all-filters)
        filters-map (reduce (fn [acc filter]
                            (assoc acc (:id filter) filter))
                          {}
                          all-filters)]
    (-> db
        (assoc :navigator/filters filters-map)
        (update :beans assoc :navigator/filters [:= filters-map]))))

(defn- process-sorters [db sorters-lists]
  (let [all-sorters (apply concat sorters-lists)
        _ (validate-sorters all-sorters)
        sorters-map (reduce (fn [acc sorter]
                            (assoc acc (:id sorter) sorter))
                          {}
                          all-sorters)]
    (-> db
        (assoc :navigator/sorters sorters-map)
        (update :beans assoc :navigator/sorters [:= sorters-map]))))

;; State management

(defn get-handler [handlers path]
  (some (fn [[_ handler]]
          (when ((:supports? handler) path)
            handler))
        handlers))

(defn load-path! [state handlers path]
  (if-let [handler (get-handler handlers path)]
    (let [files ((:handler handler) path)
          sorted-files (sort-by :name files)
          parent (.getParent (io/file path))
          entries (if parent
                    (into [{:name "../" :path parent :dir? true :size 0 :last-modified 0}] sorted-files)
                    (vec sorted-files))]
      (swap! state assoc
             :current-path path
             :all-entries entries
             :entries entries
             :selected-index 0
             :scroll-offset 0
             :viewing-entry nil
             :search-mode? false
             :search-query ""))
    (println "No handler for path:" path)))

(defn refresh-path! [state handlers]
  (load-path! state handlers (:current-path @state)))

(defn update-filter! [state query]
  (let [{:keys [all-entries]} @state
        filtered (if (empty? query)
                   all-entries
                   (filterv (fn [e] 
                              (or (= (:name e) "../") 
                                  (str/includes? (str/lower-case (:name e)) (str/lower-case query))))
                            all-entries))]
    (swap! state assoc 
           :entries filtered
           :selected-index 0
           :scroll-offset 0
           :search-query query)))

(defn navigate-into [state handlers]
  (let [{:keys [entries selected-index]} @state
        selected (get entries selected-index)]
    (when selected
      (if (:dir? selected)
        (load-path! state handlers (:path selected))
        (swap! state assoc :viewing-entry selected)))))

(defn navigate-back [state handlers]
  (let [{:keys [current-path viewing-entry]} @state]
    (if viewing-entry
      (swap! state assoc :viewing-entry nil)
      (let [parent (.getParent (io/file current-path))]
        (when parent
          (load-path! state handlers parent))))))

(defn init-navigator [handlers]
  (let [start-path (.getCanonicalPath (io/file "."))
        state (atom {:current-path start-path
                     :entries []
                     :all-entries []
                     :selected-index 0
                     :scroll-offset 0
                     :viewing-entry nil
                     :search-mode? false
                     :search-query ""})]
    (load-path! state handlers start-path)
    state))

;; Command factories
(defn create-refresh-command [state handlers]
  {:id :navigator/refresh
   :name "Refresh"
   :action #(refresh-path! state handlers)})

(defn create-root-command [state handlers]
  {:id :navigator/go-to-root
   :name "Go to Root"
   :action #(load-path! state handlers "/")})

(def plugin
  {:id :file-navigator

   :extensions
   [{:key :navigator/handlers
     :handler process-handlers
     :doc "List of filesystem handlers (local, network, virtual)"}

    {:key :navigator/actions
     :handler process-actions
     :doc "List of file/directory actions"}

    {:key :navigator/filters
     :handler process-filters
     :doc "List of file filtering rules"}

    {:key :navigator/sorters
     :handler process-sorters
     :doc "List of custom sorting definitions"}]
   
   :beans
   {:navigator/state
    {:constructor [init-navigator :navigator/handlers]}

    :navigator/load-path!
    {:constructor [(fn [state handlers] (partial load-path! state handlers))
                   :navigator/state
                   :navigator/handlers]}
    
    :navigator/refresh-path!
    {:constructor [(fn [state handlers] (partial refresh-path! state handlers))
                   :navigator/state
                   :navigator/handlers]}
    
    :navigator/update-filter!
    {:constructor [(fn [state] (partial update-filter! state))
                   :navigator/state]}
    
    :navigator/navigate-into
    {:constructor [(fn [state handlers] (partial navigate-into state handlers))
                   :navigator/state
                   :navigator/handlers]}

    :navigator/navigate-back
    {:constructor [(fn [state handlers] (partial navigate-back state handlers))
                   :navigator/state
                   :navigator/handlers]}
    
    :navigator/refresh-command
    {:constructor [create-refresh-command :navigator/state :navigator/handlers]}
    
    :navigator/root-command
    {:constructor [create-root-command :navigator/state :navigator/handlers]}}
   
   :shell/commands [:navigator/refresh-command :navigator/root-command]})
