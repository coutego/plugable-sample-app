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

(defn- validate-command [cmd]
  (when (map? cmd)
    (when-let [errors (m/explain command-schema cmd)]
      (throw (ex-info "Invalid command" {:errors (me/humanize errors)})))))

(defn build-commands-map [& commands]
  (println "DEBUG: build-commands-map called with" (count commands) "commands")
  (reduce (fn [acc cmd]
            (if (and (map? cmd) (:id cmd))
              (assoc acc (:id cmd) cmd)
              (do
                (println "DEBUG: Skipping invalid command:" cmd)
                acc)))
          {}
          commands))

(defn- process-commands [db commands-lists]
  (let [all-commands (apply concat commands-lists)
        _ (println "DEBUG: process-commands received" (count all-commands) "raw commands:" all-commands)
        _ (doseq [cmd all-commands] (validate-command cmd))
        
        ;; We construct a bean definition that calls build-commands-map
        ;; with all the provided commands (some might be keywords/bean-refs, some maps)
        bean-def (into [build-commands-map] all-commands)]
    
    (-> db
        ;; We can't put the resolved map in the db directly because it depends on beans
        ;; so we just put the raw list for reference if needed
        (assoc :shell/raw-commands all-commands)
        (update :beans assoc :shell/commands bean-def))))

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
          
          ;; Ensure selected index is within bounds of filtered list
          valid-selected-index (if (empty? sorted-cmds) 
                                 0 
                                 (min selected-index (dec (count sorted-cmds))))
          
          ;; Calculate scroll window
          list-height (- box-height 2)
          scroll-offset (max 0 (- valid-selected-index (dec list-height)))
          visible-cmds (take list-height (drop scroll-offset sorted-cmds))]
      
      ;; Draw box background and border
      (doseq [r (range box-height)
              c (range box-width)]
        (s/put-string screen (+ x c) (+ y r) " " {:bg :cyan}))
      
      ;; Draw input line
      (s/put-string screen (+ x 1) (+ y 0) (str "> " query "_") {:bg :cyan :fg :white :styles #{:bold}})
      
      ;; Draw separator
      (s/put-string screen (+ x 0) (+ y 1) (apply str (repeat box-width "-")) {:bg :cyan :fg :black})
      
      ;; Draw commands
      (doseq [[i cmd] (map-indexed vector visible-cmds)]
        (let [absolute-index (+ i scroll-offset)
              selected? (= absolute-index valid-selected-index)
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
        :escape (do (swap! state assoc :open? false :query "" :selected-index 0) :consumed)
        :enter (do
                 (when-let [cmd (get (vec sorted-cmds) selected-index)]
                   ((:action cmd)))
                 (swap! state assoc :open? false :query "" :selected-index 0)
                 :consumed)
        :up (do (swap! state update :selected-index #(max 0 (dec %))) :consumed)
        :down (do (swap! state update :selected-index #(min max-index (inc %))) :consumed)
        :backspace (do (swap! state (fn [s] 
                                      (-> s 
                                          (update :query #(if (empty? %) "" (subs % 0 (dec (count %)))))
                                          (assoc :selected-index 0))))
                       :consumed)
        
        (if (char? key)
          (do (swap! state (fn [s] 
                             (-> s 
                                 (update :query str key)
                                 (assoc :selected-index 0))))
              :consumed)
          :consumed))) ;; Consume all other keys when open
    
    ;; Global toggle
    (when (or (= key \space) (= key :ctrl-p)) 
      (println "DEBUG: Opening command palette with commands:" (keys commands))
      (swap! state assoc :open? true :query "" :selected-index 0)
      :consumed)))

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
