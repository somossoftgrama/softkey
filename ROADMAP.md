# SoftKey Roadmap

Notas post-lanzamiento a partir de pruebas reales con **v1.0.4**.

## Próxima versión: v1.1

### 1. Limpieza del menú contextual de la coma
- Quitar del popup de pulsación larga en la coma:
  - Modo a una mano (icono de mano).
  - Acceso duplicado al portapapeles (ya funciona con la pastilla automática en la barra superior; reevaluar solo si más adelante se activa historial completo).
  - Modo flotante / comprimido (icono de los 6 puntos).

### 2. Botón de emoji opcional en la barra superior
- Agregar un interruptor en Ajustes ("Botón de emojis").
- Cuando esté activo, mostrar un único icono discreto de emoji en el extremo derecho de la barra de sugerencias (`pinned_keys`), sin activar el resto de la toolbar.

### 3. Mejora de autocorrección
- Calibrar el umbral de confianza (`PREF_AUTO_CORRECT_CONFIDENCE`) tras varios días de uso real.
- Revisar errores frecuentes en español latinoamericano y tildes, evaluando un diccionario `main_es.dict` mejor curado si hace falta.

### 4. Bug de borrado continuo (mantener presionada la tecla Borrar)
- Investigar y corregir el comportamiento donde, al mantener oprimida la tecla de borrar, se reinserta la última palabra corregida (probable interacción con la reversión de autocorrección en `InputLogic` / `backspace`).

### 5. Integración bilingüe Español + Inglés
- Activar y pulir el soporte multilingüe simultáneo (diccionario secundario ES/EN) para poder mezclar palabras en español e inglés sin cambiar de teclado.

### 6. Auditoría total de iconos remanentes
- Revisar todos los drawables, mipmaps, iconos monocromáticos e iconos internos de ajustes/servicios para garantizar que no quede ningún rastro visual de HeliBoard.

### 7. Optimización adicional de velocidad
- Evaluar desactivar `android:animateLayoutChanges="true"` en `suggestions_strip.xml` para eliminar micro-pausas al actualizar sugerencias.
- Recortar listeners y código activo de módulos deshabilitados.

## Futuro (v1.2+)
- Escritura por deslizamiento (swipe) opcional, sin telemetría ni bloat.
- Keystore de firma fijo en GitHub Secrets para actualizaciones limpias sobre instalaciones previas.
- Dictado por voz 100% offline con TinyASR (Apache 2.0, `github.com/dkaraush/tinyasr`): paquetes de idioma bajo demanda (ES ~30.7 MiB, EN ~31.9 MiB), compilación nativa ARM por JNI y carga perezosa en RAM solo al pulsar el micrófono para no afectar la velocidad de escritura.
