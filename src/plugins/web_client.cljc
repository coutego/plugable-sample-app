(ns plugins.web-client
  "Plugin that provides a web client with a reagent component for the root content"
  (:require [reagent.core :as r]))

;; Extension point handlers
(defn- root-content-handler [db values]
  (if (empty? values)
    db
    (assoc db :web-client/root-content (last values))))

;; Reagent component
(defn root-component []
  (let [content (r/atom nil)]
    (fn []
      (when-let [root-content (r/atom (get @content :web-client/root-content))]
        (when-let [content-fn @root-content]
          [:div (content-fn)])))))

;; Plugin definition
(def plugin
  {:id :web-client-plugin

   :extensions
   [{:key :web-client/root-content
     :handler root-content-handler
     :doc "Function that returns a reagent reactive atom to be used as the base for the reagent component"
     :spec fn?}]

   :beans
   {:web-client/root-component
    {:constructor [(fn [] (root-component))]}
    :web-client/content
    {:constructor [(fn [] content)]}}})
