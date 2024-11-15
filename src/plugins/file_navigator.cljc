(ns plugins.file-navigator
  "Core file system navigation and management plugin"
  (:require [malli.core :as m]
            [malli.error :as me]))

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
    (assoc db :navigator/handlers handlers-map)))

(defn- process-actions [db actions-lists]
  (let [all-actions (apply concat actions-lists)
        _ (validate-actions all-actions)
        actions-map (reduce (fn [acc action]
                            (assoc acc (:id action) action))
                          {}
                          all-actions)]
    (assoc db :navigator/actions actions-map)))

(defn- process-filters [db filters-lists]
  (let [all-filters (apply concat filters-lists)
        _ (validate-filters all-filters)
        filters-map (reduce (fn [acc filter]
                            (assoc acc (:id filter) filter))
                          {}
                          all-filters)]
    (assoc db :navigator/filters filters-map)))

(defn- process-sorters [db sorters-lists]
  (let [all-sorters (apply concat sorters-lists)
        _ (validate-sorters all-sorters)
        sorters-map (reduce (fn [acc sorter]
                            (assoc acc (:id sorter) sorter))
                          {}
                          all-sorters)]
    (assoc db :navigator/sorters sorters-map)))

(def plugin
  {:id :file-navigator

   :extensions
   [{:key :navigator/handlers
     :handler process-handlers
     :doc "List of filesystem handlers (local, network, virtual)"
     :spec [:sequential handler-schema]}

    {:key :navigator/actions
     :handler process-actions
     :doc "List of file/directory actions"
     :spec [:sequential action-schema]}

    {:key :navigator/filters
     :handler process-filters
     :doc "List of file filtering rules"
     :spec [:sequential filter-schema]}

    {:key :navigator/sorters
     :handler process-sorters
     :doc "List of custom sorting definitions"
     :spec [:sequential sorter-schema]}]})
