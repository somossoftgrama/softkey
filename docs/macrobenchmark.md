# Macrobenchmark y perfil baseline en el teléfono

CI no usa dispositivo. Este módulo se ejecuta en el teléfono del propietario o, más adelante, en un emulador o runner propio.

## Requisitos

- Teléfono con depuración USB, Android 9 o superior.
- SoftKey instalado y seleccionado si se va a medir la apertura del teclado a mano.
- El módulo compila contra el build type `benchmark` de `:app`.

## Arranque de la pantalla de ajustes

```bash
./gradlew :macrobenchmark:connectedBenchmarkAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=com.softgrama.softkey.macrobenchmark.StartupBenchmark
```

El informe queda en `macrobenchmark/build/outputs`.

## Generar un perfil baseline

```bash
./gradlew :macrobenchmark:connectedBenchmarkAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=com.softgrama.softkey.macrobenchmark.BaselineProfileGenerator
```

El perfil generado cubre el arranque de la actividad de ajustes. La apertura del teclado y la escritura siguen midiéndose con las secciones `SK.*` de `docs/perf-measurement.md`, `docs/stage2-typing-measure.md` y `docs/stage3-startup-measure.md`.

Si el perfil generado es mejor que el manual, copiarlo a `app/src/main/baselineProfiles/baseline-prof.txt` y volver a compilar release.

## Medir la apertura del teclado

El benchmark de actividad no abre un campo de texto. Para el teclado:

```bash
adb shell am force-stop com.softgrama.softkey
adb logcat -c
adb logcat -s SoftKeyPerf:I
# abrir un campo de texto y escribir
```
