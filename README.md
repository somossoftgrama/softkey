# SoftKey

[![Latest Release](https://img.shields.io/github/v/release/somossoftgrama/softkey?style=flat-square&color=2563EB)](https://github.com/somossoftgrama/softkey/releases/latest)
[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg?style=flat-square)](LICENSE)
[![Offline](https://img.shields.io/badge/Network-100%25%20Offline-10B981?style=flat-square)](#privacidad)
[![Android](https://img.shields.io/badge/Android-5.0%2B-3DDC84?style=flat-square)](#instalacion)

Teclado minimalista, rápido y 100% offline para Android, diseñado por [Softgrama](https://softgrama.com). Inspirado en la limpieza visual del teclado de Google Pixel y la sencillez de iOS, sin bloatware, sin telemetría y sin menús interminables.

**[Descargar último APK (Releases)](https://github.com/somossoftgrama/softkey/releases/latest)** | **[Ver Roadmap (v1.1)](ROADMAP.md)**

---

## Capturas

| Modo Claro (Material You) | Modo Oscuro (Material You) |
| :---: | :---: |
| <img src="docs/screenshots/softkey-light.jpg" alt="SoftKey en modo claro" width="320" /> | <img src="docs/screenshots/softkey-dark.jpg" alt="SoftKey en modo oscuro" width="320" /> |

---

## Características principales

- **Estética Pixel Material You automática:** Teclas planas redondeadas (`6dp`) sin sombras artificiales, borde superior curvo suave (`20dp`), barra espaciadora limpia sin etiqueta de idioma y proporciones calibradas (`1.35%p` horizontal, `3.85%p` vertical, `44%` tipografía). Sigue automáticamente el modo claro/oscuro y los colores dinámicos del sistema en Android 12+.
- **Tipografía Google Sans oficial:** Empaquetada bajo licencia **SIL Open Font License 1.1** para una lectura limpia y nítida en cada tecla y sugerencia.
- **Velocidad pura y cero bloat (~44 MB con dictado offline incluido):** Sin stickers, sin GIFs, sin barras de herramientas recargadas ni historial de portapapeles en base de datos.
- **Barra de 3 sugerencias + pegado rápido + dictado por voz offline:** Corrección ortográfica bilingüe local (**Español + Inglés**) con pastilla de portapapeles al instante y dictado por voz 100% offline impulsado por **Telegram TinyASR** con carga perezosa (cero RAM extra cuando no dictas), vista previa en vivo y cambio rápido `ES ↔ EN` al tocar la barra.
- **Ajustes en una sola pantalla:**
  - Idiomas
  - Mostrar tecla de coma y tecla de punto (siempre visibles en la vista de símbolos aunque las ocultes en letras)
  - Fila de números opcional
  - Autocorrección, barra de sugerencias y sugerencia de portapapeles
  - Vibración (con intensidad) y sonido (con volumen)

---

## Privacidad

SoftKey **no declara permiso de internet** (`android.permission.INTERNET` no existe en el manifiesto). Todo el diccionario, la corrección ortográfica y el portapapeles corren 100% en tu dispositivo.

---

## Instalación

1. Descarga el archivo `SoftKey_*-release.apk` desde la sección [Releases](https://github.com/somossoftgrama/softkey/releases/latest).
2. Instálalo en tu teléfono Android (habilita la instalación desde fuentes desconocidas si el sistema lo solicita).
3. Abre **SoftKey**, actívalo en *Ajustes del sistema > Idioma y entrada* y selecciónalo como teclado predeterminado.

---

## Compilación

El proyecto compila automáticamente el APK Release optimizado con R8 mediante GitHub Actions (`ubuntu-latest`, JDK 17, Android NDK 28):

```bash
./gradlew assembleRelease
```

Los tags con formato `v*` publican automáticamente el APK compilado en **GitHub Releases**.

---

## Licencia y créditos

- **Código fuente:** Distribuido bajo **GNU General Public License v3.0** (ver [LICENSE](LICENSE)), como obra derivada de [HeliBoard](https://github.com/Helium314/HeliBoard), [OpenBoard](https://github.com/openboard-team/openboard) y [AOSP Keyboard](https://android.googlesource.com/platform/packages/inputmethods/LatinIME/) (Apache 2.0, ver [LICENSE-Apache-2.0](LICENSE-Apache-2.0)).
- **Tipografía:** Google Sans distribuida bajo **SIL Open Font License 1.1** (ver [LICENSE-OFL-GoogleSans.txt](LICENSE-OFL-GoogleSans.txt)).
- **Dictado por voz offline:** [Telegram TinyASR](https://github.com/dkaraush/tinyasr) (`TelegramMessenger/TinyASR`), distribuido bajo **Apache License 2.0**.
