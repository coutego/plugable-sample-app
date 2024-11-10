(ns plugins.config
  "Plugin that manages application and plugin configuration settings"
  (:require [malli.core :as m]
            [malli.error :as me]
            [plugins.config :as config]))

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
  [settings settings-atom setting-key]

  (if (get-in settings [setting-key])
    (get @settings-atom setting-key)
    (throw (ex-info (str "Unknown setting: " setting-key)
                   {:setting-key setting-key}))))

(defn set-setting
  "Sets a configuration setting value after validating it against the setting definition.
   Returns the new value if successful, throws an exception if validation fails."
  [settings setting-atom setting-key value]
  (if-let [setting-def (get-in settings [setting-key])]
    (do
      (validate-setting-value setting-def value)
      (swap! setting-atom assoc setting-key value)
      value)
    (throw (ex-info (str "Unknown setting: " setting-key)
                   {:setting-key setting-key :value value}))))

(def plugin
  {:id :config-plugin

   :extensions [{:key :config/settings
                 :handler process-settings
                 :doc "List of configuration settings, each with name, type, and optional validator/choices"}]

   :beans {:config/values [:= (atom {})]
           :config/get-setting [get-setting :config/settings :config/values '?key]
           :config/set-setting [set-setting :config/settings :config/values '?key '?value]}
   :config/settings [{:name :foo :type :text}]})
