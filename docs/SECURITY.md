# Seguridad y Limitaciones — DELATA

Archivo de reglas: [`firebase/database.rules.json`](../firebase/database.rules.json)  
Pruebas automatizadas para Emulator Suite: [`firebase/tests/rules.test.mjs`](../firebase/tests/rules.test.mjs)

## Qué SÍ protegen las Security Rules
- Bloqueo total para usuarios no autenticados (`auth == null`).
- Prohibición de listar globalmente `/rooms`.
- Validación de tipos, longitudes y rangos en `metadata`, `settings`, `players`, `gameState`, `submissions` y `reactions`.
- Los jugadores expulsados (`isKicked == true`) no pueden volver a votar, escribir ni reaccionar.
- Solo el propietario de `uid` puede escribir su voto, pregunta, predicción y presencia.
- **Anti-duplicado de voto:** Cuando `allowVoteChange == false`, una vez existe `votes/{roundKey}/{uid}` la regla bloquea sobrescrituras.
- **Bloqueo de autovoto:** Si `allowSelfVote == false`, `targetUid != auth.uid`.
- **Aislamiento durante votación:** Nadie (ni el anfitrión) puede leer los votos ajenos mientras `phase == 'VOTING'`.
- **Protección de rol:** Solo el anfitrión puede editar `settings` o expulsar jugadores. La transferencia de emergencia solo ocurre si `players/{hostUid}/isConnected == false`.

## Limitaciones honestas sin Cloud Functions (plan Spark)
Sin un servidor autoritativo propio:
1. **Confianza parcial en el coordinador al hacer el conteo:** Durante `SUSPENSE`, el coordinador necesita leer `private/votes` para escribir `public/currentResult`. Un cliente modificado que actúe como coordinador podría inspeccionar votos en modo `ALWAYS_ANONYMOUS` o publicar un conteo alterado.
2. **Exactitud del reloj:** `phaseEndsAt` es escrito por el coordinador usando `.info/serverTimeOffset`. Un cliente alterado podría adelantar o retrasar levemente un cierre.
3. **Moderación de texto:** No hay filtro de lenguaje automático por IA ni backend de reportes persistentes. Se mitiga con normas de convivencia, botón **Omitir**, expulsión por el anfitrión y salas privadas por código.
4. **Limpieza automática de salas viejas:** No hay tareas programadas (cron) en Spark.

## Evaluación de Firebase App Check
- **Costo:** Disponible gratuitamente en Spark con Play Integrity en Android.
- **Qué protege:** Ayuda a verificar que las solicitudes provienen del APK legítimo y no de scripts externos.
- **Qué NO protege:** No sustituye a `database.rules.json`.
- **Recomendación:** Configurar inicialmente en modo **Monitoreo** (no Enforced) para no bloquear pruebas legítimas ni emuladores sin soporte de Play Integrity.
