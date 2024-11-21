(ns pluggable.core
  "Pluggable is a plugin container which supports the creation of plugin
   based architectures in Clojure(Script)."
  (:require [malli.core :as m]
            [malli.error :as me]
            [clojure.string :as str]
            [clojure.string :as str]
            [pluggable.container :as c]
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

(def ^:dynamic plugin-registry 
  "Atom holding all registered plugins"
  (atom {}))

(defn register-plugin!
  "Registers a plugin in the global registry. 
   Validates the plugin and its dependencies before registration.
   Returns the plugin if successful, throws detailed errors if validation fails."
  [plugin]
  (when-let [errors (m/explain c/plugin-schema plugin)]
    (throw (ex-info "Invalid plugin definition" 
                   {:errors (me/humanize errors)
                    :plugin plugin})))
  
  (let [plugin-id (:id plugin)
        deps (:deps plugin)]
    
    ;; Validate dependencies exist
    (when deps
      (doseq [dep deps]
        (when-not (get @plugin-registry dep)
          (throw (ex-info (str "Plugin " plugin-id " depends on non-existent plugin " dep)
                         {:plugin plugin-id
                          :missing-dep dep})))))
    
    ;; Register or re-register the plugin
    (swap! plugin-registry assoc plugin-id plugin)
    
    plugin))

(defmacro defplugin
  "Defines and registers a plugin. The plugin definition must conform to the plugin schema.
   Dependencies are validated against the plugin registry.
   Creates a var named 'plugin' in the current namespace.
   Throws detailed error messages if validation fails."
  [plugin-def]
  (let [deps (get plugin-def :deps)
        converted-deps (when deps
                        (mapv (fn [dep]
                               (if (symbol? dep)
                                 (keyword (namespace dep) (name dep))
                                 dep))
                             deps))
        modified-def (if deps
                      (assoc plugin-def :deps converted-deps)
                      plugin-def)]
    `(try
       (def ~'plugin (register-plugin! ~modified-def))
       (catch Exception e#
         (throw (ex-info "Failed to define plugin"
                        {:plugin ~modified-def
                         :cause (.getMessage e#)}))))))

(defn registered-plugins
  "Returns the list of registered plugins"
  []
  (vals @plugin-registry))

(defn describe-registered-plugins
  "Returns a string containing a Markdown document documenting all registered plugins for humans to read"
  []
  (let [plugins (registered-plugins)]
    (str "# Registered Plugins\n\n"
         (apply str
                (for [plugin plugins]
                  (let [{:keys [id deps extensions]} plugin]
                    (str "## " (name id) "\n\n"
                         (when deps
                           (str "Dependencies: " (str/join ", " (map name deps)) "\n\n"))
                         (when extensions
                           (str "### Extension Points\n\n"
                                (apply str
                                       (for [{:keys [key doc]} extensions]
                                         (str "- `" (name key) "` - " doc "\n")))
                                "\n")))))))))
