# SoftKey Stage 1 — cómo medir latencia

Este entorno de desarrollo no tiene emulador ni `/dev/kvm`, así que las cifras de referencia hay que capturarlas en el teléfono del propietario.

La instrumentación usa secciones `android.os.Trace` visibles en Perfetto. En builds debug también escribe líneas `SoftKeyPerf` en logcat.

## Preparación

```bash
adb install -r app/build/outputs/apk/debug/SoftKey_1.3.1-debug.apk
adb shell ime enable com.softgrama.softkey.debug/helium314.keyboard.latin.LatinIME
adb shell ime set com.softgrama.softkey.debug/helium314.keyboard.latin.LatinIME
```

En release el applicationId no lleva el sufijo `.debug`.

## Logcat (solo debug)

```bash
adb logcat -c
adb logcat -s SoftKeyPerf:I SoftKeyVoiceEngine:I SoftKeyTinyASR:I
```

Abre el teclado, escribe varias letras, inicia y detén el dictado. Busca:

- `SK.IME.onCreate`
- `SK.IME.onCreateInputView`
- `SK.IME.onStartInputView`
- `SK.IME.openToFirstFrame`
- `SK.Key.pressToCommit`
- `SK.Suggest.compute` (aparece como sección Perfetto; el cálculo de sugerencias no registra cada tecla en logcat para no añadir ruido)
- `SK.Dictation.tapToRecord`
- `SK.Dictation.tapToFirstText`
- `SK.Dictation.modelLoad`
- `memory dictation-start` / `memory dictation-end` / `memory preload-before` / `memory preload-after`

## Perfetto

```bash
adb shell perfetto -o /data/misc/perfetto-traces/softkey.pftrace -t 20s \
  sched freq idle am wm gfx view binder_driver hal dalvik input res memory
adb pull /data/misc/perfetto-traces/softkey.pftrace .
```

Abre la traza en https://ui.perfetto.dev y filtra por `SK.`.

Durante esos 20 segundos: abre un campo de texto, escribe, toca dictado, habla, cambia de campo y oculta el teclado.

## Macrobenchmark

No se añadió un módulo Macrobenchmark en esta etapa. Un IME no se lanza como Activity estándar, Macrobenchmark necesita un dispositivo o emulador con el teclado ya habilitado, y este entorno no puede ejecutar un emulador. Las secciones Trace cubren las mismas métricas y se pueden capturar con los comandos de arriba.

## Qué no se pudo verificar aquí

- Tiempos reales de apertura, tecla y dictado en hardware.
- Carga del modelo TinyASR en un APK ARM instalado (esta máquina es x86_64 y el APK solo incluye `armeabi-v7a` y `arm64-v8a`).
- Comportamiento del micrófono en un campo de contraseña real.
