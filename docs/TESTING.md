# Estrategia y Checklist de Pruebas — DELATA

## 1. Pruebas unitarias JVM (Kotlin/JUnit)
Ubicación: `app/src/test/java/com/delata/GameEngineUnitTest.kt`
Ejecución:
```bash
JAVA_HOME=/home/miguel/Downloads/android-studio/jbr ./gradlew :app:testDebugUnitTest
```
Cobertura: `RoomCodeGenerator`, `QuestionNormalizer`, `GameStateMachine`, `ResultCalculator` (unanimidad, empate, sin votos, doble delación, entropía de caos, privacidad de votos) y `AwardCalculator`.

## 2. Pruebas de reglas de seguridad (Firebase Emulator Suite)
Ubicación: `firebase/tests/rules.test.mjs`
Ejecución (requiere Node + `firebase-tools` instalado):
```bash
cd firebase
npm install
npm run test:rules
```
Cubre: usuario no autenticado, listado global bloqueado, voto válido/duplicado/autovoto, lectura prematura de votos por anfitrión, jugador expulsado, escritura fuera de fase y lectura segura tras cierre de votación.

## 3. Checklist manual en dispositivos reales (2+ celulares o emuladores)
- [ ] Instalar APK debug en 3 dispositivos en redes distintas (Wi-Fi y datos móviles).
- [ ] Verificar autenticación anónima sin correo ni contraseña.
- [ ] Crear sala y compartir código por Android Sharesheet.
- [ ] Unirse con código válido e intentar código inválido / sala llena / sala cerrada.
- [ ] Verificar presencia en vivo (poner un teléfono en modo avión y comprobar estado + transferencia de anfitrión).
- [ ] Jugar ciclo completo en modo **Clásico**, **Automático** y **Relámpago**.
- [ ] Comprobar que los votos secretos no se muestran durante `VOTING`.
- [ ] Verificar cierre anticipado cuando todos terminan de escribir o votar.
- [ ] Comprobar empate, unanimidad, sin votos y reacciones con emojis.
- [ ] Revisar premios y tabla de estadísticas al final del ciclo.
- [ ] Probar TalkBack, reducir animaciones, desactivar partículas, silencio y vibración.
