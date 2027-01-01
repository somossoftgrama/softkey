## SoftKey v1.4.0

Teclado minimalista, rápido y 100% offline para Android.

### Novedades en v1.4.0
- **Medición y dictado seguro:** secciones `SK.*` para apertura, escritura y dictado. El dictado no arranca en campos de contraseña ni en campos sin aprendizaje, se detiene al cerrar el teclado y no escribe en un campo distinto al de origen.
- **Escritura más inmediata:** las sugerencias, el sonido y la vibración dejan de bloquear el hilo de la tecla. El redibujado se limita a las teclas que cambian. Perfil baseline manual y R8 completo.
- **Apertura más inmediata:** el arranque ya no espera con `runBlocking`. Carga primero el diccionario del idioma activo; el segundo idioma y los emojis siguen en segundo plano. La fuente y el layout de símbolos quedan en caché.
- **CI y medición:** los tests que pasan corren en cada pull request, TinyASR y los diccionarios quedan fijados con SHA-256, y el release falla si queda firmado con la clave debug. Hay un módulo de macrobenchmark para el teléfono.
- **Tests:** las sugerencias con shift y bloqueo de mayúsculas siguen el modo manual. Se quitaron los tests de red de `XLinkTest`. Coreano sigue disponible, así que el caso hangul conocido se conserva.

### Novedades en v1.3.1
- **Tamaño de teclas y fuente exacto de v1.0.4:** Restaurados los huecos (`3.527%p` vertical, `1.089%p` horizontal), proporción de letra (`55%` con `PREF_FONT_SCALE = 0.92f`) y esquinas de `8dp`, conservando todas las mejoras de v1.1–v1.3.
- **Mayor tasa de aciertos en autocorrección:** Activado `PREF_MORE_AUTO_CORRECTION = true` (para corregir también en apps de chat y campos web que omiten el flag de Android) y calibrado `PREF_AUTO_CORRECT_CONFIDENCE = 0.58f`.

### Novedades en v1.3.0
- **Diccionario de Español moderno con predicción de siguiente palabra:** Reemplazado el diccionario clásico de 2014 (236k palabras, sin *Next-Word Data*) por el corpus moderno de Uni Leipzig (**698,767 palabras** + predicción real de siguiente palabra, CC BY 4.0).
- **Diccionario de Inglés US moderno:** Actualizado a **279,960 palabras** (+74% vocabulario) con *Next-Word Data* activo.
- **Sugerencias de emojis en español latinoamericano e inglés:** Integrados `emoji_es.dict` (`es_419`, 10,698 entradas) y `emoji_en.dict` para sugerir emojis al escribir.

### Novedades en v1.2.9
- **Fix definitivo de vibración en todo Android:** Uso de `VibratorManager.getDefaultVibrator()` en Android 12+ y pulso táctil real `createOneShot(18ms)` con `USAGE_HARDWARE_FEEDBACK` para responder en motores ERM y LRA (se mantiene desactivada por defecto).
- **Pantalla de bienvenida actualizada:** Reemplazada la imagen heredada de HeliBoard por la captura real de **SoftKey**.

### Novedades en v1.2.8
- **Vibración háptica moderna en Android 13+:** Actualizado `AudioAndHapticFeedbackManager` a `VibrationEffect` (`EFFECT_TICK` y `createOneShot`) con `VibrationAttributes.USAGE_TOUCH`. Se mantiene desactivada por defecto y responde con precisión al activarla en Ajustes.

### Novedades en v1.2.7
- **Calibración visual final (Opción B, consenso Opus 5.6 + GPT-6.3 Astra):** Hueco horizontal `1.35%p`, vertical `3.85%p`, tipografía `44%` y esquinas `6dp` para lograr la proporción rectangular limpia y aireada de la referencia.

### Novedades en v1.2.6
- **Proporciones de teclas y tipografía recalibradas (consenso visual):** Espaciado horizontal `1.35%p`, vertical `3.15%p`, esquinas de `9dp` y proporción de letra bajada a `39%` para un acabado aireado, limpio y equilibrado.
- **Barra espaciadora 100% limpia:** Eliminada la etiqueta de idioma (`Español` / `Inglés`) de la barra espaciadora.

### Novedades en v1.2.5
- **Calibración fina de tipografía:** Ajustada la proporción de letra dentro de cada tecla (`62%` -> `54%`) manteniendo el llenado exacto de las teclas.

### Novedades en v1.2.4
- **Teclas realmente más llenas (estilo referencia):** Ajustados directamente los huecos base en `values/config.xml` (`2.0%p` vertical y `0.72%p` horizontal) y la proporción de letra (`62%`) para llenar mejor el espacio dentro del mismo alto de teclado, con efecto inmediato al actualizar.
- **Cambio rápido de idioma de dictado (`ES ↔ EN`):** Tocar el texto `● Escuchando (ES)` en la barra superior cambia la sesión de TinyASR en vivo entre Español e Inglés al instante.
- **Rebrand completo en todos los locales:** Eliminado "Ajustes de HeliBoard" en `values-es-rUS` y variantes regionales de inglés para mostrar siempre **SoftKey**.

### Novedades en v1.2.3
- **Teclas más llenas y tipografía proporcionada:** Reducido el espacio entre teclas (`PREF_KEY_GAP_SCALE = 0.72f`), tipografía subida a `0.98f` y esquinas suavizadas a `10dp` manteniendo el mismo tamaño total del teclado.
- **Deshacer autocorrección con un toque en Borrar:** Reactivado `PREF_BACKSPACE_REVERTS_AUTOCORRECT = true` junto con el arreglo de `isKeyRepeat()`, permitiendo deshacer una autocorrección con un toque sin afectar el borrado continuo.

### Novedades en v1.2.2
- **Indicador y vista previa en vivo al dictar:** Al activar el micrófono, la barra superior muestra `● Escuchando (ES/EN)...` y actualiza palabra por palabra las transcripciones parciales de TinyASR en tiempo real mientras hablas.

### Novedades en v1.2.1
- **Fix de carga del modelo TinyASR:** Corregida la ruta de assets (`en-es-it-pt.tzf` y `silero_vad.onnx`, ya descomprimidos por `aapt2` al empaquetar) para que el dictado por voz offline arranque al instante al tocar el micrófono.
- **Fix del solapamiento de emojis con la barra del sistema:** Aplicado el inset inferior de `navigationBars` en `EmojiPalettesView` para que `ABC`, espacio y borrar queden limpios por encima de la barra de gestos y el icono de globo del sistema.

### Novedades en v1.2.0
- **Dictado por voz 100% offline con Telegram TinyASR:** Modelo `en-es-it-pt` embebido (Español + Inglés, Apache 2.0) con carga perezosa (*lazy load*) para no sumar RAM ni ralentizar el arranque del teclado. Se descarga de memoria automáticamente tras 30 segundos de inactividad. Sigue sin pedir permiso de internet.
- **Nuevo icono oficial de SoftKey:** Diseño personalizado en degradado naranja cálido con teclas 3D suaves en todas las densidades e icono adaptativo de Android.
- **Fix de la vista de emojis:** Corregida la medición exacta de altura (`EmojiPalettesView.onMeasure`) y relayout inmediato al abrir emojis desde la barra superior para evitar que los iconos queden aplastados abajo.

### Novedades en v1.1.2
- **Firma permanente de Release (keystore propio de SoftKey):** A partir de esta versión, todos los APKs futuros salen firmados con la misma llave criptográfica para actualizar directo encima sin desinstalar ni perder ajustes.

### Novedades en v1.1.1
- **Fix definitivo del borrado continuo:** Desactivada la reversión automática al borrar (`PREF_BACKSPACE_REVERTS_AUTOCORRECT = false`), cierre limpio de composición al mantener oprimida la tecla Borrar y suspensión de recomposición de sugerencias durante `isKeyRepeat()`, eliminando por completo la reinserción de palabras y haciendo el borrado continuo más fluido.

### Novedades en v1.1.0
- **Fix de borrado continuo:** Corregido el bug donde mantener presionada la tecla de borrar reinsertaba la última palabra corregida.
- **Integración bilingüe Español + Inglés:** Predicción y autocorrección simultánea ES/EN sin cambiar de teclado (con interruptor en Ajustes).
- **Menú de la coma limpio:** Eliminados el modo a una mano, el portapapeles duplicado y el modo flotante (6 puntos) al mantener presionada la coma.
- **Botón de emojis opcional arriba a la derecha:** Interruptor en Ajustes para mostrar un icono discreto de emojis en la barra de sugerencias sin activar barras extra.
- **Autocorrección y velocidad afinadas:** Umbral de autocorrección calibrado (`0.42`) y eliminación de animaciones de layout en la barra de sugerencias para respuesta más inmediata.
- **Nuevo icono original de SoftKey:** Monograma geométrico minimalista de SoftKey en todos los formatos adaptativos y densidades.

### Base completa
- **Estética Pixel Material You:** Teclas planas redondeadas sin sombra inferior, siguiendo automáticamente el modo claro/oscuro y los colores dinámicos del sistema (Android 12+).
- **Tipografía Google Sans oficial:** Empaquetada bajo licencia SIL Open Font License 1.1.
- **Portapapeles rápido:** Pastilla automática en la barra de sugerencias al copiar texto, sin botones extra ni historial pesado.
- **Ajustes en una sola pantalla:** Idiomas, tecla de coma, tecla de punto, fila de números, autocorrección, barra de 3 sugerencias, portapapeles, vibración y sonido.
- **Ligero (9.67 MB):** Solo diccionarios de español e inglés, sin telemetría ni permisos de internet.
