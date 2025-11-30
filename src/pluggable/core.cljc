(ns pluggable.core
  "Pluggable is a plugin container which supports the creation of plugin
   based architectures in Clojure(Script)."
  (:require [pluggable.container :as c]
            [pluggable.root-plugin :as root]
            [clojure.string :as string]))

(defonce plugin-registry (atom {}))

(defn registered-plugins []
  (vals @plugin-registry))

(defn register-plugin! [plugin]
  (swap! plugin-registry assoc (:id plugin) plugin))

(defmacro defplugin [plugin-map]
  `(let [p# ~plugin-map]
     (when-not (:id p#)
       (throw (ex-info "Plugin must have an :id" {:plugin p#})))
     (def ~'plugin p#)
     (register-plugin! p#)))

(defn describe-registered-plugins []
  (let [plugins (registered-plugins)
        header "# Registered Plugins\n\n"
        body (map (fn [p]
                    (str "## " (:id p) "\n"
                         (when (:doc p) (str (:doc p) "\n"))
                         (when (:extensions p)
                           (str "\n### Extensions\n"
                                (string/join "" 
                                  (map (fn [ext] 
                                         (str "- " (:key ext) ": " (:doc ext) "\n")) 
                                       (:extensions p)))))
                         "\n"))
                  plugins)]
    (str header (string/join "" body))))

(defn load-plugins
  "Load the plugins into the (optional argument, defaulting to '{}')
  initial state 'db', returning the modified state db. This function automatically
  adds the pluggable.root-plugin/plugin to the list of plugins to be loaded in
  the first place. All plugins can, therefore, assume that the root-plugin has been
  loaded."
  [plugins & [db]]
  (when-not (vector? plugins)
    (throw (ex-info "pluggable.core/load-plugins: plugins need to be passed as a vector"
                    {:cause "pluggable.core/load-plugins: plugins need to be passed as a vector"})))
  (c/load-plugins
   (-> [root/plugin]
       (concat plugins)
       vec)
   db))
