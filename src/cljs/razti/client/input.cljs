(ns razti.client.input
  "Entrada → [:razti/input] con número de secuencia (TDD M3/S03 §4, T26). Una
  dirección mantenida (tecla o cruceta táctil) envía un :move cada move-ms con
  ritmo propio; cada :move se predice al instante."
  (:require [razti.client.prediction :as prediction]
            [razti.client.ws :as ws]
            [razti.shared.config :as config]))

(def ^:private key->dir
  {"w" :up "arrowup" :up
   "s" :down "arrowdown" :down
   "a" :left "arrowleft" :left
   "d" :right "arrowright" :right})

(defonce ^:private seq-n (atom 0))
(defonce ^:private held (atom {:stack [] :last-move -1e9}))
(defonce ^:private app-ref (atom nil))

(defn- can-act? []
  (let [s @@app-ref
        me (ws/my-uid)]
    (and (= :game (:screen s))
         (= :playing (get-in s [:snapshot :status]))
         (true? (get-in s [:snapshot :players me :alive?])))))

(defn- send-input! [action dir]
  (let [input (cond-> {:seq (swap! seq-n inc) :action action} dir (assoc :dir dir))]
    (ws/send! [:razti/input input])
    (when (= action :move)
      (prediction/on-move! input (js/performance.now)))))

(defn- held-dir [] (peek (:stack @held)))

(defn- try-move! [now]
  (when-let [dir (held-dir)]
    (when (and (>= (- now (:last-move @held)) config/move-ms) (can-act?))
      (swap! held assoc :last-move now)
      (send-input! :move dir))))

(defn set-held!
  "Empieza a mantener `dir` (la más reciente manda)."
  [dir]
  (swap! held update :stack (fn [st] (conj (filterv #(not= dir %) st) dir)))
  (try-move! (js/performance.now)))

(defn clear-held!
  "Suelta `dir`; nil suelta todas."
  [dir]
  (swap! held update :stack (fn [st] (if dir (filterv #(not= dir %) st) []))))

(defn bomb! []
  (when (can-act?) (send-input! :bomb nil)))

(defn- typing? [e]
  (contains? #{"INPUT" "TEXTAREA" "SELECT"} (some-> e .-target .-tagName)))

(defn- on-keydown [app e]
  (when (and (= :game (:screen @app)) (not (typing? e)))
    (let [k (.toLowerCase (.-key e))]
      (cond
        (and (= k "g") ^boolean goog/DEBUG) (swap! app update :debug-grid? not)
        (key->dir k) (do (.preventDefault e)
                         (when-not (.-repeat e) (set-held! (key->dir k))))
        (= k " ") (do (.preventDefault e)
                      (when-not (.-repeat e) (bomb!)))))))

(defn- on-keyup [e]
  (when-let [dir (key->dir (.toLowerCase (.-key e)))]
    (clear-held! dir)))

(defn install! [app]
  (reset! app-ref app)
  (.addEventListener js/window "keydown" #(on-keydown app %))
  (.addEventListener js/window "keyup" on-keyup)
  (.addEventListener js/window "blur" #(clear-held! nil))
  (letfn [(frame [now] (try-move! now) (js/requestAnimationFrame frame))]
    (js/requestAnimationFrame frame)))
