(ns plugins.command-palette
  "Plugin that provides a command palette for executing actions"
  (:require [malli.core :as m]
            [malli.error :as me]
            [pluggable.core :refer [defplugin]]
            [plugins.shell-tui :as shell]
            [lanterna.screen :as s]
            [clojure.string :as str]))

(def command-schema
  [:map
   [:id keyword?]
   [:name string?]
   [:action fn?]])

(defn- validate-commands [commands]
  (when-let [errors (m/explain [:sequential command-schema] commands)]
    (throw (ex-info "Invalid commands" {:errors (me/humanize errors)}))))

(defn- process-commands [db commands-lists]
  (let [all-commands (apply concat commands-lists)
        _ (validate-commands all-commands)
        commands-map (reduce (fn [acc cmd]
                               (assoc acc (:id cmd) cmd))
                             {}
                             all-commands)]
    (-> db
        (assoc :shell/commands commands-map)
        (update :beans assoc :shell/commands [:= commands-map]))))

;; State
(defn init-state []
  (atom {:open? false
         :query ""
         :selected-index 0}))

;; Rendering
(defn render-overlay [state commands screen shell-state]
  (when (:open? @state)
    (let [{:keys [query selected-index]} @state
          all-cmds (vals commands)
          filtered-cmds (if (empty? query)
                          all-cmds
                          (filter #(str/includes? (str/lower-case (:name %)) (str/lower-case query))
                                  all-cmds))
          sorted-cmds (sort-by :name filtered-cmds)
          
          {:keys [width height]} (shell/get-screen-dimensions screen)
          box-width (min 60 (- width 4))
          box-height (min 15 (- height 4))
          x (quot (- width box-width) 2)
          y (quot (- height box-height) 2)
          
          visible-cmds (take (- box-height 2) (drop (max 0 (- selected-index (- box-height 3))) sorted-cmds))]
      
      ;; Draw box background
      (doseq [r (range box-height)
              c (range box-width)]
        (s/put-string screen (+ x c) (+ y r) " " {:bg :cyan}))
      
      ;; Draw input line
      (s/put-string screen (+ x 1) (+ y 1) (str "> " query) {:bg :cyan :fg :white :styles #{:bold}})
      
      ;; Draw commands
      (doseq [[i cmd] (map-indexed vector visible-cmds)]
        (let [selected? (= i selected-index)
              bg (if selected? :white :cyan)
              fg (if selected? :black :white)]
          (s/put-string screen (+ x 1) (+ y 2 i) 
                              (str (if selected? "> " "  ") (:name cmd)) 
                              {:bg bg :fg fg}))))
    screen))

;; Key Handling
(defn handle-key [state commands key]
  (if (:open? @state)
    (let [{:keys [query selected-index]} @state
          all-cmds (vals commands)
          filtered-cmds (if (empty? query)
                          all-cmds
                          (filter #(str/includes? (str/lower-case (:name %)) (str/lower-case query))
                                  all-cmds))
          sorted-cmds (sort-by :name filtered-cmds)
          max-index (dec (count sorted-cmds))]
      
      (case key
        :escape (swap! state assoc :open? false :query "" :selected-index 0)
        :enter (do
                 (when-let [cmd (get (vec sorted-cmds) selected-index)]
                   ((:action cmd)))
                 (swap! state assoc :open? false :query "" :selected-index 0))
        :up (swap! state update :selected-index #(max 0 (dec %)))
        :down (swap! state update :selected-index #(min max-index (inc %)))
        :backspace (swap! state update :query #(if (empty? %) "" (subs % 0 (dec (count %)))))
        
        (if (char? key)
          (swap! state (fn [s] 
                         (-> s 
                             (update :query str key)
                             (assoc :selected-index 0))))
          nil)))
    
    ;; Global toggle
    (when (or (= key \space) (= key :ctrl-p)) ;; Using space for now as Ctrl+P might be tricky in some terminals
      (swap! state assoc :open? true :query "" :selected-index 0))))

(defn create-overlay-renderer [state commands]
  (partial render-overlay state commands))

(defn create-key-handler [state commands]
  (partial handle-key state commands))

(def plugin
  {:id :command-palette
   
   :extensions [{:key :shell/commands
                 :handler process-commands
                 :doc "List of named actions available in the command palette"}]
   
   :beans {:command-palette/state
           {:constructor [init-state]}
           
           :command-palette/overlay-renderer
           {:constructor [create-overlay-renderer :command-palette/state :shell/commands]}
           
           :command-palette/key-handler
           {:constructor [create-key-handler :command-palette/state :shell/commands]}}
   
   :shell-tui/overlay-renderer :command-palette/overlay-renderer
   :shell-tui/key-handler :command-palette/key-handler})
