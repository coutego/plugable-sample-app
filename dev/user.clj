(ns user
  (:require [clojure.tools.namespace.repl :as repl]
            [plugins.config :as config]
            [plugins.persistence :as persistence]
            [pluggable-injectable.core :as pluggable-injectable]
            [plugins.shell-tui :as shell-tui]))

;; Prevent reloading this namespace during repl refresh
(repl/disable-reload! *ns*)

;; Add source paths for pluggable and injectable
(repl/set-refresh-dirs "src" "dev")

(def system nil)

(defn init []
  (alter-var-root #'system (fn [_]
                            (pluggable-injectable/load-plugins
                             [pluggable-injectable/injectable-plugin
                              plugins.persistence/plugin
                              plugins.config/plugin
                              plugins.shell-tui/plugin]))))

(defn start []
  (println "Starting development system...")
  (init))

(defn stop []
  (alter-var-root #'system (constantly nil)))

(defn reset []
  (stop)
  (repl/refresh :after 'user/start))

(defn reset-all []
  (stop)
  (repl/refresh-all :after 'user/start))

(defn run-tests []
  (println "Running all tests...")
  ((requiring-resolve 'cognitect.test-runner.api/test)
   {:dirs ["test"]}))

;; Automatically start the system when loading user.clj
(defn start-development []
  (println "Starting development environment...")
  (start))

(comment
  ;; Evaluate these forms in your REPL as needed
  (start)
  (stop)
  (reset)
  (reset-all)
  (run-tests)
  
  ;; Test the configuration plugin
  (-> system :config/get-setting)
  )
