# Fallos de tests ya conocidos

CI ejecuta `./gradlew testDebugUnitTest -PsoftkeyCi=true` con JDK 21. Robolectric, con `sdk=36`, no arranca en Java 17. Esa propiedad excluye solo los casos de abajo. Cualquier otro fallo hace fallar el job.

| Test | Motivo |
| --- | --- |
| `CharacterIteratorTest.firstGraphemeFails` | Sigue aplicando: el teclado borra y mueve el cursor por grafemas, incluidos emoji. El caso está marcado como fallo conocido porque el primer grafema de una secuencia con tono de piel no coincide con la expectativa. |
| `CharacterIteratorTest.lastGraphemeFails` | Igual, para el último grafema. |
| `InputLogicTest.insertLetterIntoWordHangulFails` | Coreano sigue en `method.xml` y se puede activar en Idiomas. El test documenta un fallo conocido al insertar una letra dentro de una palabra hangul. |
| `StringUtilsTest.detectEmojiAtStartFails` | El test dice que falla porque el primer grafema contiene `\u200D`. SoftKey sugiere y muestra emoji, así que el caso se conserva. |

`SuggestTest.suggestions use manual caps modes` ya no está excluido. Las sugerencias sí seguían el shift y el bloqueo de mayúsculas. El test fallaba porque esperaba `willAutoCorrect == false`, y SoftKey deja activos la autocorrección y `PREF_AUTOCORRECT_CAPITALIZED_SUGGESTION`. Con shift manual, la forma capitalizada se marca para corregir. El test ahora exige esa marca y la misma lista capitalizada.

Se eliminó `XLinkTest`: todos sus casos hacen peticiones de red. SoftKey es offline.

Para ver los fallos conocidos en local, sin la exclusión de CI:

```bash
./gradlew testDebugUnitTest
```
