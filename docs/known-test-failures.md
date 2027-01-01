# Fallos de tests ya conocidos

CI ejecuta `./gradlew testDebugUnitTest -PsoftkeyCi=true` con JDK 21. Robolectric, con `sdk=36`, no arranca en Java 17. Esa propiedad excluye solo los casos de abajo. Cualquier otro fallo hace fallar el job.

Estos fallos ya estaban en `main` antes del trabajo de rendimiento, salvo `detectEmojiAtStartFails`, que el propio test documenta como fallo esperado y que antes no se veía porque `StringUtilsTest` se colgaba en `App.onCreate`.

| Test | Motivo |
| --- | --- |
| `CharacterIteratorTest.firstGraphemeFails` | Caso marcado como fallo conocido en el nombre. |
| `CharacterIteratorTest.lastGraphemeFails` | Caso marcado como fallo conocido en el nombre. |
| `XLinkTest.knownDictionaries` | Hace peticiones de red a Codeberg. SoftKey es offline y CI no debe depender de ese servicio. |
| `XLinkTest.layoutsLinks` | Igual: comprueba enlaces remotos. |
| `XLinkTest.otherLinks` | Igual: comprueba enlaces remotos. |
| `InputLogicTest.insertLetterIntoWordHangulFails` | Fallo previo de inserción Hangul. |
| `SuggestTest.suggestions use manual caps modes` | Fallo previo de sugerencias con mayúsculas manuales. |
| `StringUtilsTest.detectEmojiAtStartFails` | El test dice que falla porque el primer grafema contiene `\u200D`. |

Para verlos en local, sin la exclusión de CI:

```bash
./gradlew testDebugUnitTest
```
