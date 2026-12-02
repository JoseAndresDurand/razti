(ns razti.shared.rng
  "PRNG puro y portable (TDD M3/S04, T31): Park–Miller, s' = s · 48271 mod 2³¹−1.
  Todos los productos son < 2⁵³, así que da los mismos números en la JVM y en JS.
  La semilla la genera el servidor; aquí solo se avanza el estado.")

(def ^:private m 2147483647)
(def ^:private a 48271)

(defn seed->state
  "Cualquier entero → estado válido en [1, m−1]."
  [seed]
  (inc (mod (dec (abs (long seed))) (dec m))))

(defn next-state [s]
  (mod (* s a) m))

(defn rand-int*
  "→ [k s'] con k en [0, n)."
  [s n]
  (let [s' (next-state s)]
    [(mod s' n) s']))
