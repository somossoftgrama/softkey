# SoftKey Roadmap

Estado del proyecto y próximas mejoras planeadas.

## Completado (v1.0 a v1.2.5)
- [x] Estética Pixel Material You con teclas planas, curvas superiores (`20dp`), Google Sans oficial (OFL 1.1) y proporciones calibradas (`config.xml`).
- [x] Ajustes minimalistas en una sola pantalla y rebrand completo en 54 idiomas.
- [x] Integración bilingüe simultánea Español + Inglés y autocorrección calibrada (`0.42`).
- [x] Fix definitivo del borrado continuo + deshacer autocorrección con un toque en Borrar.
- [x] Menú de pulsación larga en la coma limpio (sin modo a una mano, portapapeles duplicado ni modo flotante).
- [x] Botón opcional de emojis arriba a la derecha + fix de solapamiento con barra de navegación inferior.
- [x] Firma permanente de Release (`CN = SoftKey, O = Softgrama`) vía GitHub Actions Secrets.
- [x] Dictado por voz 100% offline con **Telegram TinyASR** (`en-es-it-pt`, Apache 2.0), carga perezosa, indicador en vivo con vista previa parcial y cambio rápido `ES ↔ EN` al tocar la barra.
- [x] Icono oficial personalizado en degradado naranja cálido 3D (adaptativo + todas las densidades).

## Próxima versión: v1.2.6 / v1.3
- [ ] **Barra espaciadora limpia:** Quitar la etiqueta de idioma (`Español` / `Inglés`) de la barra espaciadora para un acabado minimalista total.
- [ ] **Detección automática de idioma al dictar (`tinylid`):** Evaluar integrar `tinylid` de TinyASR para detectar español o inglés automáticamente al empezar a hablar sin tocar el selector manual.
- [ ] **Poda interna de código muerto:** Remover pantallas de ajustes viejas no usadas para aligerar aún más el núcleo y acelerar las compilaciones.
- [ ] **Escritura por deslizamiento (swipe) opcional:** Mantenerla apagada por defecto, sin telemetría ni bloat.
