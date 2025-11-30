(ns plugins.syntax-highlighter
  "Plugin that provides syntax highlighting for the file viewer"
  (:require [clojure.string :as str]
            [malli.core :as m]
            [malli.error :as me]
            [pluggable.core :refer [defplugin]]
            [plugins.shell-tui :as shell]
            [plugins.file-viewer :as viewer]
            [lanterna.screen :as s]))

(def theme
  {:comment :green
   :keyword :cyan
   :string  :yellow
   :number  :magenta
   :bool    :red
   :header  :red
   :code    :green
   :type    :blue
   :default :white})

(def clojure-rules
  [{:pattern #";.*" :type :comment}
   {:pattern #":[\w-]+" :type :keyword}
   {:pattern #"\"[^\"]*\"" :type :string}
   {:pattern #"\b\d+\b" :type :number}
   {:pattern #"\b(true|false|nil)\b" :type :bool}])

(def json-rules
  [{:pattern #"\"[^\"]*\":" :type :keyword}
   {:pattern #"\"[^\"]*\"" :type :string}
   {:pattern #"\b\d+\b" :type :number}
   {:pattern #"\b(true|false|null)\b" :type :bool}])

(def markdown-rules
  [{:pattern #"^#+ .*" :type :header}
   {:pattern #"`[^`]*`" :type :code}])

;; Registry starts empty, populated by extensions
(defonce syntax-registry (atom {}))

(def syntax-def-schema
  [:map
   [:id keyword?]
   [:extensions [:sequential string?]]
   [:rules [:sequential [:map [:pattern any?] [:type keyword?]]]]])

(defn- validate-syntax-defs [defs]
  (when-let [errors (m/explain [:sequential syntax-def-schema] defs)]
    (throw (ex-info "Invalid syntax definitions" {:errors (me/humanize errors)}))))

(defn- process-syntax-defs [db defs-lists]
  (let [all-defs (apply concat defs-lists)
        _ (validate-syntax-defs all-defs)]
    (doseq [def all-defs]
      (let [rules (:rules def)]
        (doseq [ext (:extensions def)]
          (swap! syntax-registry assoc ext rules))))
    (assoc db :syntax/definitions all-defs)))

(defn get-rules [filename]
  (some (fn [[ext rules]]
          (when (str/ends-with? filename ext)
            rules))
        @syntax-registry))

(defn tokenize-line [line rules]
  (loop [remaining line
         tokens []]
    (if (empty? remaining)
      tokens
      (let [best-match (reduce (fn [best rule]
                                 (let [matcher (re-matcher (:pattern rule) remaining)]
                                   (if (.lookingAt matcher)
                                     (let [end (.end matcher)]
                                       (if (or (nil? best) (> end (:len best)))
                                         {:len end :type (:type rule)}
                                         best))
                                     best)))
                               nil
                               rules)]
        (if best-match
          (recur (subs remaining (:len best-match))
                 (conj tokens {:text (subs remaining 0 (:len best-match))
                               :color (get theme (:type best-match))}))
          ;; No match at start, take one char as default
          (recur (subs remaining 1)
                 (conj tokens {:text (subs remaining 0 1)
                               :color (:default theme)})))))))

(defn merge-tokens [tokens]
  (reduce (fn [acc token]
            (if (empty? acc)
              [token]
              (let [last-token (peek acc)]
                (if (= (:color last-token) (:color token))
                  (conj (pop acc) (update last-token :text str (:text token)))
                  (conj acc token)))))
          []
          tokens))

(defn render-highlighted [screen section entry shell-state]
  (let [content (try (slurp (:path entry)) (catch Exception _ "Error reading file"))
        lines (str/split-lines content)
        rules (get-rules (:name entry))
        {:keys [x y width height]} (get (shell/get-section-dimensions screen) section)
        scroll-offset (:scroll-offset shell-state)]
    
    (shell/clear-section! screen section)
    
    (doseq [[i line] (map-indexed vector (take height (drop scroll-offset lines)))]
      (let [tokens (if rules 
                     (merge-tokens (tokenize-line line rules))
                     [{:text line :color :default}])
            row-y (+ y i)]
        
        (loop [toks tokens
               col-x x
               remaining-width width]
          (when (and (seq toks) (> remaining-width 0))
            (let [{:keys [text color]} (first toks)
                  len (count text)
                  render-len (min len remaining-width)
                  render-text (subs text 0 render-len)]
              (s/put-string screen col-x row-y render-text {:fg color})
              (recur (rest toks) 
                     (+ col-x render-len) 
                     (- remaining-width render-len)))))))
    screen))

(defn supports? [entry]
  (boolean (get-rules (:name entry))))

(def highlighter-handler
  {:id :syntax-highlighter
   :name "Syntax Highlighter"
   :supports? supports?
   :render render-highlighted})

(defplugin
  {:id :syntax-highlighter
   :deps [viewer/plugin]
   
   :extensions [{:key :syntax/definitions
                 :handler process-syntax-defs
                 :doc "List of syntax highlighting definitions"}]
   
   ;; Register default syntaxes via the extension point
   :syntax/definitions [{:id :clojure
                         :extensions [".clj" ".cljc" ".edn"]
                         :rules clojure-rules}
                        {:id :json
                         :extensions [".json"]
                         :rules json-rules}
                        {:id :markdown
                         :extensions [".md"]
                         :rules markdown-rules}]
   
   :viewer/handlers [highlighter-handler]})
