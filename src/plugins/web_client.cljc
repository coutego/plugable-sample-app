(ns plugins.web-client
  "Plugin that provides a web client with a reagent component for the root content"
  (:require [reagent.core :as r]))

;; Extension point handlers
(defn- root-content-handler [db values]
  (if (empty? values)
    db
    (assoc db :web-client/root-content (r/atom (last values)))))

;; Reagent component
(defn root-component []
  (fn []
    (when-let [root-content (get @pluggable-injectable.core/cached-container :web-client/root-content)]
      [:div (@root-content)])))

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
