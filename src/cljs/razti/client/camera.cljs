(ns razti.client.camera
  "Cámara (TDD M3/S03 §4, T23, T28): el canvas ocupa el área disponible, la
  escala encaja el rectángulo de visión sin deformar y el centro sigue la
  posición interpolada del jugador observado. Con la partida terminada (R22)
  encaja el mapa completo."
  (:require [razti.shared.config :as config]))

(def ^:private cell config/cell-px)

(defn fit!
  "Ajusta el tamaño en píxeles del canvas a su tamaño CSS × devicePixelRatio.
  → [ancho alto] en píxeles del dispositivo."
  [canvas]
  (let [dpr (or js/window.devicePixelRatio 1)
        w (js/Math.max 1 (js/Math.round (* dpr (.-clientWidth canvas))))
        h (js/Math.max 1 (js/Math.round (* dpr (.-clientHeight canvas))))]
    (when (or (not= w (.-width canvas)) (not= h (.-height canvas)))
      (set! (.-width canvas) w)
      (set! (.-height canvas) h))
    [w h]))

(defn transform
  "Transformación mundo → pantalla. `center` = celda (flotante) del observado o
  nil (mapa completo). → {:scale :ox :oy :view [x0 y0 x1 y1]} en píxeles del mundo;
  :view es nil cuando no hay velo."
  [[w h] center rx ry]
  (if center
    (let [[cx cy] center
          scale (min (/ w (* (inc (* 2 rx)) cell))
                     (/ h (* (inc (* 2 ry)) cell)))
          wx (* (+ cx 0.5) cell)
          wy (* (+ cy 0.5) cell)]
      {:scale scale
       :ox (- (/ w 2) (* wx scale))
       :oy (- (/ h 2) (* wy scale))
       :view [(* (- cx rx) cell) (* (- cy ry) cell)
              (* (+ cx rx 1) cell) (* (+ cy ry 1) cell)]})
    (let [scale (/ (min w h) config/canvas-px)]
      {:scale scale
       :ox (/ (- w (* scale config/canvas-px)) 2)
       :oy (/ (- h (* scale config/canvas-px)) 2)
       :view nil})))

(defn apply!
  "Aplica la transformación al contexto."
  [ctx {:keys [scale ox oy]}]
  (.setTransform ctx scale 0 0 scale ox oy))

(def end-hold-ms
  "Al terminar, la cámara se queda donde estaba (ver quién eliminó a quién)."
  1500)
(def end-zoom-ms
  "Luego se aleja con suavidad hasta el mapa completo (R22)."
  1000)
(def fog-alpha 0.4)

(defn reduced-motion?
  "UX-03: el usuario pidió reducir el movimiento (prefers-reduced-motion)."
  []
  (boolean (and (exists? js/matchMedia)
                (.-matches (js/matchMedia "(prefers-reduced-motion: reduce)")))))

(defn result-delay-ms
  "Espera del cartel de resultado: pausa + alejamiento, o solo la pausa con
  movimiento reducido (e2e @S04 movimiento reducido: < 2,2 s)."
  []
  (if (reduced-motion?) end-hold-ms (+ end-hold-ms end-zoom-ms)))

(defn- ease [t] (- 1 (* (- 1 t) (- 1 t))))

(defn lerp-tf
  "Transformación intermedia entre `a` y `b` (p de 0 a 1, con suavizado)."
  [a b p]
  (let [k (ease p)
        mix (fn [x y] (+ x (* k (- y x))))]
    {:scale (mix (:scale a) (:scale b))
     :ox (mix (:ox a) (:ox b))
     :oy (mix (:oy a) (:oy b))
     :view (:view a)}))

(defn end-progress
  "0 durante la pausa, de 0 a 1 durante el alejamiento."
  [elapsed]
  (min 1 (max 0 (/ (- elapsed end-hold-ms) end-zoom-ms))))

(defonce ^:private fog-cache (atom {:key nil :canvas nil}))

(defn- fog-mask
  "Velo con un hueco de bordes difuminados (una celda), dibujado una sola vez
  por tamaño: el rectángulo de visión siempre está centrado en la pantalla.
  Difuminado con sombra (compatible con navegadores móviles antiguos)."
  [w h x y vw vh feather]
  (let [k [w h x y vw vh]]
    (if (= k (:key @fog-cache))
      (:canvas @fog-cache)
      (let [c (doto (.createElement js/document "canvas") (set! -width w) (set! -height h))
            ctx (.getContext c "2d")
            off (+ w vw (* 4 feather))
            grow (/ feather 2)]
        (set! (.-fillStyle ctx) (str "rgba(10,12,16," fog-alpha ")"))
        (.fillRect ctx 0 0 w h)
        (set! (.-globalCompositeOperation ctx) "destination-out")
        (set! (.-shadowColor ctx) "#000")
        (set! (.-shadowBlur ctx) feather)
        (set! (.-shadowOffsetX ctx) off)
        (set! (.-fillStyle ctx) "#000")
        (.fillRect ctx (- x grow off) (- y grow) (+ vw feather) (+ vh feather))
        (reset! fog-cache {:key k :canvas c})
        c))))

(defn draw-fog!
  "T28: niebla suave fuera del rectángulo de visión; el terreno se ve, las
  entidades no llegan del servidor. `alpha` atenúa el velo (fin de partida)."
  [ctx [w h] {:keys [scale ox oy view]} alpha]
  (when (and view (pos? alpha))
    (let [[x0 y0 x1 y1] view
          x (js/Math.round (+ ox (* x0 scale)))
          y (js/Math.round (+ oy (* y0 scale)))
          vw (js/Math.round (* (- x1 x0) scale))
          vh (js/Math.round (* (- y1 y0) scale))]
      (.setTransform ctx 1 0 0 1 0 0)
      (set! (.-globalAlpha ctx) alpha)
      (.drawImage ctx (fog-mask w h x y vw vh (js/Math.round (* cell scale))) 0 0)
      (set! (.-globalAlpha ctx) 1))))
