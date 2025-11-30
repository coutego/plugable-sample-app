(ns plugins.navigator-ui
  "Plugin that provides the UI for the file navigator"
  (:require [plugins.shell-tui :as shell]
            [plugins.fs-local :as fs]
            [pluggable.core :refer [defplugin]]))

(defn- render-file-list [screen state]
  (let [files (fs/list-files ".")
        {:keys [height]} (:main (shell/get-section-dimensions screen))
        visible-files (take height files)]
    (shell/clear-section! screen :main)
    (doseq [[i f] (map-indexed vector visible-files)]
      (shell/write-line-in-section! screen :main (:name f) :row i))
    screen))

(defplugin
  {:id :navigator-ui
   :deps [:shell-tui :fs-local-plugin]
   :shell-tui/main-renderer render-file-list})
