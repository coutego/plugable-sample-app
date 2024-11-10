(ns example
  "Example plugin that uses the configuration plugin")

(def example-plugin
  {:id :example
   :deps [:config-plugin]})
