(ns razti.shared.vision
  "Vista de un jugador (brief v1.2 R19–R22; TDD M3/S03 §4, T23–T25). Pura: el
  servidor la usa para enviar a cada jugador solo lo que ve (anti-trampa)."
  (:require [razti.shared.config :as config]))

(defn- own-hud
  "T35: datos del HUD que solo recibe el propio jugador."
  [room p]
  (let [active (count (filter #(= (:player/id p) (:bomb/owner %)) (:room/bombs room)))
        rb (or (:player/relic-bombs p) 0)
        rt (or (:player/relic-ticks p) 0)]
    {:bombs-available (+ (max 0 (- config/max-bombs-per-player active))
                         (if (pos? rt) rb 0))
     :relic-bombs rb
     :relic-ticks rt}))

(defn visible?
  "T23: rectángulo |dx| ≤ rx y |dy| ≤ ry centrado en `center`."
  [[cx cy] [x y] rx ry]
  (and (<= (abs (- x cx)) rx)
       (<= (abs (- y cy)) ry)))

(defn- first-alive [room]
  (->> (vals (:room/players room))
       (filter :player/alive?)
       (sort-by :player/join-order)
       first))

(defn observed-id
  "Jugador cuya vista recibe `uid`: él mismo si está vivo; si no, el que observa
  (o el primer vivo por join-order, T25)."
  [room uid]
  (let [p (get-in room [:room/players uid])]
    (cond
      (nil? p) nil
      (:player/alive? p) uid
      :else (let [target (get-in room [:room/players (:player/spectating p)])]
              (if (:player/alive? target)
                (:player/id target)
                (:player/id (first-alive room)))))))

(defn view-center
  "Centro de la vista de `uid`; nil con la partida terminada (R22) o sin a quién observar."
  [room uid]
  (when (not= :finished (:room/status room))
    (some->> (observed-id room uid) (vector :room/players) (get-in room) :player/pos)))

(defn- player-entry [p]
  {:name (:player/name p)
   :pos (:player/pos p)
   :dir (:player/dir p)
   :alive? (:player/alive? p)
   :join-order (:player/join-order p)
   :last-seq (:player/last-seq p)})

(defn player-snapshot
  "Snapshot de `uid`: el suyo siempre; jugadores, bombas y celdas de blasts solo
  si son visibles (T24); la grilla completa cuando cambia su versión (R20, #9).
  Con :finished, todo sin filtrar (R22)."
  [room uid last-grid-version]
  (let [rx config/vision-rx
        ry config/vision-ry
        finished? (= :finished (:room/status room))
        center (view-center room uid)
        sees? (fn [pos] (or finished? (and center pos (visible? center pos rx ry))))
        gv (:room/grid-version room)]
    (cond-> {:tick (:room/tick room)
             :status (:room/status room)
             :winner (:room/winner room)
             :grid-version gv
             :players (into {}
                            (keep (fn [[id p]]
                                    (cond
                                      (= id uid) [id (merge (player-entry p) (own-hud room p))]
                                      (sees? (:player/pos p)) [id (player-entry p)])))
                            (:room/players room))
             :bombs (into []
                          (comp (filter #(sees? (:bomb/pos %)))
                                (map (fn [b] {:pos (:bomb/pos b) :ticks-left (:bomb/ticks-left b)})))
                          (:room/bombs room))
             :blasts (into []
                           (keep (fn [b]
                                   (let [cells (filterv sees? (:blast/cells b))]
                                     (when (seq cells) {:cells cells}))))
                           (:room/blasts room))
             ;; R20: solo las reliquias reveladas y visibles; las ocultas nunca.
             :relics (into []
                           (comp (filter :relic/revealed?)
                                 (filter #(sees? (:relic/pos %)))
                                 (map (fn [r] {:pos (:relic/pos r)})))
                           (:room/relics room))
             :alive-ids (into #{} (comp (filter :player/alive?) (map :player/id))
                              (vals (:room/players room)))
             :view {:center center
                    :rx rx
                    :ry ry
                    :spectating (let [o (observed-id room uid)] (when (not= o uid) o))}}
      (not= gv last-grid-version) (assoc :grid (:room/grid room)))))
