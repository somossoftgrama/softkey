# SoftKey

[![Latest Release](https://img.shields.io/github/v/release/somossoftgrama/softkey?style=flat-square&color=2563EB)](https://github.com/somossoftgrama/softkey/releases/latest)
[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg?style=flat-square)](LICENSE)
[![Offline](https://img.shields.io/badge/Network-100%25%20Offline-10B981?style=flat-square)](#privacidad)
[![Android](https://img.shields.io/badge/Android-5.0%2B-3DDC84?style=flat-square)](#instalacion)

Teclado minimalista, rápido y 100% offline para Android, diseñado por [Softgrama](https://softgrama.com). Inspirado en la limpieza visual del teclado de Google Pixel y la sencillez de iOS, sin bloatware, sin telemetría y sin menús interminables.

**[Descargar último APK (Releases)](https://github.com/somossoftgrama/softkey/releases/latest)** | **[Ver Roadmap](ROADMAP.md)**

---

## Capturas

| Modo Claro (Material You) | Modo Oscuro (Material You) |
| :---: | :---: |
| <img src="docs/screenshots/softkey-light.jpg" alt="SoftKey en modo claro" width="320" /> | <img src="docs/screenshots/softkey-dark.jpg" alt="SoftKey en modo oscuro" width="320" /> |

---

## Características principales

Versión actual: **v1.3.1**.

- **Estética Pixel Material You automática:** Teclas planas redondeadas (`6dp`) sin sombras artificiales, borde superior curvo suave (`20dp`), barra espaciadora limpia sin etiqueta de idioma y proporciones calibradas (`1.35%p` horizontal, `3.85%p` vertical, `44%` tipografía). Sigue automáticamente el modo claro/oscuro y los colores dinámicos del sistema en Android 12+.
- **Tipografía Google Sans oficial:** Empaquetada bajo licencia **SIL Open Font License 1.1**.
- **Predicción bilingüe ES/EN:** Diccionarios modernos de español e inglés, con autocorrección reforzada (`more_auto_correction`, umbral `0.58`).
- **Dictado por voz offline:** Telegram TinyASR + Silero VAD, carga perezosa, vista previa en vivo y cambio `ES ↔ EN`. No se dicta en campos de contraseña ni en campos que piden no aprender.
- **Barra de 3 sugerencias + pegado rápido.**
- **Ajustes en una sola pantalla:** idiomas, coma, punto, fila de números, autocorrección, sugerencias, vibración y sonido.

## Rendimiento

El trabajo de latencia va en cuatro etapas, cada una en su propia pull request:

1. Medición `SK.*` y dictado seguro.
2. Camino de escritura: sugerencias, sonido y vibración fuera de esperas del hilo de UI; redibujado parcial; perfil baseline manual; R8 completo.
3. Apertura: arranque sin `runBlocking`, diccionario del idioma activo primero, caché de fuente y layout de símbolos.
4. CI sin dispositivo: tests que pasan, descargas fijadas con SHA-256, rechazo de release firmado con la clave debug, tamaño del APK, y módulo de macrobenchmark para el teléfono.

La app sigue sin permiso de internet.

---

## Privacidad

SoftKey **no declara permiso de internet** (`android.permission.INTERNET` no existe en el manifiesto). Diccionario, corrección, portapapeles y dictado corren en el dispositivo.

---

## Instalación

1. Descarga el archivo `SoftKey_*-release.apk` desde [Releases](https://github.com/somossoftgrama/softkey/releases/latest).
2. Instálalo en tu teléfono Android.
3. Abre **SoftKey**, actívalo en *Ajustes del sistema > Idioma y entrada* y selecciónalo como teclado predeterminado.

---

## Compilación

Hace falta JDK 21, Android SDK 37 y NDK 28.0.13004108. Los tests Robolectric usan SDK 36, que exige Java 21.

1. Compilar TinyASR en el commit fijado `388ffb2eb7d3ba39d9c6b39272f2d6a47b1dc454` y dejar `libsoftkey_tinyasr.so` en `app/src/main/jniLibs/` y los modelos en `app/src/main/assets/tinyasr/`. El workflow de GitHub Actions muestra los comandos y comprueba SHA-256.
2. Los diccionarios principales `main_es.dict` y `main_en-US.dict` ya están en el repositorio. Los de emoji se descargan del commit `ff0cd52be8d9530200fefe8b296c53d4f662091e` y también se verifican con SHA-256.
3. Compilar:

```bash
./gradlew assembleDebug
./gradlew assembleRelease
```

Release usa el keystore de `SOFTKEY_KEYSTORE_PATH`. CI falla si el APK release queda firmado con la clave debug.

Tests que pasan en CI:

```bash
./gradlew testDebugUnitTest -PsoftkeyCi=true
```

Los fallos ya conocidos están en [docs/known-test-failures.md](docs/known-test-failures.md).

---

## Medir en el teléfono

```bash
adb logcat -s SoftKeyPerf:I
```

- Escritura: [docs/stage2-typing-measure.md](docs/stage2-typing-measure.md)
- Apertura: [docs/stage3-startup-measure.md](docs/stage3-startup-measure.md)
- Dictado y secciones base: [docs/perf-measurement.md](docs/perf-measurement.md)
- Macrobenchmark en dispositivo: [docs/macrobenchmark.md](docs/macrobenchmark.md)

---

## Licencia y créditos

- **Código fuente:** **GNU General Public License v3.0** ([LICENSE](LICENSE)), derivado de [HeliBoard](https://github.com/Helium314/HeliBoard), [OpenBoard](https://github.com/openboard-team/openboard) y [AOSP Keyboard](https://android.googlesource.com/platform/packages/inputmethods/LatinIME/) (Apache 2.0, [LICENSE-Apache-2.0](LICENSE-Apache-2.0)).
- **Tipografía:** Google Sans, **SIL Open Font License 1.1** ([LICENSE-OFL-GoogleSans.txt](LICENSE-OFL-GoogleSans.txt)).
- **Dictado por voz offline:** [Telegram TinyASR](https://github.com/dkaraush/tinyasr), **Apache License 2.0**.
