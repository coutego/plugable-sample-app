(ns plugins.git-status
  "Plugin that provides git status integration"
  (:require [clojure.java.shell :refer [sh]]
            [clojure.string :as str]
            [clojure.java.io :as io]
            [pluggable.core :refer [defplugin]]
            [plugins.file-details :as details]))

(def ^:private git-root-cache (atom {}))
(def ^:private status-cache (atom {}))

(defn- find-git-root [path]
  (let [parent-path (if (.isDirectory (io/file path))
                      path
                      (.getParent (io/file path)))]
    (if-let [cached (get @git-root-cache parent-path)]
      cached
      (let [root (loop [f (io/file parent-path)]
                   (when f
                     (if (.exists (io/file f ".git"))
                       (.getAbsolutePath f)
                       (recur (.getParentFile f)))))]
        (swap! git-root-cache assoc parent-path root)
        root))))

(defn- get-git-status-map [git-root]
  (let [now (System/currentTimeMillis)
        cache (get @status-cache git-root)]
    (if (and cache (< (- now (:timestamp cache)) 2000))
      (:data cache)
      (let [{:keys [exit out]} (sh "git" "status" "--porcelain" :dir git-root)]
        (if (zero? exit)
          (let [data (into {}
                           (for [line (str/split-lines out)
                                 :when (>= (count line) 3)
                                 :let [status (subs line 0 2)
                                       rel-path (subs line 3)
                                       abs-path (.getAbsolutePath (io/file git-root rel-path))]]
                             [abs-path status]))]
            (swap! status-cache assoc git-root {:timestamp now :data data})
            data)
          {})))))

(defn- render-git-status [entry]
  (if (= (:name entry) "../")
    ""
    (if-let [git-root (find-git-root (:path entry))]
      (let [status-map (get-git-status-map git-root)
            status (get status-map (:path entry))]
        (if (str/blank? status) "  " status))
      "  ")))

(def git-column
  {:id :git-status
   :header "Git"
   :width 4
   :render render-git-status})

(defplugin
  {:id :git-status
   :deps [details/plugin]
   :navigator-ui/columns [git-column]})
