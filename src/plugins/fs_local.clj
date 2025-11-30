(ns plugins.fs-local
  "Plugin that provides a local filesystem handler"
  (:require [clojure.java.io :as io]
            [pluggable.core :as p :refer [defplugin]]
            [plugins.file-navigator :as nav]))

(defn- file->map [f]
  {:name (.getName f)
   :path (.getAbsolutePath f)
   :dir? (.isDirectory f)
   :size (.length f)
   :last-modified (.lastModified f)})

(defn list-files [path]
  (let [f (io/file path)]
    (if (and (.exists f) (.isDirectory f))
      (mapv file->map (.listFiles f))
      [])))

(defn supports? [path]
  ;; Local FS supports string paths that don't look like URLs of other protocols
  ;; or file:// URLs
  (and (string? path)
       (or (not (re-matches #"^[a-z]+://.*" path))
           (re-matches #"^file://.*" path))))

(def local-fs-handler
  {:id :local-fs
   :name "Local Filesystem"
   :handler list-files
   :supports? supports?})

(defplugin
  {:id :fs-local-plugin
   :deps [nav/plugin]
   :navigator/handlers [local-fs-handler]})
