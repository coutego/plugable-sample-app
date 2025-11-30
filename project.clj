(defproject pluggable-tui "0.1.0-SNAPSHOT"
  :description "Pluggable TUI File Explorer"
  :dependencies [[org.clojure/clojure "1.11.1"]
                 [metosin/malli "0.16.4"]
                 [clojure.java-time/clojure.java-time "1.3.0"]
                 [clojure-lanterna/clojure-lanterna "0.9.7"]
                 [reagent/reagent "1.0.0"]]
  :source-paths ["src"]
  :resource-paths ["resources"]
  :test-paths ["test"]
  :profiles {:dev {:source-paths ["dev"]
                   :dependencies [[org.clojure/tools.namespace "1.4.4"]
                                  [org.slf4j/slf4j-nop "2.0.9"]]
                   :repl-options {:init-ns user}}})
