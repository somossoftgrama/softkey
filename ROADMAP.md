# SoftKey Roadmap

Estado del proyecto y próximas mejoras planeadas.

## Completado (v1.0 a v1.3.1)
- [x] Estética Pixel Material You con teclas planas (`6dp`), curvas superiores (`20dp`), barra espaciadora limpia, Google Sans oficial (OFL 1.1) y proporciones finales calibradas (`1.35%p` H / `3.85%p` V / `44%` tipografía).
- [x] Ajustes minimalistas en una sola pantalla y rebrand completo en 54 idiomas.
- [x] Integración bilingüe simultánea Español + Inglés. En v1.3.1 la autocorrección queda en `more_auto_correction=true` y umbral `0.58`.
- [x] Diccionarios modernos ES (698k + next-word) y EN-US (280k + next-word), más emoji ES-419/EN.
- [x] Fix definitivo del borrado continuo + deshacer autocorrección con un toque en Borrar.
- [x] Menú de pulsación larga en la coma limpio.
- [x] Botón opcional de emojis arriba a la derecha.
- [x] Firma permanente de Release (`CN = SoftKey, O = Softgrama`) vía GitHub Actions Secrets.
- [x] Dictado por voz 100% offline con **Telegram TinyASR**, carga perezosa, vista previa parcial y cambio `ES ↔ EN`.
- [x] Icono oficial personalizado.

## Rendimiento en curso
- [x] Etapa 1: secciones `SK.*` y dictado seguro (PR #1).
- [x] Etapa 2: camino de escritura, perfil baseline manual y R8 completo (PR #2).
- [x] Etapa 3: apertura del teclado y carga de diccionarios (PR de la etapa 3).
- [x] Etapa 4: CI sin dispositivo, descargas fijadas y módulo de macrobenchmark (PR de la etapa 4).
- [ ] Medir en el teléfono del propietario los números antes/después de cada etapa.
- [ ] Regenerar el perfil baseline en el teléfono con `:macrobenchmark`.

## Siguiente
- [ ] **Detección automática de idioma al dictar (`tinylid`).**
- [ ] **Poda interna de código muerto.**
- [ ] **Escritura por deslizamiento (swipe) opcional**, apagada por defecto.
