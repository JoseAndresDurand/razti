(ns razti.shared.replay-test
  (:require [clojure.test.check.clojure-test :refer [defspec]]
            [clojure.test.check.generators :as gen]
            [clojure.test.check.properties :as prop]
            [razti.shared.engine :as engine]
            [razti.shared.campus :as campus]
            [razti.shared.fixtures :as f]
            [razti.shared.lobby :as lobby]
            [razti.shared.specs :as specs]))

(def ^:private ids ["p1" "p2" "p3" "p4"])

(def ^:private initial
  (f/playing-room (f/mini-grid 7 7 {[3 3] 2 [2 4] 2 [4 2] 2 [3 1] 1})
                  {"p1" [1 1] "p2" [5 1] "p3" [1 5] "p4" [5 5]}))

(def ^:private gen-input
  (gen/one-of
   [(gen/hash-map :player-id (gen/elements ids)
                  :action (gen/return :move)
                  :dir (gen/elements [:up :down :left :right])
                  :seq gen/nat)
    (gen/hash-map :player-id (gen/elements ids)
                  :action (gen/return :bomb)
                  :seq gen/nat)]))

(def ^:private gen-ticks
  (gen/vector (gen/vector gen-input 0 4) 0 60))

(defn- run
  "Todos los estados, del inicial al final, tras encolar y ejecutar cada tick."
  [room ticks]
  (reductions (fn [r inputs]
                (engine/tick-game (reduce engine/enqueue-input r inputs)))
              room
              ticks))

;; Escenario 7 del brief §8: mismas entradas → mismo estado.
(defspec ^:S01 escenario-7-replay 100
  (prop/for-all [ticks gen-ticks]
                (let [a (run initial ticks)
                      b (run initial ticks)]
                  (and (= (last a) (last b))
                       (every? specs/valid-room? a)))))

;; S04, C49: misma semilla + mismas entradas → mismo estado (con reliquias).
(def ^:private campus-room
  (let [r (reduce (fn [r [id n]] (:room (lobby/join-room r {:code "UNSA2" :player-id id :name n})))
                  (lobby/new-room {:code "UNSA2" :player-id "p1" :name "P1"
                                   :grid campus/INITIAL-GRID :spawns campus/SPAWNS})
                  [["p2" "P2"] ["p3" "P3"] ["p4" "P4"]])]
    (:room (lobby/start-game r "p1" 123456))))

(defspec ^:S04 replay-con-semilla 50
  (prop/for-all [ticks gen-ticks]
                (let [a (run campus-room ticks)
                      b (run campus-room ticks)]
                  (and (= (last a) (last b))
                       (= 5 (count (:room/relics campus-room)))
                       (every? specs/valid-room? a)))))
