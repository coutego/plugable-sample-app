(ns plugins.shell-tui
  "Plugin that provides a three-section TUI shell using clojure-lanterna"
  (:require [lanterna.screen :as s]))

;; Helper functions for section dimensions
(defn get-screen-dimensions [screen]
  (let [[cols rows] (s/get-size screen)]
    {:width cols
     :height rows}))

(defn get-section-dimensions [screen]
  (let [{:keys [width height]} (get-screen-dimensions screen)]
    {:top {:x 0 :y 0 :width width :height 1}
     :main {:x 0 :y 1 :width width :height (- height 2)}
     :bottom {:x 0 :y (dec height) :width width :height 1}}))

;; Default renderers that just show placeholder text
(defn- default-top-renderer [screen _state]
  (let [{:keys [width]} (get-screen-dimensions screen)]
    (s/put-string screen 0 0 (str "(top renderer)" (apply str (repeat (- width 14) " "))))
    screen))

(defn- default-main-renderer [screen _state]
  (let [{:keys [x y width height]} (:main (get-section-dimensions screen))]
    (s/put-string screen x y (str "(main renderer)"))
    screen))

(defn- default-bottom-renderer [screen _state]
  (let [{:keys [width]} (get-screen-dimensions screen)
        {:keys [x y]} (:bottom (get-section-dimensions screen))]
    (s/put-string screen x y (str "(bottom renderer)" (apply str (repeat (- width 17) " "))))
    screen))

(defn make-renderers-map [top main bottom overlay]
  {:top top :main main :bottom bottom :overlay overlay})

(defn collect-handlers [& handlers]
  (vec handlers))

;; Extension point handlers
(defn- update-renderer [db section renderer]
  (let [idx (case section
              :top 1
              :main 2
              :bottom 3
              :overlay 4)]
    (assoc-in db [:beans :shell-tui/renderers :constructor idx] renderer)))

(defn- process-top-renderer [db values]
  (if (seq values)
    (update-renderer db :top (last values))
    db))

(defn- process-main-renderer [db values]
  (if (seq values)
    (update-renderer db :main (last values))
    db))

(defn- process-bottom-renderer [db values]
  (if (seq values)
    (update-renderer db :bottom (last values))
    db))

(defn- process-overlay-renderer [db values]
  (if (seq values)
    (update-renderer db :overlay (last values))
    db))

(defn- process-key-handler [db values]
  (if (seq values)
    ;; We construct a vector call: [collect-handlers :handler1 :handler2 ...]
    ;; This ensures injectable resolves the keywords to their beans
    (assoc-in db [:beans :shell-tui/key-handlers :constructor] (into [collect-handlers] values))
    db))

;; Main rendering function
(defn render-shell!
  "Main render function that composes all sections"
  [manager state renderers]
  (if-let [screen @(:screen manager)]
    (let [{:keys [top main bottom overlay]} renderers]
      (s/clear screen)

      ;; Render each section
      (-> screen
          (top state)
          (main state)
          (bottom state))

      ;; Render overlay if present
      (when overlay
        (overlay screen state))

      ;; Actually update the screen
      (s/redraw screen))
    (println "Shell TUI: No screen available to render")))

;; Screen manager state
(defn create-screen-manager []
  {:screen (atom nil)
   :state (atom {:scroll-offset 0 :running? true})})

;; Screen lifecycle functions  
(defn start-app! [manager]
  (let [screen (s/get-screen :swing)]
    (s/start screen)
    (reset! (:screen manager) screen)
    (swap! (:state manager) assoc :running? true)
    manager))

(defn stop-app! [manager]
  (swap! (:state manager) assoc :running? false)
  (when-let [screen @(:screen manager)]
    (s/stop screen)
    (reset! (:screen manager) nil))
  manager)

(defn main-loop [manager render-fn start-res key-handlers]
  (println "Shell TUI: Starting main loop")
  (let [screen @(:screen manager)]
    (render-fn @(:state manager))
    (loop []
      (when (:running? @(:state manager))
        (let [key (s/get-key-blocking screen)
              ;; Try to find a handler that consumes the key
              consumed? (some #(= :consumed (% key)) key-handlers)]
          
          (if (:running? @(:state manager))
            (if consumed?
              (do
                (render-fn @(:state manager))
                (recur))
              (if (= key \q)
                (stop-app! manager) ;; Global quit if not consumed
                (do
                  (render-fn @(:state manager))
                  (recur))))
            nil))))) ;; Exit loop if not running
  (println "Shell TUI: Exiting main loop")
  ;; Ensure stopped if loop exited by other means
  (when (:running? @(:state manager))
    (stop-app! manager))
  manager)

;; Command factories
(defn create-quit-command [manager]
  {:id :shell-tui/quit
   :name "Quit Application"
   :action #(stop-app! manager)})

;; Plugin definition
(def plugin
  {:id :shell-tui

   :extensions
   [{:key :shell-tui/top-renderer
     :handler process-top-renderer
     :doc "Function that renders the top bar (1 line). Takes [screen state] as args."}

    {:key :shell-tui/main-renderer
     :handler process-main-renderer 
     :doc "Function that renders the main content area with scrolling support. Takes [screen state visible-lines scroll-offset] as args."}

    {:key :shell-tui/bottom-renderer
     :handler process-bottom-renderer
     :doc "Function that renders the bottom bar (1 line). Takes [screen state] as args."}
    
    {:key :shell-tui/overlay-renderer
     :handler process-overlay-renderer
     :doc "Function that renders an overlay on top of the screen. Takes [screen state] as args."}
    
    {:key :shell-tui/key-handler
     :handler process-key-handler
     :doc "Function that handles key events. Takes [key] as arg."}]

   :beans
   {:shell-tui/screen-manager 
    {:constructor [(fn [] (create-screen-manager))]}

    :shell-tui/start-app! 
    {:constructor [start-app! :shell-tui/screen-manager]}
    
    :shell-tui/stop-app!
    {:constructor [stop-app! :shell-tui/screen-manager]}

    :shell-tui/renderers
    {:constructor [make-renderers-map
                   default-top-renderer
                   default-main-renderer
                   default-bottom-renderer
                   nil]} ;; Default overlay is nil

    :shell-tui/render 
    {:constructor [render-shell! 
                  :shell-tui/screen-manager
                  '?state
                  :shell-tui/renderers]}
    
    :shell-tui/key-handlers
    {:constructor [collect-handlers]}
    
    :shell-tui/main
    {:constructor [main-loop
                   :shell-tui/screen-manager
                   :shell-tui/render
                   :shell-tui/start-app!
                   :shell-tui/key-handlers]}
    
    :shell-tui/quit-command
    {:constructor [create-quit-command :shell-tui/screen-manager]}}
   
   :shell/commands [:shell-tui/quit-command]})

;; Utility functions for other plugins to use
(defn clear-section!
  "Utility function to clear a specific section of the screen"
  [screen section & {:keys [bg]}]
  (let [{:keys [x y width height]} (get (get-section-dimensions screen) section)
        opts (if bg {:bg bg} {})]
    (doseq [row (range height)
            col (range width)]
      (s/put-string screen (+ x col) (+ y row) " " opts))
    screen))

(defn write-line-in-section!
  "Utility function to write a line of text in a specific section"
  [screen section text & {:keys [row fg bg styles] :or {row 0}}]
  (let [{:keys [x y width]} (get (get-section-dimensions screen) section)
        trimmed-text (if (> (count text) width)
                      (subs text 0 width)
                      (str text (apply str (repeat (- width (count text)) " "))))
        opts (cond-> {}
               fg (assoc :fg fg)
               bg (assoc :bg bg)
               styles (assoc :styles styles))]
    (s/put-string screen x (+ y row) trimmed-text opts)
    screen))
