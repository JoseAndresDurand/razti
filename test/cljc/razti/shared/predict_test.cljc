(ns razti.shared.predict-test
  (:require [clojure.test :refer [deftest is testing]]
            [razti.shared.fixtures :as f]
            [razti.shared.predict :as predict]))

(def ^:private g (f/mini-grid 8 8 {[4 2] 2}))

(deftest ^:S03 prediccion
  (testing "Aplica 2 movimientos válidos y descarta el bloqueado"
    (is (= [3 2] (predict/predict [1 2] [{:seq 1 :action :move :dir :right}
                                         {:seq 2 :action :move :dir :right}
                                         {:seq 3 :action :move :dir :right}]
                                  g #{}))))
  (testing "Una bomba bloquea; las entradas :bomb no mueven"
    (is (= [1 2] (predict/predict [1 2] [{:seq 1 :action :bomb}
                                         {:seq 2 :action :move :dir :right}]
                                  g #{[2 2]})))))

(deftest ^:S03 reconciliacion
  (let [p [{:seq 3} {:seq 4} {:seq 5}]]
    (is (= [{:seq 5}] (predict/reconcile p 4)))
    (is (= p (predict/reconcile p nil)))
    (is (= [] (predict/reconcile p 9)))))

(deftest ^:S03 tope-de-pendientes
  (let [p (reduce predict/add-pending [] (map (fn [i] {:seq i}) (range 100)))]
    (is (= predict/max-pending (count p)))
    (is (= 99 (:seq (peek p))))))

(deftest ^:S03 interpolacion
  (testing "T27"
    (is (= [2 3] (predict/tween [2 3] [3 3] 1000 1000 200)))
    (is (= [3 3] (predict/tween [2 3] [3 3] 1000 1200 200)))
    (is (= [2.5 3.0] (mapv double (predict/tween [2 3] [3 3] 1000 1100 200))))
    (is (= [5 3] (predict/tween [3 3] [5 3] 1000 1100 200)) "salto de 2 celdas")
    (is (= [3 3] (predict/tween nil [3 3] 1000 1100 200)))))

(deftest ^:S03 interpolacion-encadenada
  (testing "Retarget a media transición: no salta"
    (is (= [2.9 3] (predict/tween [2.9 3] [4 3] 1000 1000 200)))))
