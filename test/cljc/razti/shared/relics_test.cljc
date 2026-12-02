(ns razti.shared.relics-test
  (:require [clojure.test :refer [deftest is testing]]
            [razti.shared.campus :as campus]
            [razti.shared.engine :as engine]
            [razti.shared.fixtures :as f]
            [razti.shared.relics :as relics]
            [razti.shared.rng :as rng]))

(defn- p [room id] (get-in room [:room/players id]))
(defn- step [room & inputs] (engine/tick-game (reduce engine/enqueue-input room inputs)))
(defn- with-relic-state [room id bombs ticks]
  (update-in room [:room/players id] assoc :player/relic-bombs bombs :player/relic-ticks ticks))
(defn- n-bombs [room id] (count (filter #(= id (:bomb/owner %)) (:room/bombs room))))

(deftest ^:S04 escenario-8-revelado-y-recogida
  (let [room (-> (f/playing-room (f/mini-grid 8 8 {[3 2] 2}) {"p1" [1 5] "p2" [6 6]})
                 (assoc :room/relics [{:relic/id "r-1" :relic/pos [3 2] :relic/revealed? false}])
                 (f/with-bombs (f/bomb "b1" "p2" [3 3] 1 1)))
        r1 (step room)]
    (testing "R14: el blast destruye [3 2] y revela la reliquia"
      (is (= 0 (get-in r1 [:room/grid 2 3])))
      (is (= [{:relic/id "r-1" :relic/pos [3 2] :relic/revealed? true}] (:room/relics r1))))
    (testing "R15, R16: p1 entra en [3 2] y la toma"
      (let [calm (nth (iterate engine/tick-game r1) 10)
            _ (is (empty? (:room/blasts calm)))
            r2 (step (assoc-in calm [:room/players "p1" :player/pos] [3 3])
                     {:player-id "p1" :action :move :dir :up :seq 1})]
        (is (= [3 2] (:player/pos (p r2 "p1"))))
        (is (empty? (:room/relics r2)))
        (is (= 7 (:player/relic-bombs (p r2 "p1"))))
        (is (= 600 (:player/relic-ticks (p r2 "p1"))))))))

(deftest ^:S04 escenario-9-bombas-seguidas
  (let [room (-> (f/playing-room (f/mini-grid 10 6) {"p1" [1 1] "p2" [8 4]})
                 (f/with-bombs (f/bomb "b1" "p1" [1 1] 50 1))
                 (with-relic-state "p1" 7 600))
        mv {:player-id "p1" :action :move :dir :right}
        bomb {:player-id "p1" :action :bomb}
        r (-> room
              (step mv) (step bomb)
              (engine/tick-game) (engine/tick-game) (engine/tick-game)
              (step mv) (step bomb))]
    (is (= 3 (n-bombs r "p1")))
    (is (= 5 (:player/relic-bombs (p r "p1"))))))

(deftest ^:S04 escenario-10-acumulacion
  (let [room (with-relic-state (f/playing-room (f/mini-grid 6 6) {"p1" [1 1] "p2" [4 4]}) "p1" 3 200)
        r (relics/collect room "p1")]
    (is (= 10 (:player/relic-bombs (p r "p1"))))
    (is (= 800 (:player/relic-ticks (p r "p1"))))))

(deftest ^:S04 escenario-11-fin-del-efecto
  (let [room (-> (f/playing-room (f/mini-grid 10 6) {"p1" [4 1] "p2" [8 4]})
                 (f/with-bombs (f/bomb "b1" "p1" [1 1] 50 1)
                   (f/bomb "b2" "p1" [2 1] 50 1)
                   (f/bomb "b3" "p1" [3 1] 50 1))
                 (with-relic-state "p1" 4 1))
        r (engine/tick-game room)]
    (is (= 0 (:player/relic-bombs (p r "p1"))))
    (is (= 0 (:player/relic-ticks (p r "p1"))))
    (is (= 3 (n-bombs r "p1")))
    (testing "R18: sin bombas extra no puede colocar otra"
      (is (= 3 (n-bombs (engine/place-bomb r "p1") "p1"))))))

(deftest ^:S04 escenario-12-reparto
  (let [g campus/INITIAL-GRID
        spawns campus/SPAWNS
        deal (fn [seed] (mapv :relic/pos (first (relics/distribute g spawns (rng/seed->state seed) 1))))]
    (testing "R13: misma semilla → mismas 5 posiciones distintas"
      (is (= (deal 42) (deal 42)))
      (is (= 5 (count (set (deal 42))))))
    (testing "Semillas distintas reparten distinto"
      (is (< 1 (count (set (map deal (range 1 30)))))))
    (let [runs (map deal (range 1 1001))
          freq (frequencies (apply concat runs))
          cells (fn [z] (filter #(= z (relics/zone spawns %))
                                (for [y (range 20) x (range 20) :when (= 2 (get-in g [y x]))] [x y])))
          avg (fn [z] (let [cs (cells z)] (/ (reduce + (map #(get freq % 0) cs)) (max 1 (count cs)))))]
      (testing "T32: ninguna reliquia junto a una aparición"
        (is (not-any? #(= :near (relics/zone spawns %)) (keys freq))))
      (testing "T32: no uniforme, las celdas :far salen más del doble que las :mid"
        (is (pos? (avg :mid)))
        (is (> (avg :far) (* 2 (avg :mid))))))))

(deftest ^:S04 revelada-no-se-destruye
  (let [room (-> (f/playing-room (f/mini-grid 8 8) {"p1" [1 6] "p2" [6 6]})
                 (assoc :room/relics [{:relic/id "r-1" :relic/pos [3 2] :relic/revealed? true}])
                 (f/with-bombs (f/bomb "b1" "p2" [3 3] 1 1)))
        r (engine/tick-game room)]
    (is (seq (:room/blasts r)))
    (is (= [{:relic/id "r-1" :relic/pos [3 2] :relic/revealed? true}] (:room/relics r)))))
