(ns plugins.file-viewer
  "Plugin for viewing file contents"
  (:require [malli.core :as m]
            [malli.error :as me]
            [pluggable.core :refer [defplugin]]
            [plugins.shell-tui :as shell]
            [clojure.string :as str]))

(def viewer-handler-schema
  [:map
   [:id keyword?]
   [:name string?]
   [:supports? fn?]
   [:render fn?]])

(defn- validate-handlers [handlers]
  (when-let [errors (m/explain [:sequential viewer-handler-schema] handlers)]
    (throw (ex-info "Invalid viewer handlers" {:errors (me/humanize errors)}))))

(defn- process-handlers [db handlers-lists]
  (let [all-handlers (apply concat handlers-lists)
        _ (validate-handlers all-handlers)
        handlers-map (reduce (fn [acc handler]
                               (assoc acc (:id handler) handler))
                             {}
                             all-handlers)]
    (-> db
        (assoc :viewer/handlers handlers-map)
        (update :beans assoc :viewer/handlers [:= handlers-map]))))

(defn default-text-viewer [screen section entry shell-state]
  (let [content (try (slurp (:path entry)) (catch Exception _ "Error reading file"))
        lines (str/split-lines content)
        {:keys [height]} (get (shell/get-section-dimensions screen) section)
        scroll-offset (:scroll-offset @shell-state)]
    (shell/clear-section! screen section)
    (doseq [[i line] (map-indexed vector (take height (drop scroll-offset lines)))]
      (shell/write-line-in-section! screen section line :row i))
    screen))

(def text-viewer
  {:id :text-viewer
   :name "Text Viewer"
   :supports? (constantly true)
   :render default-text-viewer})

(defn render-view [handlers screen section entry shell-state]
  (let [viewer (or (some (fn [h] (when ((:supports? h) entry) h)) (vals handlers))
                   text-viewer)]
    ((:render viewer) screen section entry shell-state)))

(def plugin
  {:id :file-viewer
   :extensions [{:key :viewer/handlers
                 :handler process-handlers
                 :doc "List of file viewer handlers"}]
   :viewer/handlers [text-viewer]
   :beans {:viewer/render-view
           {:constructor [(fn [handlers] (partial render-view handlers))
                          :viewer/handlers]}}})
