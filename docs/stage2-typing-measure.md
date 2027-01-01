# SoftKey etapa 2 — medir el camino de tecleo

Esta etapa no pudo medirse en el entorno de desarrollo: no hay emulador ni `/dev/kvm`, y el APK es ARM.

Conserva las secciones `SoftKeyTrace` de la etapa 1 (`SK.Key.pressToCommit`, `SK.Suggest.compute`, etc.).

## Antes / después en el teléfono

1. Instala el APK de la etapa 1 y mide.
2. Instala el APK de la etapa 2 encima y repite la misma secuencia.

Usa el APK **release** de la etapa 2 para medir R8 y el Baseline Profile (`assets/dexopt/baseline.prof`). El APK debug de este proyecto no empaqueta el perfil compilado.

```bash
adb install -r SoftKey_1.3.1-release.apk
adb shell ime enable com.softgrama.softkey.debug/helium314.keyboard.latin.LatinIME
adb shell ime set com.softgrama.softkey.debug/helium314.keyboard.latin.LatinIME
adb logcat -c
adb logcat -s SoftKeyPerf:I
```

Escribe una frase en español y otra en inglés, con autocorrección activada. Compara:

- `SK.Key.pressToCommit` (debe bajar si el hilo de UI ya no espera a las sugerencias)
- `SK.Suggest.compute` (el cálculo sigue existiendo; ahora no bloquea cada tecla)
- sensación de preview/háptica y que espacio sigue autocorriendo igual

Perfetto:

```bash
adb shell perfetto -o /data/misc/perfetto-traces/softkey-stage2.pftrace -t 15s \
  sched freq idle am wm gfx view binder_driver dalvik input
adb pull /data/misc/perfetto-traces/softkey-stage2.pftrace .
```

Filtra por `SK.` en https://ui.perfetto.dev.

## Regenerar el Baseline Profile en el teléfono

El perfil de esta PR está escrito a mano porque no hay dispositivo aquí.

```bash
# En un dispositivo con root o userdebug, o con Macrobenchmark cuando exista el módulo:
adb shell cmd package compile -m speed-profile -f com.softgrama.softkey.debug
# Tras usar el teclado (abrir, escribir, dictar):
adb shell pm dump-profiles com.softgrama.softkey.debug
```

Para un perfil oficial, crear un módulo `baselineprofile` con Macrobenchmark, ejecutar `connectedBenchmarkAndroidTest` en el teléfono y copiar el `baseline-prof.txt` generado a `app/src/main/baselineProfiles/baseline-prof.txt`.
