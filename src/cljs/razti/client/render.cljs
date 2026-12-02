(ns razti.client.render
  "Canvas 2D a 60 FPS con requestAnimationFrame (TDD M2/S02 §4, M3/S03 §4;
  núcleo T20, T27, T28). El mundo se dibuja bajo la transformación de la cámara."
  (:require [razti.client.camera :as camera]
            [razti.client.prediction :as prediction]
            [razti.shared.config :as config]))

(def ^:private cell config/cell-px)
(def ^:private dir->row {:down 0 :up 1 :right 2 :left 2})

;; ---------------------------------------------------------------------------
;; Assets

(defonce ^:private assets (atom {:map nil :sheets nil}))

(defn- hex->rgb [hex]
  [(js/parseInt (subs hex 1 3) 16) (js/parseInt (subs hex 3 5) 16) (js/parseInt (subs hex 5 7) 16)])

(defn- rgb->hsl [r g b]
  (let [r (/ r 255) g (/ g 255) b (/ b 255)
        mx (max r g b) mn (min r g b)
        l (/ (+ mx mn) 2)
        d (- mx mn)]
    (if (zero? d)
      [0 0 l]
      (let [s (if (> l 0.5) (/ d (- 2 mx mn)) (/ d (+ mx mn)))
            h (cond (= mx r) (+ (/ (- g b) d) (if (< g b) 6 0))
                    (= mx g) (+ (/ (- b r) d) 2)
                    :else (+ (/ (- r g) d) 4))]
        [(* 60 h) s l]))))

(defn- hue->rgb [p q t]
  (let [t (cond (neg? t) (inc t) (> t 1) (dec t) :else t)]
    (cond (< t (/ 1 6)) (+ p (* (- q p) 6 t))
          (< t 0.5) q
          (< t (/ 2 3)) (+ p (* (- q p) (- (/ 2 3) t) 6))
          :else p)))

(defn- hsl->rgb [h s l]
  (if (zero? s)
    (let [v (js/Math.round (* l 255))] [v v v])
    (let [q (if (< l 0.5) (* l (+ 1 s)) (- (+ l s) (* l s)))
          p (- (* 2 l) q)
          h (/ h 360)]
      (mapv #(js/Math.round (* 255 %))
            [(hue->rgb p q (+ h (/ 1 3))) (hue->rgb p q h) (hue->rgb p q (- h (/ 1 3)))]))))

(defn- tinted-sheet
  "Copia de la hoja con los azules (tono 200°–250°, saturación > 0.25)
  cambiados al tono de `hex`, conservando la luminosidad (T20)."
  [img hex]
  (let [w (.-width img) h (.-height img)
        c (doto (.createElement js/document "canvas") (set! -width w) (set! -height h))
        ctx (.getContext c "2d")
        _ (.drawImage ctx img 0 0)
        data (.getImageData ctx 0 0 w h)
        px (.-data data)
        [target-h _ _] (apply rgb->hsl (hex->rgb hex))]
    (loop [i 0]
      (when (< i (.-length px))
        (when (pos? (aget px (+ i 3)))
          (let [[hh s l] (rgb->hsl (aget px i) (aget px (+ i 1)) (aget px (+ i 2)))]
            (when (and (<= 200 hh 250) (> s 0.25))
              (let [[r g b] (hsl->rgb target-h s l)]
                (aset px i r) (aset px (+ i 1) g) (aset px (+ i 2) b)))))
        (recur (+ i 4))))
    (.putImageData ctx data 0 0)
    c))

(defn- load-image [src on-load]
  (let [img (js/Image.)]
    (set! (.-onload img) #(on-load img))
    (set! (.-src img) src)))

(defn load-assets! []
  (load-image "/assets/map-campus.jpeg" #(swap! assets assoc :map %))
  (load-image "/assets/player-sprites.png"
              (fn [img]
                (swap! assets assoc :sheets
                       (into [img] (map #(tinted-sheet img %) (rest config/player-colors)))))))

;; ---------------------------------------------------------------------------
;; Capas

(defn- draw-soft-blocks [ctx grid]
  (doseq [y (range (count grid)) x (range (count (nth grid y)))
          :when (= 2 (get-in grid [y x]))]
    (let [px (* x cell) py (* y cell)]
      (set! (.-fillStyle ctx) "#8B5A2B")
      (.fillRect ctx (+ px 3) (+ py 3) (- cell 6) (- cell 6))
      (set! (.-strokeStyle ctx) "#5C3A1A")
      (set! (.-lineWidth ctx) 3)
      (.strokeRect ctx (+ px 4.5) (+ py 4.5) (- cell 9) (- cell 9))
      (.beginPath ctx)
      (.moveTo ctx (+ px 6) (+ py 6))
      (.lineTo ctx (- (+ px cell) 6) (- (+ py cell) 6))
      (.stroke ctx))))

(defn- draw-relics
  "S04: reliquia revelada = rombo #7FE3FF de 22 px, borde #0B3A4A de 2 px y brillo."
  [ctx relics]
  (doseq [{[x y] :pos} relics]
    (let [cx (+ (* x cell) (/ cell 2)) cy (+ (* y cell) (/ cell 2)) r 11]
      (.save ctx)
      (.beginPath ctx)
      (.moveTo ctx cx (- cy r))
      (.lineTo ctx (+ cx r) cy)
      (.lineTo ctx cx (+ cy r))
      (.lineTo ctx (- cx r) cy)
      (.closePath ctx)
      (set! (.-shadowColor ctx) "#7FE3FF")
      (set! (.-shadowBlur ctx) 8)
      (set! (.-fillStyle ctx) "#7FE3FF")
      (.fill ctx)
      (set! (.-shadowBlur ctx) 0)
      (set! (.-strokeStyle ctx) "#0B3A4A")
      (set! (.-lineWidth ctx) 2)
      (.stroke ctx)
      (.restore ctx))))

(defn- draw-bombs [ctx bombs now]
  (doseq [{[x y] :pos :keys [ticks-left]} bombs]
    (let [cx (+ (* x cell) (/ cell 2)) cy (+ (* y cell) (/ cell 2))
          period (+ 60 (* 8 ticks-left))]
      (set! (.-fillStyle ctx) "#000000")
      (.beginPath ctx)
      (.arc ctx cx (+ cy 2) 14 0 (* 2 js/Math.PI))
      (.fill ctx)
      (when (even? (js/Math.floor (/ now period)))
        (set! (.-fillStyle ctx) "#FFB000")
        (.beginPath ctx)
        (.arc ctx (+ cx 10) (- cy 12) 4 0 (* 2 js/Math.PI))
        (.fill ctx)))))

(defn- draw-blasts [ctx blasts]
  (doseq [{:keys [cells]} blasts [x y] cells]
    (let [px (* x cell) py (* y cell)]
      (set! (.-fillStyle ctx) "#FFB000")
      (.fillRect ctx px py cell cell)
      (set! (.-fillStyle ctx) "#FFF2A8")
      (.fillRect ctx (+ px 10) (+ py 10) (- cell 20) (- cell 20)))))

(defn- draw-players
  "Jugadores en su posición interpolada (T27); la animación de paso dura lo
  que dura el deslizamiento."
  [ctx players sheets now]
  (doseq [[id {:keys [alive? join-order name] :as p}] players
          :let [[x y] (prediction/display-pos id now)]
          :when (and alive? x)]
    (let [px (* x cell) py (* y cell)
          sheet (nth sheets (mod join-order (count sheets)) nil)
          frame (if (prediction/moving? id now) (inc (mod (js/Math.floor (/ now 150)) 2)) 0)
          dir (prediction/display-dir id (:dir p))
          row (dir->row dir 0)]
      (when sheet
        (if (= dir :left)
          (do (.save ctx)
              (.translate ctx (+ px cell) py)
              (.scale ctx -1 1)
              (.drawImage ctx sheet (* frame 40) (* row 40) 40 40 0 0 cell cell)
              (.restore ctx))
          (.drawImage ctx sheet (* frame 40) (* row 40) 40 40 px py cell cell)))
      (set! (.-font ctx) "bold 12px system-ui, sans-serif")
      (set! (.-textAlign ctx) "center")
      (set! (.-lineWidth ctx) 3)
      (set! (.-strokeStyle ctx) "#000000")
      (.strokeText ctx name (+ px (/ cell 2)) (- py 2))
      (set! (.-fillStyle ctx) "#FFFFFF")
      (.fillText ctx name (+ px (/ cell 2)) (- py 2)))))

(defn- draw-grid-overlay
  "C28: líneas de la grilla y celdas bloqueadas en rojo translúcido."
  [ctx grid]
  (set! (.-fillStyle ctx) "rgba(255,0,0,0.35)")
  (doseq [y (range (count grid)) x (range (count (nth grid y)))
          :when (= 1 (get-in grid [y x]))]
    (.fillRect ctx (* x cell) (* y cell) cell cell))
  (set! (.-strokeStyle ctx) "rgba(255,255,0,0.6)")
  (set! (.-lineWidth ctx) 1)
  (doseq [i (range (inc config/grid-cols))]
    (.beginPath ctx)
    (.moveTo ctx (+ 0.5 (* i cell)) 0)
    (.lineTo ctx (+ 0.5 (* i cell)) config/canvas-px)
    (.stroke ctx)
    (.beginPath ctx)
    (.moveTo ctx 0 (+ 0.5 (* i cell)))
    (.lineTo ctx config/canvas-px (+ 0.5 (* i cell)))
    (.stroke ctx)))

(defonce ^:private cam (atom {:last nil :end nil})) ; última vista en juego; {:t0 :from} al terminar

(defn- camera-tf
  "Transformación del cuadro y opacidad de la niebla. Al terminar: pausa en la
  última vista y alejamiento suave hasta el mapa completo (R22). Con
  prefers-reduced-motion, tras la pausa salta al mapa completo sin zoom."
  [size snapshot now]
  (let [view (:view snapshot)
        rx (or (:rx view) config/vision-rx)
        ry (or (:ry view) config/vision-ry)]
    (if (= :finished (:status snapshot))
      (let [full (camera/transform size nil rx ry)
            {:keys [end]} (swap! cam (fn [c] (if (:end c) c (assoc c :end {:t0 now :from (:last c)}))))
            from (:from end)]
        (if from
          (let [p (camera/end-progress (- now (:t0 end)))
                p (if (and (pos? p) (camera/reduced-motion?)) 1 p)]
            [(camera/lerp-tf (camera/transform size (:center from) rx ry) full p) (- 1 p)])
          [full 0]))
      (let [center (when-let [c (:center view)]
                     (or (prediction/display-pos (or (:spectating view) (prediction/me)) now) c))]
        (swap! cam assoc :last (when center {:center center}) :end nil)
        [(camera/transform size center rx ry) 1]))))

(defn draw!
  "Fondo → (cámara) mapa → soft-blocks → reliquias → bombas → blasts → jugadores → overlay → niebla."
  [ctx size {:keys [snapshot grid debug-grid?]} now]
  (let [[w h] size
        {:keys [map sheets]} @assets
        [tf fog] (camera-tf size snapshot now)]
    (.setTransform ctx 1 0 0 1 0 0)
    (set! (.-fillStyle ctx) "#14161A")
    (.fillRect ctx 0 0 w h)
    (camera/apply! ctx tf)
    (set! (.-imageSmoothingEnabled ctx) false)
    (when map (.drawImage ctx map 0 0 config/canvas-px config/canvas-px))
    (when grid (draw-soft-blocks ctx grid))
    (when snapshot
      (draw-relics ctx (:relics snapshot))
      (draw-bombs ctx (:bombs snapshot) now)
      (draw-blasts ctx (:blasts snapshot))
      (draw-players ctx (:players snapshot) (or sheets []) now))
    (when (and debug-grid? grid) (draw-grid-overlay ctx grid))
    (camera/draw-fog! ctx size tf fog)))

(defn start!
  "Bucle de requestAnimationFrame; dibuja solo en la pantalla de juego."
  [app canvas]
  (let [ctx (.getContext canvas "2d")]
    (letfn [(frame [now]
              (when (= :game (:screen @app))
                (draw! ctx (camera/fit! canvas) @app now))
              (js/requestAnimationFrame frame))]
      (js/requestAnimationFrame frame))))
