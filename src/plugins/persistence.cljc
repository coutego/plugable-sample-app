(ns plugins.persistence
  "Plugin that provides key-value storage capabilities for plugins"
  (:require [malli.core :as m]
            [malli.error :as me]))

;; Malli schemas for query validation
(def query-schema
  [:map
   [:name keyword?]
   [:query fn?]
   [:doc {:optional true} string?]])

(def queries-schema
  [:sequential query-schema])

;; Validation functions
(defn- validate-queries
  "Validates a collection of query definitions against the schema"
  [queries]
  (when-let [errors (m/explain queries-schema queries)]
    (let [human-errors (me/humanize errors)]
      (throw (ex-info "Invalid query definitions"
                     {:errors human-errors})))))

;; Storage implementation
(defn create-storage []
  (atom {}))

(defn plugin-storage
  "Creates or gets a plugin's storage namespace"
  [storage plugin-id]
  (if-not (get @storage plugin-id)
    (swap! storage assoc plugin-id {}))
  (get @storage plugin-id))

(defn store-value!
  "Stores a value in the plugin's storage namespace"
  [storage plugin-id key value]
  (swap! storage update plugin-id assoc key value)
  value)

(defn get-value
  "Retrieves a value from the plugin's storage namespace"
  [storage plugin-id key]
  (get-in @storage [plugin-id key]))

(defn remove-value!
  "Removes a value from the plugin's storage namespace"
  [storage plugin-id key]
  (swap! storage update plugin-id dissoc key)
  nil)

(defn clear-storage!
  "Clears all values for a plugin"
  [storage plugin-id]
  (swap! storage assoc plugin-id {})
  nil)

;; Query system
(defn- process-queries
  "Processes persistence/queries extension point values"
  [db queries-lists]
  (let [all-queries (apply concat queries-lists)
        _ (validate-queries all-queries)
        queries-map (reduce (fn [acc query]
                            (let [name (:name query)]
                              (if (contains? acc name)
                                (throw (ex-info (str "Duplicate query name: " name)
                                              {:query query}))
                                (assoc acc name query))))
                          {}
                          all-queries)]
    (-> db
        (assoc :persistence/queries queries-map)
        (update-in [:beans] (fn [bs] (assoc bs :persistence/queries [:= queries-map]))))))

(defn execute-query
  "Executes a named query against the storage"
  [queries storage query-name & args]
  (if-let [query-def (get queries query-name)]
    (apply (:query query-def) storage args)
    (throw (ex-info (str "Unknown query: " query-name)
                   {:query-name query-name}))))

;; Plugin definition
(def plugin
  {:id :persistence-plugin
   
   :extensions [{:key :persistence/queries
                 :handler process-queries
                 :doc "List of custom query definitions that can be executed against the storage"}]

   :beans {:persistence/storage [:= (create-storage)]
           
           :persistence/store [store-value! 
                             :persistence/storage 
                             '?plugin-id 
                             '?key 
                             '?value]
           
           :persistence/get [get-value 
                           :persistence/storage 
                           '?plugin-id 
                           '?key]
           
           :persistence/remove [remove-value! 
                              :persistence/storage 
                              '?plugin-id 
                              '?key]
           
           :persistence/clear [clear-storage! 
                             :persistence/storage 
                             '?plugin-id]
           
           :persistence/execute-query [execute-query 
                                     :persistence/queries 
                                     :persistence/storage 
                                     '?query-name 
                                     '?args]}

   ;; Example built-in queries
   :persistence/queries 
   [{:name :list-keys
     :doc "Lists all keys for a plugin"
     :query (fn [storage plugin-id]
              (keys (get @storage plugin-id)))}
    
    {:name :count-entries
     :doc "Counts number of entries for a plugin"
     :query (fn [storage plugin-id]
              (count (get @storage plugin-id)))}
    
    {:name :search
     :doc "Searches for values matching a predicate"
     :query (fn [storage plugin-id pred]
              (->> (get @storage plugin-id)
                   (filter #(pred (second %)))
                   (into {})))}]})
