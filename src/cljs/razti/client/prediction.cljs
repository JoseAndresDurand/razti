(ns razti.client.prediction
  "Estado de la predicción del movimiento propio y de la interpolación de todos
  (TDD M3/S03 §4, T26, T27). Las reglas son las de razti.shared.predict."
  (:require [razti.shared.config :as config]
            [razti.shared.predict :as predict]))

(defonce ^:private state
  (atom {:me nil            ; uid propio
         :pending []        ; entradas sin confirmar
         :server-pos nil    ; última posición propia del servidor
         :pred-pos nil      ; posición propia predicha
         :my-dir nil        ; última dirección enviada
         :grid nil
         :bomb-cells #{}
         :tweens {}}))      ; uid → {:from :to :t0}

(defn me [] (:me @state))

(defn- current [tw now]
  (when tw (predict/tween (:from tw) (:to tw) (:t0 tw) now config/move-ms)))

(defn- retarget [tweens id to now]
  (let [tw (get tweens id)]
    (cond
      (nil? to) (dissoc tweens id)
      (= to (:to tw)) tweens
      :else (assoc tweens id {:from (current tw now) :to to :t0 now}))))

(defn- repredict [s now]
  (let [p (predict/predict (:server-pos s) (:pending s) (:grid s) (:bomb-cells s))]
    (-> s
        (assoc :pred-pos p)
        (update :tweens retarget (:me s) p now))))

(defn reset-all!
  "QA-CLIENT-STATE-SYNC: al reconectar o fuera de partida, sin pendientes."
  []
  (swap! state assoc :pending [] :tweens {} :pred-pos nil :server-pos nil :my-dir nil))

(defn on-move!
  "Entrada local enviada: se predice de inmediato."
  [input now]
  (swap! state (fn [s]
                 (-> s
                     (update :pending predict/add-pending input)
                     (assoc :my-dir (:dir input))
                     (repredict now)))))

(defn on-snapshot!
  "Reconcilia con el snapshot y actualiza los objetivos de interpolación."
  [snapshot grid uid now]
  (swap! state
         (fn [s]
           (let [players (:players snapshot)
                 mine (get players uid)
                 s (assoc s
                          :me uid
                          :grid grid
                          :bomb-cells (into #{} (map :pos) (:bombs snapshot))
                          :server-pos (:pos mine)
                          :pending (if (and mine (:alive? mine) (= :playing (:status snapshot)))
                                     (predict/reconcile (:pending s) (:last-seq mine))
                                     []))
                 s (if (seq (:pending s)) s (assoc s :my-dir nil))
                 tweens (reduce-kv (fn [acc id {:keys [pos]}]
                                     (if (= id uid) acc (retarget acc id pos now)))
                                   (select-keys (:tweens s) (keys players))
                                   players)]
             (repredict (assoc s :tweens tweens) now)))))

(defn display-pos
  "Posición [x y] (flotante) para dibujar a `id`."
  [id now]
  (current (get-in @state [:tweens id]) now))

(defn moving?
  "¿Se está deslizando `id`?"
  [id now]
  (when-let [tw (get-in @state [:tweens id])]
    (and (:from tw) (< (- now (:t0 tw)) config/move-ms))))

(defn display-dir
  "Dirección del sprite: la última enviada si hay pendientes (propio)."
  [id server-dir]
  (let [s @state]
    (or (when (= id (:me s)) (:my-dir s)) server-dir)))

(defn pred-pos [] (:pred-pos @state))
