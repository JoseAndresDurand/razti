(ns razti.shared.vision-test
  (:require [clojure.test :refer [deftest is testing]]
            [razti.shared.fixtures :as f]
            [razti.shared.vision :as vision]))

(def ^:private g (f/mini-grid 16 16))

(deftest ^:S03 borde
  (testing "T23. Rectángulo 11×7: dx ≤ 5 y dy ≤ 3"
    (is (vision/visible? [8 8] [13 8] 5 3))
    (is (not (vision/visible? [8 8] [14 8] 5 3)))
    (is (vision/visible? [8 8] [8 11] 5 3))
    (is (not (vision/visible? [8 8] [8 12] 5 3)))
    (is (vision/visible? [8 8] [3 5] 5 3))
    (is (not (vision/visible? [8 8] [12 12] 5 3)) "dx 4 con dy 4 → no (rectángulo, no cuadrado)")))

(deftest ^:S03 escenario-13-filtrado
  (let [room (-> (f/playing-room g {"p1" [3 3] "p2" [12 12]})
                 (f/with-bombs (f/bomb "b1" "p2" [12 12] 30 2)
                   (f/bomb "b2" "p1" [4 3] 30 2)))
        s (vision/player-snapshot room "p1" -1)]
    (testing "R20. p1 se ve a sí mismo y no a p2 (ni su nombre)"
      (is (= #{"p1"} (set (keys (:players s)))))
      (is (not (re-find #"P2" (pr-str (:players s))))))
    (testing "R20. La bomba lejana no aparece; la cercana sí"
      (is (= [{:pos [4 3] :ticks-left 30}] (:bombs s))))
    (testing "R20, #9. La grilla completa va cuando cambia la versión"
      (is (= g (:grid s)))
      (is (not (contains? (vision/player-snapshot room "p1" 0) :grid))))
    (testing "Vista"
      (is (= {:center [3 3] :rx 5 :ry 3 :spectating nil} (:view s))))))

(deftest ^:S03 escenario-14-espectador
  (let [room (-> (f/playing-room g {"p1" [3 3] "p2" [12 12] "p3" [13 3]})
                 (assoc-in [:room/players "p1" :player/alive?] false))]
    (testing "T25. Sin :spectating, observa al primer vivo por join-order"
      (let [s (vision/player-snapshot room "p1" -1)]
        (is (= [12 12] (get-in s [:view :center])))
        (is (= "p2" (get-in s [:view :spectating])))
        (is (contains? (:players s) "p2"))
        (is (contains? (:players s) "p1") "el propio, aunque muerto")
        (is (false? (get-in s [:players "p1" :alive?])))
        (is (not (contains? (:players s) "p3")))))
    (testing "R21. Con :spectating p3, ve lo que ve p3"
      (let [s (vision/player-snapshot (assoc-in room [:room/players "p1" :player/spectating] "p3") "p1" -1)]
        (is (= [13 3] (get-in s [:view :center])))
        (is (= #{"p1" "p3"} (set (keys (:players s)))))))
    (testing "Si el observado muere, vuelve al primer vivo"
      (let [r (-> room
                  (assoc-in [:room/players "p1" :player/spectating] "p3")
                  (assoc-in [:room/players "p3" :player/alive?] false))]
        (is (= "p2" (get-in (vision/player-snapshot r "p1" -1) [:view :spectating])))))))

(deftest ^:S03 fin-de-partida
  (testing "R22. Con :finished, todo sin filtrar"
    (let [room (-> (f/playing-room g {"p1" [3 3] "p2" [12 12]})
                   (assoc :room/status :finished :room/winner "p1")
                   (f/with-bombs (f/bomb "b1" "p2" [12 12] 30 2))
                   (assoc :room/blasts [{:blast/id "bl" :blast/cells [[12 12] [12 13]] :blast/ticks-left 3}]))
          s (vision/player-snapshot room "p1" 0)]
      (is (= #{"p1" "p2"} (set (keys (:players s)))))
      (is (= 1 (count (:bombs s))))
      (is (= [{:cells [[12 12] [12 13]]}] (:blasts s)))
      (is (nil? (get-in s [:view :center]))))))

(deftest ^:S03 blast-recortado
  (testing "T24. Solo las celdas visibles; un blast totalmente fuera no se envía"
    (let [room (assoc (f/playing-room g {"p1" [3 3] "p2" [12 12]})
                      :room/blasts [{:blast/id "a" :blast/cells [[8 3] [9 3] [10 3]] :blast/ticks-left 3}
                                    {:blast/id "b" :blast/cells [[12 12]] :blast/ticks-left 3}])
          s (vision/player-snapshot room "p1" 0)]
      (is (= [{:cells [[8 3]]}] (:blasts s))))))

(deftest ^:S04 reliquias-y-hud
  (let [room (-> (f/playing-room g {"p1" [3 3] "p2" [12 12]})
                 (assoc :room/seed 777 :room/rng 999
                        :room/relics [{:relic/id "r-1" :relic/pos [4 3] :relic/revealed? false}
                                      {:relic/id "r-2" :relic/pos [5 4] :relic/revealed? true}
                                      {:relic/id "r-3" :relic/pos [12 11] :relic/revealed? true}])
                 (assoc-in [:room/players "p1" :player/relic-bombs] 7)
                 (assoc-in [:room/players "p1" :player/relic-ticks] 600)
                 (f/with-bombs (f/bomb "b1" "p1" [3 3] 30 2)))
        s (vision/player-snapshot room "p1" -1)]
    (testing "R20: ocultas nunca; reveladas solo si son visibles"
      (is (= [{:pos [5 4]}] (:relics s))))
    (testing "Sin semilla ni estado del PRNG en ningún nivel"
      (is (not (re-find #"777|999|seed|rng" (pr-str s)))))
    (testing "T35: HUD solo en la entrada propia"
      (is (= 7 (get-in s [:players "p1" :bombs-available])))
      (is (= 600 (get-in s [:players "p1" :relic-ticks])))
      (is (= #{"p1" "p2"} (:alive-ids s)))
      (let [s2 (vision/player-snapshot (assoc-in room [:room/players "p2" :player/pos] [4 4]) "p1" -1)]
        (is (contains? (:players s2) "p2"))
        (is (not (contains? (get-in s2 [:players "p2"]) :bombs-available)))))))
