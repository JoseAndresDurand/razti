(ns razti.client.touch
  "Controles táctiles para dos pulgares (C43; TDD M3/S03 §4, T29): cruceta a la
  izquierda y bomba a la derecha, con Pointer Events. El dedo puede deslizarse
  entre flechas sin levantarse."
  (:require [razti.client.input :as input]))

(defn- el [id] (.getElementById js/document id))

(defn- dir-under [x y]
  (some-> (.elementFromPoint js/document x y)
          (.closest "[data-dir]")
          (.getAttribute "data-dir")
          keyword))

(def ^:private coarse-query "(pointer: coarse)")

(defn- fullscreen? [] (some? (.-fullscreenElement js/document)))

(defn fullscreen-supported?
  "La API de pantalla completa existe para la página (Android, escritorio).
  En iPhone no existe para páginas: el botón se oculta."
  []
  (boolean (.-fullscreenEnabled js/document)))

(defn enter-fullscreen!
  "Pide pantalla completa y, si el navegador lo permite, fija la orientación
  horizontal. Debe llamarse desde un gesto del usuario."
  []
  (when (and (fullscreen-supported?) (not (fullscreen?)))
    (-> (.requestFullscreen (.-documentElement js/document) #js {:navigationUI "hide"})
        (.then (fn [_]
                 (when-let [o (some-> js/screen .-orientation)]
                   (when (.-lock o)
                     (-> (.lock o "landscape") (.catch (fn [_] nil)))))))
        (.catch (fn [_] nil)))))

(defn toggle-fullscreen! []
  (if (fullscreen?)
    (-> (.exitFullscreen js/document) (.catch (fn [_] nil)))
    (enter-fullscreen!)))

(defn- sync-mode!
  "Muestra u oculta los controles según el puntero actual (body.touch)."
  [mql]
  (.toggle (.-classList js/document.body) "touch" (.-matches mql)))

(defn- install-dpad! [pad]
  (let [current (atom nil)
        switch! (fn [dir]
                  (when (not= dir @current)
                    (when @current (input/clear-held! @current))
                    (reset! current dir)
                    (when dir (input/set-held! dir))))
        release! (fn [_] (switch! nil))]
    (.addEventListener pad "pointerdown"
                       (fn [e]
                         (.preventDefault e)
                         (enter-fullscreen!)
                         (.setPointerCapture pad (.-pointerId e))
                         (switch! (dir-under (.-clientX e) (.-clientY e)))))
    (.addEventListener pad "pointermove"
                       (fn [e]
                         (when @current
                           (switch! (or (dir-under (.-clientX e) (.-clientY e)) @current)))))
    (doseq [ev ["pointerup" "pointercancel" "lostpointercapture"]]
      (.addEventListener pad ev release!))))

(defn install!
  "Los manejadores se instalan siempre; la visibilidad sigue al puntero y se
  actualiza si cambia sin recargar (rotar, emulación de DevTools, tablet con
  teclado)."
  []
  (let [mql (js/matchMedia coarse-query)]
    (sync-mode! mql)
    (.addEventListener mql "change" #(sync-mode! mql))
    (install-dpad! (el "dpad"))
    (.addEventListener (el "bomb-button") "pointerdown"
                       (fn [e] (.preventDefault e) (enter-fullscreen!) (input/bomb!)))
    (set! (.-hidden (el "fullscreen")) (not (fullscreen-supported?)))
    (.addEventListener (el "fullscreen") "click" toggle-fullscreen!)
    (.addEventListener js/document "fullscreenchange"
                       #(.setAttribute (el "fullscreen") "aria-pressed" (str (fullscreen?))))
    (.addEventListener (el "game") "contextmenu"
                       #(when (.-matches mql) (.preventDefault %)))))
