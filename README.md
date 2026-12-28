# SoftKey

Teclado minimalista, rápido y 100% offline para Android, desarrollado por [Softgrama](https://softgrama.com).

## Filosofía
- **Velocidad pura y cero bloat:** Sin telemetría, sin permisos de internet, sin historial de portapapeles innecesario ni barras de herramientas recargadas.
- **Estética Pixel Material You:** Teclas planas redondeadas que siguen automáticamente el modo claro/oscuro y los colores dinámicos del sistema (Android 12+).
- **Ajustes en una sola pantalla:** Idiomas, tecla de coma, tecla de punto, fila de números, autocorrección, barra de 3 sugerencias, vibración y sonido.
- **Ligero:** Incluye únicamente diccionarios de español (`main_es.dict`) e inglés (`main_en-US.dict`).

## Compilación
El APK se compila automáticamente mediante GitHub Actions (`Build SoftKey APK`) en `ubuntu-latest` con JDK 17 y `./gradlew assembleDebug`.

## Licencia y créditos
SoftKey se distribuye bajo la licencia **GNU General Public License v3.0** (ver `LICENSE`), como obra derivada de [HeliBoard](https://github.com/Helium314/HeliBoard), [OpenBoard](https://github.com/openboard-team/openboard) y [AOSP Keyboard](https://android.googlesource.com/platform/packages/inputmethods/LatinIME/) (Apache 2.0, ver `LICENSE-Apache-2.0`).
