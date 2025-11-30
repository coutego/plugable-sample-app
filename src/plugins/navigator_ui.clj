(ns plugins.navigator-ui
  "Plugin that provides the UI for the file navigator"
  (:require [plugins.shell-tui :as shell]
            [plugins.file-navigator :as nav]
            [pluggable.core :refer [defplugin]]))

(defn- render-file-list [nav-state screen shell-state]
  (let [{:keys [entries selected-index]} @nav-state
        {:keys [height]} (:main (shell/get-section-dimensions screen))
        ;; Simple scrolling logic: keep selected index visible
        ;; For now, just take first N
        visible-entries (take height entries)]
    (shell/clear-section! screen :main)
    (doseq [[i f] (map-indexed vector visible-entries)]
      (let [prefix (if (= i selected-index) "> " "  ")
            text (str prefix (:name f))]
        (shell/write-line-in-section! screen :main text :row i)))
    screen))

(defn create-main-renderer [nav-state]
  (partial render-file-list nav-state))

(defplugin
  {:id :navigator-ui
   :deps [shell/plugin nav/plugin]
   :beans
   {:navigator-ui/renderer-factory
    {:constructor [create-main-renderer :navigator/state]}}
   
   :shell-tui/main-renderer [:navigator-ui/renderer-factory]})
