(ns plugins.navigator-ui
  "Plugin that provides the UI for the file navigator"
  (:require [plugins.shell-tui :as shell]
            [plugins.file-navigator :as nav]
            [plugins.file-viewer :as viewer]
            [pluggable.core :refer [defplugin]]))

(defn- render-file-list [nav-state screen shell-state]
  (let [{:keys [entries selected-index scroll-offset]} @nav-state
        {:keys [height]} (:main (shell/get-section-dimensions screen))
        current-scroll (or scroll-offset 0)
        visible-entries (take height (drop current-scroll entries))]
    (shell/clear-section! screen :main)
    (doseq [[i f] (map-indexed vector visible-entries)]
      (let [actual-index (+ i current-scroll)
            prefix (if (= actual-index selected-index) "> " "  ")
            text (str prefix (:name f))]
        (shell/write-line-in-section! screen :main text :row i)))
    screen))

(defn render-main [nav-state render-view screen shell-state]
  (let [{:keys [viewing-entry]} @nav-state]
    (if viewing-entry
      (render-view screen :main viewing-entry shell-state)
      (render-file-list nav-state screen shell-state))))

(defn create-main-renderer [nav-state render-view]
  (partial render-main nav-state render-view))

(defn render-top-bar [nav-state screen shell-state]
  (let [{:keys [viewing-entry]} @nav-state
        text (if viewing-entry
               " Viewer Mode | q: Quit | h/Back: Return to list | j/k/Up/Down: Scroll"
               " Browser Mode | q: Quit | j/k/Up/Down: Nav | Enter/l: Open | h/Back: Parent")]
    (shell/write-line-in-section! screen :top text :row 0 :fg :white :bg :blue)
    screen))

(defn create-top-renderer [nav-state]
  (partial render-top-bar nav-state))

(defn render-bottom-bar [nav-state screen shell-state]
  (let [{:keys [current-path entries selected-index viewing-entry]} @nav-state
        {:keys [width]} (:bottom (shell/get-section-dimensions screen))
        selected (get entries selected-index)
        
        prefix (if viewing-entry " File: " " Path: ")
        path-str (if viewing-entry (:path viewing-entry) current-path)
        suffix (if viewing-entry
                 (str " | Size: " (:size viewing-entry) " bytes")
                 (when selected 
                   (str " | Selected: " (:name selected) 
                        (when-not (:dir? selected) (str " (" (:size selected) " bytes)")))))
        
        ;; Calculate available space for path
        static-len (+ (count prefix) (count (or suffix "")))
        available-len (- width static-len)
        
        ;; Truncate path if needed
        display-path (if (and (> (count path-str) available-len) (> available-len 3))
                       (str "..." (subs path-str (- (count path-str) (- available-len 3))))
                       (if (> (count path-str) available-len)
                         (subs path-str (- (count path-str) available-len))
                         path-str))
        
        text (str prefix display-path suffix)]
    (shell/write-line-in-section! screen :bottom text :row 0 :fg :white :bg :blue)
    screen))

(defn create-bottom-renderer [nav-state]
  (partial render-bottom-bar nav-state))

(defn handle-key [nav-state navigate-into navigate-back screen-manager key]
  (let [{:keys [entries selected-index viewing-entry scroll-offset]} @nav-state
        shell-state (:state screen-manager)
        screen @(:screen screen-manager)
        {:keys [height]} (if screen 
                           (:main (shell/get-section-dimensions screen))
                           {:height 10})]
    (if viewing-entry
      (case key
        :down (swap! shell-state update :scroll-offset inc)
        :up   (swap! shell-state update :scroll-offset #(max 0 (dec %)))
        \j    (swap! shell-state update :scroll-offset inc)
        \k    (swap! shell-state update :scroll-offset #(max 0 (dec %)))
        :backspace (navigate-back)
        \h         (navigate-back)
        :left      (navigate-back)
        nil)
      (let [max-index (dec (count entries))
            current-scroll (or scroll-offset 0)
            update-selection 
            (fn [new-index]
              (let [new-index (max 0 (min max-index new-index))
                    new-scroll (cond
                                 (< new-index current-scroll) new-index
                                 (>= new-index (+ current-scroll height)) (- new-index height -1)
                                 :else current-scroll)]
                (swap! nav-state assoc 
                       :selected-index new-index 
                       :scroll-offset new-scroll)))]
        (case key
          :down (update-selection (inc selected-index))
          :up   (update-selection (dec selected-index))
          \j    (update-selection (inc selected-index))
          \k    (update-selection (dec selected-index))
          
          :enter (navigate-into)
          \l     (navigate-into)
          :right (navigate-into)
          
          :backspace (navigate-back)
          \h         (navigate-back)
          :left      (navigate-back)
          
          nil)))))

(defn create-key-handler [nav-state navigate-into navigate-back screen-manager]
  (partial handle-key nav-state navigate-into navigate-back screen-manager))

(defplugin
  {:id :navigator-ui
   :deps [shell/plugin nav/plugin viewer/plugin]
   :beans
   {:navigator-ui/renderer-factory
    {:constructor [create-main-renderer 
                   :navigator/state
                   :viewer/render-view]}
    
    :navigator-ui/top-renderer-factory
    {:constructor [create-top-renderer :navigator/state]}

    :navigator-ui/bottom-renderer-factory
    {:constructor [create-bottom-renderer :navigator/state]}
    
    :navigator-ui/key-handler-factory
    {:constructor [create-key-handler 
                   :navigator/state
                   :navigator/navigate-into
                   :navigator/navigate-back
                   :shell-tui/screen-manager]}}
   
   :shell-tui/top-renderer :navigator-ui/top-renderer-factory
   :shell-tui/main-renderer :navigator-ui/renderer-factory
   :shell-tui/bottom-renderer :navigator-ui/bottom-renderer-factory
   :shell-tui/key-handler :navigator-ui/key-handler-factory})
