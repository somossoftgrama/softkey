# SoftKey etapa 3 — medir apertura y arranque

No hay emulador en el entorno de desarrollo. Medir en el teléfono con las secciones `SK.*`.

## Qué mirar

```bash
adb logcat -c
adb logcat -s SoftKeyPerf:I startup:I
```

Cerrar el proceso del teclado, abrir un campo de texto y anotar:

- `SK.App.onCreate`
- `SK.IME.onCreate`
- `SK.IME.onCreateInputView`
- `SK.IME.onStartInputView`
- `SK.IME.openToFirstFrame`
- `SK.Dict.loadPrimary` / `SK.Dict.loadSecondary` (pueden aparecer en log de Trace/Perfetto; el cálculo de diccionario no bloquea el primer frame)

Repetir con el APK de la etapa 2 y con el de la etapa 3.

## Perfetto

```bash
adb shell am force-stop com.softgrama.softkey
adb shell perfetto -o /data/misc/perfetto-traces/softkey-stage3.pftrace -t 12s \
  sched freq idle am wm gfx view dalvik input
# abrir un campo de texto durante la captura
adb pull /data/misc/perfetto-traces/softkey-stage3.pftrace .
```

Filtrar por `SK.` en https://ui.perfetto.dev.

Comprobar que se puede escribir antes de que carguen el segundo idioma y los emojis, y que las sugerencias bilingües aparecen poco después.
