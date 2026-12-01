(ns razti.client.core
  "Entrada del cliente: estado, vistas (lobby / sala / juego / resultado) y
  acciones (TDD M2/S02 §4). Textos con textContent, nunca innerHTML."
  (:require [razti.client.camera :as camera]
            [razti.client.input :as input]
            [razti.client.prediction :as prediction]
            [razti.client.render :as render]
            [razti.client.touch :as touch]
            [razti.client.ws :as ws]
            [razti.shared.config :as config]))

(defonce app (atom {:screen :lobby
                    :conn {:open? false :type nil :echo-ms nil}
                    :room nil
                    :snapshot nil
                    :grid nil
                    :error nil
                    :notice nil
                    :rotate-hinted? false
                    :result-ready? false
                    :debug-grid? false}))

(def ^:private error-messages
  {:room-full "La sala está llena (4 jugadores)."
   :room-not-found "No existe una sala con ese código."
   :name-taken "Ese nombre ya está en la sala."
   :game-in-progress "La partida ya empezó."
   :server-full "El servidor está lleno; prueba más tarde."
   :already-in-room "Ya estás en una sala."
   :not-enough-players "Se necesitan al menos 2 jugadores."
   :room-closed "La sala se cerró por inactividad."})

(def ^:private generic-error "No se pudo completar la acción.")

(defn- el [id] (.getElementById js/document id))

(defn status-text
  "T21: tipo de conexión y eco."
  [{:keys [open? type echo-ms]}]
  (if-not open?
    "Desconectado"
    (str "Conexión: " (if (= type :ws) "WebSocket" "Ajax (sin WebSocket)")
         (when echo-ms (str " · eco " echo-ms " ms")))))

;; UX-02: render! corre en cada snapshot (20 Hz); solo se toca el DOM si el
;; valor cambia, para que las regiones vivas (role="status") no se reanuncien.
(defn- show! [id visible?]
  (let [e (el id)
        hidden? (not visible?)]
    (when (not= hidden? (.-hidden e))
      (set! (.-hidden e) hidden?))))

(defn- text! [id s]
  (let [e (el id)
        v (or s "")]
    (when (not= v (.-textContent e))
      (set! (.-textContent e) v))))

;; ---------------------------------------------------------------------------
;; Vistas

(defn- render-players! [players]
  (let [ul (el "room-players")]
    (set! (.-textContent ul) "")
    (doseq [{:keys [name join-order connected?]} players]
      (let [li (.createElement js/document "li")
            swatch (.createElement js/document "span")]
        (set! (.-className swatch) "swatch")
        (set! (.. swatch -style -backgroundColor) (nth config/player-colors join-order "#888888"))
        (.setAttribute swatch "aria-hidden" "true")
        (.appendChild li swatch)
        (.appendChild li (.createTextNode js/document (str name (when-not connected? " (desconectado)"))))
        (.appendChild ul li)))))

(defn- winner-text [{:keys [winner players]}]
  (if (= winner :draw)
    "Empate"
    (str "Ganó " (some #(when (= winner (:id %)) (:name %)) players))))

(defn- spectator-text
  "R21: barra del eliminado; nil si no aplica."
  [snapshot me]
  (when (and (= :playing (:status snapshot))
             (false? (get-in snapshot [:players me :alive?])))
    (let [target (get-in snapshot [:view :spectating])]
      (str "Eliminado · observando a " (get-in snapshot [:players target :name] "…")))))

(defn- portrait? [] (> js/window.innerHeight js/window.innerWidth))

(defn- render! [{:keys [screen conn room error snapshot notice rotate-hinted? result-ready?]}]
  (let [me (ws/my-uid)
        owner? (and room (= me (:owner room)))
        spec (when (= screen :game) (spectator-text snapshot me))]
    (show! "spectator" (some? spec))
    (when spec (text! "spectator-text" spec))
    (text! "notice" notice)
    ;; T28: en vertical se sugiere girar el celular, una vez.
    (when (and (= screen :game) (not rotate-hinted?) (portrait?))
      (js/setTimeout #(swap! app assoc :rotate-hinted? true) 0)
      (show! "rotate-hint" true)
      (js/setTimeout #(show! "rotate-hint" false) 4000))
    (show! "lobby" (= screen :lobby))
    (show! "room" (= screen :room))
    (show! "game" (= screen :game))
    (text! "status" (status-text conn))
    (text! "error" error)
    (when room
      (text! "room-code" (:code room))
      (render-players! (:players room))
      (show! "start-game" (and owner?
                               (= :waiting (:status room))
                               (>= (count (:players room)) config/min-players-to-start)))
      (let [finished? (and (= :finished (:status room)) result-ready?)]
        (show! "result" finished?)
        (when finished?
          (text! "result-text" (winner-text room)))
        (show! "restart" (and finished? owner?))))))

;; ---------------------------------------------------------------------------
;; Eventos del servidor

(defn- screen-for [status]
  (if (= status :waiting) :room :game))

(defn- on-push [[id data]]
  (case id
    :razti/room (do (when (not= :playing (:status data)) (prediction/reset-all!))
                    ;; El cartel de resultado espera a que la cámara termine de alejarse.
                    (if (= :finished (:status data))
                      (when-not (= :finished (get-in @app [:room :status]))
                        (js/setTimeout #(swap! app assoc :result-ready? true)
                                       (+ camera/end-hold-ms camera/end-zoom-ms)))
                      (swap! app assoc :result-ready? false))
                    (swap! app assoc
                           :room data
                           :screen (screen-for (:status data))
                           :error nil))
    :razti/snapshot (let [s (swap! app (fn [s]
                                         (cond-> (assoc s :snapshot data)
                                           (:grid data) (assoc :grid (:grid data)))))]
                      (prediction/on-snapshot! data (:grid s) (ws/my-uid) (js/performance.now)))
    :razti/error (let [reason (:reason data)]
                   (swap! app (fn [s]
                                (cond-> (assoc s :error (get error-messages reason generic-error))
                                  (= reason :room-closed) (assoc :screen :lobby :room nil
                                                                 :snapshot nil :grid nil)))))
    nil))

;; ---------------------------------------------------------------------------
;; Acciones

(defn- request! [ev on-ok]
  (ws/send! ev 5000
            (fn [reply]
              (cond
                (:ok reply) (on-ok (:ok reply))
                (:error reply) (swap! app assoc :error (get error-messages (:error reply) generic-error))
                :else (swap! app assoc :error generic-error)))))

(defn- input-value [id] (.trim (.-value (el id))))

(defn- valid-name? [s] (boolean (re-matches #"[A-Za-z0-9_-]{1,12}" s)))

(defn- create-room! []
  (let [n (input-value "name")]
    (if (valid-name? n)
      (request! [:razti/create-room {:name n}] (fn [_] nil))
      (swap! app assoc :error "El nombre debe tener de 1 a 12 letras, números, «_» o «-»."))))

(defn- join-room! []
  (let [n (input-value "name")
        code (.toUpperCase (input-value "code"))]
    (cond
      (not (valid-name? n))
      (swap! app assoc :error "El nombre debe tener de 1 a 12 letras, números, «_» o «-».")
      (not (re-matches #"[ABCDEFGHJKLMNPQRSTUVWXYZ2-9]{5}" code))
      (swap! app assoc :error "El código tiene 5 caracteres.")
      :else (request! [:razti/join-room {:code code :name n}] (fn [_] nil)))))

(defn- leave-room! []
  (request! [:razti/leave-room {}]
            (fn [_] (swap! app assoc :screen :lobby :room nil :snapshot nil :grid nil :error nil))))

(defn- sync! []
  (prediction/reset-all!)
  (ws/send! [:razti/sync {}] 5000
            (fn [reply]
              (when (:ok reply)
                (if-let [room (get-in reply [:ok :room])]
                  (swap! app assoc :room room :screen (screen-for (:status room)))
                  ;; QA-06: el servidor ya no nos tiene en una sala → volver al lobby.
                  (when (not= :lobby (:screen @app))
                    (swap! app assoc :screen :lobby :room nil :snapshot nil :grid nil)))))))

(def ^:private code-re #"[ABCDEFGHJKLMNPQRSTUVWXYZ2-9]{5}")

(defn- join-from-link!
  "C52, T30: ?sala=CODIGO validado antes de rellenar el campo (con .value)."
  []
  (let [raw (.get (js/URLSearchParams. js/location.search) "sala")
        code (some-> raw .toUpperCase)]
    (when (and code (re-matches code-re code))
      (set! (.-value (el "code")) code)
      (.focus (el "name")))))

(defn- share-link! []
  (when-let [code (get-in @app [:room :code])]
    (let [url (str js/location.origin "/?sala=" code)]
      (if (.-share js/navigator)
        (-> (.share js/navigator #js {:title "RAZTI" :url url})
            (.catch (fn [_] nil)))
        (-> (.writeText js/navigator.clipboard url)
            (.then #(swap! app assoc :notice "Enlace copiado"))
            (.catch #(swap! app assoc :notice url)))))))

(defn- on-click! [id f]
  (.addEventListener (el id) "click" (fn [e] (.preventDefault e) (f))))

(defn init []
  (on-click! "create-room" create-room!)
  (on-click! "join-room" join-room!)
  (on-click! "start-game" #(request! [:razti/start-game {}] (fn [_] nil)))
  (on-click! "leave-room" leave-room!)
  (on-click! "leave-game" leave-room!)
  (on-click! "restart" #(request! [:razti/restart {}] (fn [_] nil)))
  (on-click! "spectate-next" #(ws/send! [:razti/spectate {}]))
  (on-click! "share-link" share-link!)
  (join-from-link!)
  (add-watch app ::render (fn [_ _ _ s] (render! s)))
  (render! @app)
  (render/load-assets!)
  (render/start! app (el "game-canvas"))
  (input/install! app)
  (touch/install!)
  (ws/connect! app on-push sync!))
