(ns razti.client.ws
  "Cliente Sente: conexión, eco (T21) y eventos del servidor."
  (:require [taoensso.sente :as sente]
            [taoensso.sente.packers.transit :as transit]))

(defonce ^:private conn (atom nil))

(defn- csrf-token []
  (some-> (.querySelector js/document "meta[name=csrf-token]")
          (.getAttribute "content")))

(defn my-uid
  "uid de esta sesión (lo asigna el servidor en el handshake)."
  []
  (some-> @conn :state deref :uid))

(defn send!
  "Envía un evento al servidor. Con timeout y callback espera respuesta."
  ([ev]
   (when-let [f (:send-fn @conn)] (f ev)))
  ([ev timeout-ms cb]
   (when-let [f (:send-fn @conn)] (f ev timeout-ms cb))))

(defn- now-ms []
  (js/Math.round (js/performance.now)))

(defn echo!
  "T21, T35: mide el eco; core lo repite cada 5 s mientras haya conexión."
  [app]
  (let [t (now-ms)]
    (send! [:razti/echo {:t t}] 5000
           (fn [reply]
             (when (and (sente/cb-success? reply) (= t (:t reply)))
               (swap! app assoc-in [:conn :echo-ms] (- (now-ms) t)))))))

(defn- handle!
  "Sente 1.22 entrega los eventos del servidor sin envolver en :chsk/recv
  (`:wrap-recv-evs? false` por defecto): todo lo que no es :chsk/* es un push."
  [app on-push on-open {:keys [id ?data]}]
  (cond
    (= id :chsk/state) (let [[_ new-state] ?data]
                         (swap! app assoc :conn {:open? (boolean (:open? new-state))
                                                 :type (:type new-state)
                                                 :echo-ms nil})
                         (when (:open? new-state)
                           (echo! app)
                           (on-open)))
    (= "chsk" (namespace id)) nil
    :else (on-push [id ?data])))

(defn connect!
  "Abre el canal (:auto: WebSocket, o Ajax si la red no lo permite)."
  [app on-push on-open]
  (let [{:keys [ch-recv] :as c} (sente/make-channel-socket-client!
                                 "/chsk" (csrf-token)
                                 {:type :auto :packer (transit/get-packer)})]
    (reset! conn c)
    (sente/start-client-chsk-router! ch-recv #(handle! app on-push on-open %))))
