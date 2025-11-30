(ns plugins.file-details
  "Plugin that provides columns for file details in the navigator"
  (:require [malli.core :as m]
            [malli.error :as me]
            [pluggable.core :refer [defplugin]]
            [clojure.string :as str]
            [clojure.java.io :as io])
  (:import [java.nio.file Files LinkOption]
           [java.nio.file.attribute PosixFilePermissions]))

(def column-schema
  [:map
   [:id keyword?]
   [:header string?]
   [:width integer?]
   [:render fn?]])

(defn- validate-columns [columns]
  (when-let [errors (m/explain [:sequential column-schema] columns)]
    (throw (ex-info "Invalid columns" {:errors (me/humanize errors)}))))

(defn- process-columns [db columns-lists]
  (let [all-columns (apply concat columns-lists)
        _ (validate-columns all-columns)
        ;; Keep order but remove duplicates by ID
        columns (reduce (fn [acc col]
                          (if (some #(= (:id %) (:id col)) acc)
                            acc
                            (conj acc col)))
                        []
                        all-columns)]
    (-> db
        (assoc :navigator-ui/columns columns)
        (update :beans assoc :navigator-ui/columns [:= columns]))))

;; Column Implementations

(defn format-size [size]
  (cond
    (< size 1024) (str size " B")
    (< size (* 1024 1024)) (format "%.1f KB" (/ size 1024.0))
    (< size (* 1024 1024 1024)) (format "%.1f MB" (/ size 1024.0 1024.0))
    :else (format "%.1f GB" (/ size 1024.0 1024.0 1024.0))))

(defn render-size [entry]
  (if (:dir? entry)
    "<DIR>"
    (format-size (:size entry))))

(defn get-permissions [path]
  (try
    (let [path-obj (.toPath (io/file path))]
      (PosixFilePermissions/toString (Files/getPosixFilePermissions path-obj (make-array LinkOption 0))))
    (catch Exception _ "---------")))

(defn render-permissions [entry]
  (if (= (:name entry) "../")
    ""
    (get-permissions (:path entry))))

(def size-column
  {:id :size
   :header "Size"
   :width 10
   :render render-size})

(def permissions-column
  {:id :permissions
   :header "Permissions"
   :width 12
   :render render-permissions})

(defplugin
  {:id :file-details
   :extensions [{:key :navigator-ui/columns
                 :handler process-columns
                 :doc "List of columns to display in the file navigator"}]
   
   :navigator-ui/columns [size-column permissions-column]})
