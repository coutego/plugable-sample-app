(ns user
  (:require
            [clojure.test :as t]
            [clojure.tools.namespace.repl :as repl]
            [plugins.config :as config]
            [plugins.persistence :as persistence]
            [pluggable-injectable.core :as pluggable-injectable]
            [plugins.shell-tui :as shell-tui]
            [plugins.file-navigator :as file-navigator]
            [plugins.fs-local :as fs-local]
            [plugins.navigator-ui :as navigator-ui]
            [plugins.file-viewer :as file-viewer]
            [plugins.file-details :as file-details]
            [plugins.git-status :as git-status]
            [plugins.command-palette :as command-palette]
            [plugins.syntax-highlighter :as syntax-highlighter]
            [plugins.java-syntax-highlighter :as java-syntax-highlighter]))

;; Prevent reloading this namespace during repl refresh
;;(repl/disable-reload! *ns*)

;; Add source paths for pluggable and injectable
;;(repl/set-refresh-dirs "src" "dev")

(def system nil)

(defn init []
  (alter-var-root #'system (fn [_]
                            (pluggable-injectable/load-plugins
                             [pluggable-injectable/injectable-plugin
                              plugins.persistence/plugin
                              plugins.config/plugin
                              plugins.shell-tui/plugin
                              plugins.command-palette/plugin
                              plugins.file-navigator/plugin
                              plugins.fs-local/plugin
                              plugins.navigator-ui/plugin
                              plugins.file-viewer/plugin
                              plugins.file-details/plugin
                              plugins.git-status/plugin
                              plugins.syntax-highlighter/plugin
                              plugins.java-syntax-highlighter/plugin]))))

(defn start []
  (println "Starting development system...")
  (init))

(defn stop []
  (alter-var-root #'system (constantly nil)))

;; (defn reset []
;;   (stop)
;;   (repl/refresh :after 'user/start))

;; (defn reset-all []
;;   (stop)
;;   (repl/refresh-all :after 'user/start))

(defn run-tests []
  (println "Running all tests...")
  (repl/set-refresh-dirs "src" "test")
  (repl/refresh)
  (t/run-all-tests #"^.*-test$"))

;; Automatically start the system when loading user.clj
(defn start-development []
  (println "Starting development environment...")
  (start))

;; (defn web
;;   "Load a list of plugins, get the root-component bean, and mount it on the web application.
;;    If an error happens, show it in the console and do not mount anything.
;;    Otherwise unmount the previous root-component and mount the new one."
;;   [& [plugins]]
;;   (try
;;     (let [plugins (or plugins [plugins.web-client/plugin])
;;           system (pluggable-injectable.core/load-plugins plugins)
;;           root-component (get-in system [:beans :web-client/root-component])]
;;       (when (and @pluggable-injectable.core/cached-container :web-client/root-content)
;;         (reagent.dom/unmount-component-at-node (.getElementById js/document "app")))
;;       (reagent.dom/render [root-component] (.getElementById js/document "app"))
;;       (reset! pluggable-injectable.core/cached-container system))
;;     (catch Exception e
;;       (println "Error loading plugins or mounting root-component:" (.getMessage e)))))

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
