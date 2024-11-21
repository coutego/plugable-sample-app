(ns pluggable.core
  "Pluggable is a plugin container which supports the creation of plugin
   based architectures in Clojure(Script)."
  (:require [pluggable.container :as c]
            [pluggable.root-plugin :as root]))

(defn load-plugins
  "Load the plugins into the (optional argument, defaulting to '{}')
  initial state 'db', returning the modified state db. This function automatically
  adds the pluggable.root-plugin/plugin to the list of plugins to be loaded in
  the first place. All plugins can, therefore, assume that the root-plugin has been
  loaded."
  [plugins & [db]]
  (c/load-plugins
   (-> [root/plugin]
       (concat plugins)
       vec)
   db))

(def ^:private plugin-register "Holds all the plugins that the systms knows about") ;; FIXME: decide whether to use an atom or a variable that gets redefined or something else

(defmacro defplugin [plugin]
  ;; Check that the plugin is a valid plugin definition (i.e. that it conforms to the malli schema
  ;; Check that the plugins it depends on exist
  ;; Add the plugin (and any dependencies) to the plugin-register)
  ;; If any error ocurred, produce a very user friendly error of what failed)
  ;; If everything went well, then define a 'plugin' var in the namespace of the code calling this function
)
