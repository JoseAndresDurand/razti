(ns razti.shared.predict
  "Predicción, reconciliación e interpolación del movimiento (C46; TDD M3/S03
  §4, T26, T27). Puras: el cliente las aplica; las pruebas corren en JVM y Node."
  (:require [razti.shared.engine :as engine]
            [razti.shared.grid :as grid]))

(def max-pending
  "SEC-DOS-UNBOUNDED: tope de entradas sin confirmar."
  64)

(defn predict
  "Aplica en orden los :move pendientes desde la posición del servidor con la
  misma regla que el motor (can-enter?). Las bombas no se predicen."
  [server-pos pending g bomb-cells]
  (reduce (fn [pos {:keys [action dir]}]
            (if (and pos (= action :move))
              (let [target (grid/step pos dir)]
                (if (engine/can-enter? g bomb-cells false target) target pos))
              pos))
          server-pos
          pending))

(defn reconcile
  "Quita las entradas ya procesadas por el servidor (:seq ≤ last-seq)."
  [pending last-seq]
  (filterv #(> (:seq %) (or last-seq 0)) pending))

(defn add-pending
  "Agrega una entrada descartando las más antiguas por encima del tope."
  [pending input]
  (let [p (conj (vec pending) input)]
    (if (> (count p) max-pending) (subvec p (- (count p) max-pending)) p)))

(defn tween
  "T27: posición [x y] interpolada linealmente en `move-ms`. Sin origen o con un
  salto de 2 o más celdas (corrección del servidor) → `to`."
  [from to t0 now move-ms]
  (if (or (nil? from)
          (> (max (abs (- (first to) (first from)))
                  (abs (- (second to) (second from))))
             1.5))
    to
    (let [t (min 1 (max 0 (/ (- now t0) move-ms)))]
      [(+ (first from) (* t (- (first to) (first from))))
       (+ (second from) (* t (- (second to) (second from))))])))
