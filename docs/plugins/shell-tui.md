# Shell TUI Plugin Design

This document describes the design of the shell-tui plugin which provides a three-section TUI interface using clojure-lanterna.

## Screen Layout

The screen is divided into three sections:
- Top bar (1 line)
- Main content area (scrollable)
- Bottom bar (1 line)

## Screen Lifecycle Management

Instead of using an atom, the screen is managed through beans:

```clojure
:beans
{:shell-tui/screen-manager 
 {:constructor [(fn [] 
                 {:screen nil
                  :state (atom {:scroll-offset 0})})]}

 :shell-tui/start-app! 
 [(fn [manager]
    (let [screen (s/get-screen :swing)]
      (s/start screen)
      (assoc-in manager [:screen] screen)))]

 :shell-tui/stop-app!
 [(fn [manager]
    (when-let [screen (:screen manager)]
      (s/stop screen))
    (assoc-in manager [:screen] nil))]}
```

## Extension Points

The plugin provides three extension points for customizing each section:

```clojure
:extensions
[{:key :shell-tui/top-renderer
  :doc "Function that renders the top bar (1 line). Takes [screen state] as args."
  :handler process-top-renderer
  :spec fn?}

 {:key :shell-tui/main-renderer 
  :doc "Function that renders the main content area with scrolling support. Takes [screen state visible-lines scroll-offset] as args."
  :handler process-main-renderer
  :spec fn?}

 {:key :shell-tui/bottom-renderer
  :doc "Function that renders the bottom bar (1 line). Takes [screen state] as args." 
  :handler process-bottom-renderer
  :spec fn?}]
```

## Screen Layout Management

Helper functions manage the screen layout:

```clojure
(defn get-layout [screen]
  (let [[cols rows] (s/get-size screen)]
    {:top {:x 0 :y 0 :width cols :height 1}
     :main {:x 0 :y 1 :width cols :height (- rows 2)}
     :bottom {:x 0 :y (dec rows) :width cols :height 1}}))

(defn get-visible-lines [content height]
  (let [scroll-offset @(-> screen-manager :state :scroll-offset)]
    (take height (drop scroll-offset content))))
```

## Main Render Loop

The render function handles scrolling and section composition:

```clojure
(defn render-shell! [manager state renderers]
  (let [screen (:screen manager)
        layout (get-layout screen)
        {:keys [top main bottom]} layout
        scroll-state @(:state manager)]

    (s/clear screen)
    
    ;; Render top (fixed 1 line)
    ((:top renderers) screen state)
    
    ;; Render main (scrollable)
    ((:main renderers) screen state (:height main) (:scroll-offset scroll-state))
    
    ;; Render bottom (fixed 1 line)  
    ((:bottom renderers) screen state)

    (s/redraw screen)))
```

## Default Renderers

The plugin provides default renderers for each section:

```clojure
(defn default-top-renderer [screen state]
  (let [{:keys [x y width]} (:top (get-layout screen))]
    (write-line-in-section! screen :top "Press q to quit")))

(defn default-main-renderer [screen state visible-height scroll-offset]
  (let [{:keys [x y width]} (:main (get-layout screen))
        content ["Line 1" "Line 2" "Line 3" ;; etc
                "Press up/down to scroll"]
        visible-lines (take visible-height (drop scroll-offset content))]
    (doseq [[idx line] (map-indexed vector visible-lines)]
      (s/put-string screen x (+ y idx) line))))

(defn default-bottom-renderer [screen state]
  (let [{:keys [x y width]} (:bottom (get-layout screen))]
    (write-line-in-section! screen :bottom 
      (str "Scroll: " (-> state :scroll-offset)))))
```

## Key Handling

Support for scrolling through key handling:

```clojure
(defn handle-key! [manager key]
  (let [state (:state manager)
        scroll-offset (:scroll-offset @state)]
    (case key
      :up (swap! state update :scroll-offset #(max 0 (dec %)))
      :down (swap! state update :scroll-offset inc)
      :page-up (swap! state update :scroll-offset #(max 0 (- % 10)))
      :page-down (swap! state update :scroll-offset #(+ % 10))
      nil)))
```

## Plugin Configuration

The complete plugin configuration:

```clojure
(def plugin
  {:id :shell-tui
   
   :extensions [...]  ;; As defined above

   :beans 
   {:shell-tui/screen-manager {...}  ;; As defined above
    :shell-tui/start-app! {...}
    :shell-tui/stop-app! {...}
    
    :shell-tui/render 
    [render-shell! 
     :shell-tui/screen-manager
     '?state 
     {:top default-top-renderer
      :main default-main-renderer 
      :bottom default-bottom-renderer}]}})
```

## Extension Example

Other plugins can provide their own renderers by implementing the extension points:

```clojure
{:id :my-plugin
 :shell-tui/top-renderer (fn [screen state] ...)
 :shell-tui/main-renderer (fn [screen state visible-height scroll] ...)
 :shell-tui/bottom-renderer (fn [screen state] ...)}
```

The main area scrolling is handled centrally but the content can be provided by plugins through the main-renderer extension point.
