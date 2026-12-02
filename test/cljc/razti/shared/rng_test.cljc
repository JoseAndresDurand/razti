(ns razti.shared.rng-test
  (:require [clojure.test :refer [deftest is testing]]
            [razti.shared.rng :as rng]))

(deftest ^:S04 park-miller
  (testing "T31: valores fijos de la semilla 1 (idénticos en JVM y JS)"
    (is (= [48271 182605794 1291394886]
           (take 3 (rest (iterate rng/next-state (rng/seed->state 1)))))))
  (testing "Misma semilla → misma secuencia"
    (is (= (take 50 (iterate rng/next-state (rng/seed->state 987654)))
           (take 50 (iterate rng/next-state (rng/seed->state 987654))))))
  (testing "rand-int* en [0, n)"
    (is (every? #(< -1 % 7)
                (map first (take 500 (rest (iterate (fn [[_ s]] (rng/rand-int* s 7)) [0 (rng/seed->state 5)]))))))))
