(ns razti.server.loop
  "Reloj de 20 Hz por sala y snapshots por jugador (TDD M2/S02 §4, M3/S03 §4; núcleo T13, T14)."
  (:require [razti.shared.config :as config]
            [razti.shared.engine :as engine]
            [razti.shared.vision :as vision]
            [razti.server.log :refer [log]]
            [razti.server.rooms :as rooms])
  (:import (java.util.concurrent Executors ScheduledExecutorService ThreadFactory TimeUnit)))

(set! *warn-on-reflection* true)

(defn new-executor
  "Pool programado de 2 hilos daemon (relojes de sala y barrido)."
  ^ScheduledExecutorService []
  (Executors/newScheduledThreadPool
   2
   (reify ThreadFactory
     (newThread [_ r]
       (doto (Thread. r "razti-tick") (.setDaemon true))))))

(defn broadcast-snapshots!
  "R20: cada jugador conectado recibe solo su vista (vision/player-snapshot).
  `room` es un único valor leído del átomo (QA-CONCURRENCY-RACE)."
  [system room last-gv]
  (let [send-fn (get-in system [:sente :send-fn])]
    (doseq [uid (rooms/member-uids room)]
      (send-fn uid [:razti/snapshot (vision/player-snapshot room uid last-gv)]))))

(defn- tick!
  "Un tick de la sala. Si la sala ya no existe o no está en :playing, la tarea
  se retira a sí misma (QA-01, QA-02). Si la partida termina en este tick, el
  reloj sigue un tick más: así un reinicio inmediato lo reutiliza."
  [system code last-gv self]
  (let [st (:rooms system)
        ra (rooms/room-atom st code)]
    (if (or (nil? ra) (not= :playing (:room/status @ra)))
      (rooms/clear-clock-if! st code @self)
      (let [room (swap! ra engine/tick-game)
            gv @last-gv]
        (vreset! last-gv (:room/grid-version room))
        (broadcast-snapshots! system room gv)
        (when (= :finished (:room/status room))
          (rooms/send-room! system room [:razti/room (rooms/view room)]))))))

(defn start-clock!
  "Tarea de tasa fija (config/tick-ms) para la sala; idempotente. Sin
  :executor en el sistema (pruebas del router) no hace nada."
  [system code]
  (when-let [^ScheduledExecutorService ex (:executor system)]
    ;; Un reloj ya cancelado o terminado cuenta como ausente.
    (when-let [^java.util.concurrent.Future old (rooms/clock (:rooms system) code)]
      (when (.isDone old) (rooms/clear-clock-if! (:rooms system) code old)))
    (when-not (rooms/clock (:rooms system) code)
      (let [last-gv (volatile! -1)
            self (promise)
            task (fn []
                   (try
                     (tick! system code last-gv self)
                     (catch Throwable t
                       (log :error "fallo en el tick de" code ":" (.getMessage t)))))
            f (.scheduleAtFixedRate ex ^Runnable task
                                    (long config/tick-ms) (long config/tick-ms) TimeUnit/MILLISECONDS)]
        (deliver self f)
        (rooms/set-clock! (:rooms system) code f)))))
