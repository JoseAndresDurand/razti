(ns razti.client.hud
  "HUD en el DOM sobre el canvas (TDD M3/S04 §4, T35): jugadores (atenuados si
  fueron eliminados), bombas disponibles, barra de reliquia y punto de
  conexión. Solo toca el DOM cuando cambia lo que muestra (lección de UX-02)."
  (:require [razti.shared.config :as config]))

(defn- el [id] (.getElementById js/document id))

(defn conn-level
  "T35: :good < 200 ms, :fair < 450 ms, :bad ≥ 450 ms o sin conexión. Mientras
  llega el primer eco de una conexión abierta, :fair."
  [{:keys [open? echo-ms]}]
  (cond
    (not open?) :bad
    (nil? echo-ms) :fair
    (< echo-ms 200) :good
    (< echo-ms 450) :fair
    :else :bad))

(def ^:private conn-label
  {:good "Conexión: buena" :fair "Conexión: regular" :bad "Conexión: mala"})

(defn relic-seconds
  "Segundos que le quedan al reloj de la reliquia (redondeo hacia arriba)."
  [ticks]
  (js/Math.ceil (/ ticks config/tick-rate-hz)))

(defn view
  "Datos que pinta el HUD; nil si no hay partida en juego."
  [{:keys [screen room snapshot conn]} me]
  (when (and (= screen :game) (= :playing (:status snapshot)))
    (let [alive (:alive-ids snapshot)
          own (get-in snapshot [:players me])
          rt (or (:relic-ticks own) 0)]
      {:players (mapv (fn [{:keys [id name join-order]}]
                        {:name name :join-order join-order :alive? (contains? alive id)})
                      (sort-by :join-order (:players room)))
       :bombs (when (:alive? own) (:bombs-available own))
       :relic (when (and (:alive? own) (pos? rt))
                {:bombs (or (:relic-bombs own) 0)
                 :seconds (relic-seconds rt)
                 :ratio (min 1 (/ rt config/relic-ticks))
                 :warn? (<= rt config/relic-warn-ticks)})
       :conn (conn-level conn)})))

;; ---------------------------------------------------------------------------
;; DOM

(defonce ^:private last-view (atom ::none))

(defn- render-players! [players]
  (let [ul (el "hud-players")]
    (set! (.-textContent ul) "")
    (doseq [{:keys [name join-order alive?]} players]
      (let [li (.createElement js/document "li")
            swatch (.createElement js/document "span")]
        (set! (.-className swatch) "swatch")
        (set! (.. swatch -style -backgroundColor) (nth config/player-colors join-order "#888888"))
        (.setAttribute swatch "aria-hidden" "true")
        (.appendChild li swatch)
        (.appendChild li (.createTextNode js/document name))
        (when-not alive?
          (.add (.-classList li) "dead")
          (.setAttribute li "aria-label" (str name ", eliminado")))
        (.appendChild ul li)))))

(defn render!
  "Pinta `v` (resultado de `view`) solo si cambió desde la última vez."
  [v]
  (when (not= v @last-view)
    (let [old @last-view]
      (reset! last-view v)
      (set! (.-hidden (el "hud")) (nil? v))
      (when v
        (when (not= (:players v) (when (map? old) (:players old)))
          (render-players! (:players v)))
        (let [bombs (el "hud-bombs")]
          (set! (.-hidden bombs) (nil? (:bombs v)))
          (set! (.-textContent bombs) (str "💣 " (:bombs v))))
        (let [dot (el "hud-conn")]
          (set! (.-className dot) (str "conn-dot conn-" (name (:conn v))))
          (.setAttribute dot "aria-label" (conn-label (:conn v))))
        (let [relic (:relic v)
              box (el "hud-relic")]
          (set! (.-hidden box) (nil? relic))
          (when relic
            (.toggle (.-classList box) "warn" (:warn? relic))
            (set! (.-textContent (el "hud-relic-text"))
                  (str "Reliquia · " (:bombs relic) " · " (:seconds relic) " s"))
            (set! (.. (el "hud-relic-fill") -style -width)
                  (str (* 100 (:ratio relic)) "%"))))))))
