(ns plugins.config
  "Plugin that manages application and plugin configuration settings"
  (:require [malli.core :as m]
            [malli.error :as me]
            [plugins.persistence :as persistence]))

;; Malli schemas for configuration settings validation
(def setting-schema
  [:map
   [:name keyword?]
   [:type [:enum :text :integer :number :choice]]
   [:choices {:optional true} [:sequential any?]]
   [:validator {:optional true} fn?]])

(def settings-schema
  [:sequential setting-schema])

(defn- validate-setting-value
  "Validates a value against a setting definition"
  [setting-def value]
  (let [{:keys [type choices validator]} setting-def]
    (cond
      ;; First check custom validator if present
      (and validator (fn? validator))
      (let [result (validator value)]
        (when (string? result) ; validator returned error message
          (throw (ex-info (str "Invalid value for setting: " result)
                         {:setting setting-def :value value}))))

      ;; Then check type-specific validations
      (= type :integer)
      (when-not (integer? value)
        (throw (ex-info "Value must be an integer"
                       {:setting setting-def :value value})))

      (= type :number)
      (when-not (number? value)
        (throw (ex-info "Value must be a number"
                       {:setting setting-def :value value})))

      (= type :choice)
      (when-not (contains? (set choices) value)
        (throw (ex-info (str "Value must be one of: " (pr-str choices))
                       {:setting setting-def :value value})))

      (= type :text)
      (when-not (string? value)
        (throw (ex-info "Value must be a string"
                       {:setting setting-def :value value}))))))

(defn- validate-settings
  "Validates a collection of settings against the schema"
  [settings]
  (when-let [errors (m/explain settings-schema settings)]
    (let [human-errors (me/humanize errors)]
      (throw (ex-info "Invalid settings configuration"
                     {:errors human-errors})))))

(defn- process-settings
  "Processes settings extension point values"
  [db settings-lists]
  (let [all-settings (apply concat settings-lists)
        _ (validate-settings all-settings)  ; Validate all settings against schema
        settings-map (reduce (fn [acc setting]
                             (let [name (:name setting)]
                               (if (contains? acc name)
                                 (throw (ex-info (str "Duplicate setting name: " name)
                                               {:setting setting}))
                                 (assoc acc name setting))))
                           {}
                           all-settings)]
    (-> db
        (assoc :config/settings settings-map)
        (update-in [:beans] (fn [bs] (assoc bs :config/settings [:= settings-map]))))))

(defn get-setting
  "Retrieves a configuration setting value.
   If no value is set, returns nil."
  [settings store-get plugin-id setting-key]
  (if-let [setting-def (get settings setting-key)]
    (store-get plugin-id setting-key)
    (throw (ex-info (str "Unknown setting: " setting-key)
                   {:setting-key setting-key}))))

(defn set-setting!
  "Sets a configuration setting value after validating it against the setting definition.
   Returns the new value if successful, throws an exception if validation fails."
  [settings store-set plugin-id setting-key value]
  (if-let [setting-def (get settings setting-key)]
    (do
      (validate-setting-value setting-def value)
      (store-set plugin-id setting-key value))
    (throw (ex-info (str "Unknown setting: " setting-key)
                   {:setting-key setting-key :value value}))))

(defn clear-settings!
  "Clears all settings for a plugin"
  [clear-store plugin-id]
  (clear-store plugin-id))

(def plugin
  {:id :config-plugin
   :deps [plugins.persistence/plugin] ; Specify deps as a vector with one element

   ;; Define the settings extension point
   :extensions [{:key :config/settings
                :handler process-settings
                :doc "List of configuration settings, each with name, type, and optional validator/choices"}]

   ;; Define our persistence queries
   :persistence/queries
   [{:name :list-settings
     :doc "Lists all settings for a plugin"
     :query (fn [storage plugin-id]
              (keys (get @storage plugin-id)))}

    {:name :settings-count
     :doc "Counts number of settings for a plugin"
     :query (fn [storage plugin-id]
              (count (get @storage plugin-id)))}]

   ;; Define the configuration beans that use persistence
   :beans
   {:config/get-setting [get-setting
                        :config/settings
                        :persistence/get
                        '?plugin-id
                        '?key]

    :config/set-setting [set-setting!
                        :config/settings
                        :persistence/store
                        '?plugin-id
                        '?key
                        '?value]}
   :config/settings [{:name :foo :type :text}]})
