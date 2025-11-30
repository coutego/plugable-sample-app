(ns plugins.help
  "Plugin that manages application help system"
  (:require [malli.core :as m]
            [malli.error :as me]))

(def help-topic-schema
  [:map
   [:id keyword?]
   [:title string?]
   [:content string?]
   [:category {:optional true} keyword?]])

(def help-category-schema  
  [:map
   [:id keyword?]
   [:name string?]
   [:description {:optional true} string?]])

(defn- validate-topics [topics]
  (when-let [errors (m/explain [:sequential help-topic-schema] topics)]
    (throw (ex-info "Invalid help topics" 
                   {:errors (me/humanize errors)}))))

(defn- validate-categories [categories]
  (when-let [errors (m/explain [:sequential help-category-schema] categories)]
    (throw (ex-info "Invalid help categories"
                   {:errors (me/humanize errors)}))))

(defn- process-help-topics [db topics-lists]
  (let [all-topics (apply concat topics-lists)
        _ (validate-topics all-topics)
        topics-map (reduce (fn [acc topic]
                           (assoc acc (:id topic) topic))
                         {}
                         all-topics)]
    (assoc db :help/topics topics-map)))

(defn- process-help-categories [db categories-lists]
  (let [all-categories (apply concat categories-lists)
        _ (validate-categories all-categories)
        categories-map (reduce (fn [acc category]
                               (assoc acc (:id category) category))
                             {}
                             all-categories)]
    (assoc db :help/categories categories-map)))

(defn- process-help-topics [db topics-lists]
  (let [all-topics (apply concat topics-lists)
        _ (validate-topics all-topics)
        topics-map (reduce (fn [acc topic]
                           (assoc acc (:id topic) topic))
                         {}
                         all-topics)]
    (assoc db :help/topics topics-map)))

(defn- process-help-categories [db categories-lists]
  (let [all-categories (apply concat categories-lists)
        _ (validate-categories all-categories)
        categories-map (reduce (fn [acc category]
                               (assoc acc (:id category) category))
                             {}
                             all-categories)]
    (assoc db :help/categories categories-map)))

(def plugin
  {:id :help-plugin

   :extensions
   [{:key :help/topics
     :handler process-help-topics
     :doc "List of help topics with content and metadata"}
    
    {:key :help/categories
     :handler process-help-categories  
     :doc "List of help category definitions"}]

   :help/topics
   [{:id :help/overview
     :title "Help System"
     :content "The help system provides documentation and guides for using the application.
               Topics are organized into categories and can be searched and browsed."}]

   :help/categories
   [{:id :help/general
     :name "General"
     :description "General help topics and getting started guides"}]})
