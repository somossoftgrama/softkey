## SoftKey v1.1.2

Teclado minimalista, rápido y 100% offline para Android.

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
