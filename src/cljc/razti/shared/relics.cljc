(ns razti.shared.relics
  "Reliquias (brief v1.2 R12–R18, C48, C49; TDD M3/S04 §4, T32, T33). Puras."
  (:require [razti.shared.config :as config]
            [razti.shared.grid :as grid]
            [razti.shared.rng :as rng]))

(defn zone
  "T32: zona según la distancia de Chebyshev a la aparición más cercana."
  [spawns [x y]]
  (let [d (reduce min ##Inf (map (fn [[sx sy]] (max (abs (- x sx)) (abs (- y sy)))) spawns))]
    (cond (<= d 2) :near
          (<= d 4) :mid
          :else :far)))

(defn weight [spawns pos]
  (get config/relic-zone-weights (zone spawns pos) 0))

(defn- soft-blocks [g]
  (for [y (range (count g)) x (range (count (nth g y)))
        :when (= 2 (grid/cell g [x y]))]
    [x y]))

(defn- pick-weighted
  "Elige un índice de `ws` (pesos > 0) con el PRNG. → [i s']"
  [ws s]
  (let [total (reduce + ws)
        [k s'] (rng/rand-int* s total)]
    [(loop [i 0 acc 0]
       (let [acc (+ acc (nth ws i))]
         (if (< k acc) i (recur (inc i) acc))))
     s']))

(defn distribute
  "R12, R13: hasta `relics-per-game` soft-blocks distintos con peso > 0, por
  muestreo ponderado sin reemplazo. → [relics s'] (ids desde `next-id`)."
  [g spawns s next-id]
  (loop [cands (vec (filter #(pos? (weight spawns %)) (soft-blocks g)))
         s s
         picked []]
    (if (or (empty? cands) (= (count picked) config/relics-per-game))
      [(vec (map-indexed (fn [i pos] {:relic/id (str "r-" (+ next-id i))
                                      :relic/pos pos
                                      :relic/revealed? false})
                         picked))
       s]
      (let [[i s'] (pick-weighted (mapv #(weight spawns %) cands) s)]
        (recur (into (subvec cands 0 i) (subvec cands (inc i))) s' (conj picked (nth cands i)))))))

(defn reveal
  "R14: revela las reliquias de las celdas destruidas."
  [relics destroyed]
  (mapv #(if (contains? destroyed (:relic/pos %)) (assoc % :relic/revealed? true) %) relics))

(defn collect
  "R15–R17: el jugador recibe 7 bombas extra y 600 ticks, sumados a lo que tenga."
  [room player-id]
  (update-in room [:room/players player-id]
             (fn [p] (-> p
                         (update :player/relic-bombs (fnil + 0) config/relic-bombs)
                         (update :player/relic-ticks (fnil + 0) config/relic-ticks)))))

(defn- run-clocks
  "R18: baja el reloj; al llegar a 0, las bombas extra se pierden."
  [room]
  (update room :room/players update-vals
          (fn [p]
            (let [t (or (:player/relic-ticks p) 0)]
              (cond
                (> t 1) (assoc p :player/relic-ticks (dec t))
                (= t 1) (assoc p :player/relic-ticks 0 :player/relic-bombs 0)
                :else p)))))

(defn- pick-up
  "R15: cada jugador vivo sobre una reliquia revelada la toma."
  [room]
  (reduce (fn [r {:relic/keys [id pos revealed?]}]
            (if-let [p (and revealed?
                            (some #(when (and (:player/alive? %) (= pos (:player/pos %))) %)
                                  (sort-by :player/join-order (vals (:room/players r)))))]
              (-> r
                  (collect (:player/id p))
                  (update :room/relics (fn [rs] (filterv #(not= id (:relic/id %)) rs))))
              r))
          room
          (:room/relics room)))

(defn tick-relics
  "R10 paso 6, T33: primero el reloj, después la recogida."
  [room]
  (-> room run-clocks pick-up))
