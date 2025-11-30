(ns plugins.java-syntax-highlighter
  "Plugin that provides Java syntax highlighting rules"
  (:require [pluggable.core :refer [defplugin]]
            [plugins.syntax-highlighter :as syntax]))

(def java-rules
  [{:pattern #"//.*" :type :comment}
   {:pattern #"\b(public|private|protected|class|interface|enum|extends|implements|return|if|else|for|while|do|switch|case|break|continue|new|this|super|void|static|final)\b" :type :keyword}
   {:pattern #"\"[^\"]*\"" :type :string}
   {:pattern #"\b\d+\b" :type :number}
   {:pattern #"\b(true|false|null)\b" :type :bool}
   {:pattern #"\b[A-Z]\w*\b" :type :type}])

(defplugin
  {:id :java-syntax-highlighter
   :deps [syntax/plugin]
   :syntax/definitions [{:id :java
                         :extensions [".java"]
                         :rules java-rules}]})
