# Plan de Mejora y Auditoría Técnica — DELATA

> **Regla de mantenimiento:** Al cerrar cada hito, actualizar su estado (`Pendiente` → `Completado`) y la fecha/evidencia de verificación en la tabla de progreso de abajo.

## Progreso por Hitos

| Hito | Estado | Resumen | Verificación |
|---|---|---|---|
| **Hito 0** | ✅ **Completado** | Creación de skills del proyecto (`delata-rtdb-spark-guard` y `delata-game-feel`) y `docs/PLAN_MEJORA.md`. | Archivos creados y validados. |
| **Hito 1** | ✅ **Completado (2027-01-01)** | Blindaje RTDB, concurrencia (`runTransactionSuspend` → `DataSnapshot?`, `transitionPhase` → `GameState?`), listeners granulares (`ChildEventListener` en `history`, `limitToLast(16)` en `reactions`), `hasLeft` vs `isKicked` + `onLeaveRoom` en `StatisticsScreen`, recuperación de anfitrión con gracia de 4,5 s en fases no terminales, `reactionCount` real, `database.rules.json` (incl. `submissions/{cycle}/{uid}/{index}`, `activeRoundKey`, `allowPassVote`, `joinedAt` inmutable, `$other: false`), purga de `private/` + `reactions/` en `finishAndCloseRoom`, y tests Red Team en `rules.test.mjs`. | `./gradlew :app:testDebugUnitTest` ✅ (`35/35` OK tras ajuste `joinRoom` `isHost`); JSON/JS syntax ✅; `cd firebase && npx -y firebase-tools@15 emulators:exec --only database,auth "node tests/rules.test.mjs"` ✅ (código de salida `0`, `ALL DELATA SECURITY RULES CHECKS PASSED`: Red Team, `createRoom`/`joinRoom`, `isRoomReconnectable`/`reconnectRoom`, `tryClaimHostIfOffline`, `finishAndCloseRoom` y `skipQuestion` de Hito 5); `android preview` N/A (sin cambios visuales). |
| **Hito 2** | ✅ **Completado (2027-01-01)** | Interfaces desacopladas (`DelataRoomRepository`, `PreferencesStore`, `QuestionCatalogSource`, `FeedbackController`), `RoomCoordinator` (preservando `hasLeft`, `activeRoundKey`, gracia de 4,5 s, `reconcileCoordinatorIfHost`, avance con desconectados), `GameViewModel` con `SavedStateHandle`, `DelataUiEffect` (`Channel`), `PhaseTimerState` aislado, `lastActiveRoomCode` + `isRoomReconnectable`/`reconnectRoom` + rehidratación de voto/predicción (`fetchMyRoundChoices`), pausa de ticks/audio en background (`ON_START`/`ON_STOP` → `autoPause`/`autoResume`), `collectAsStateWithLifecycle()`, `SnackbarHost`, confeti one-shot en `RevealScreen`, slider de volumen en `onValueChangeFinished` en `SettingsScreen`, y 12 tests unitarios en `GameViewModelTest` con fakes. | `./gradlew :app:testDebugUnitTest` ✅ (23/23 OK: 1 `ExampleUnitTest` + 10 `GameEngineUnitTest` + 12 `GameViewModelTest`). |
| **Hito 3** | ✅ **Completado (2027-01-01)** | Cero ANRs (`LocalQuestionCatalog.preload()` y `SoundManager` en `Dispatchers.IO`, `lastPlayedMs` sincronizado, `play()` seguro antes de carga, `HapticManager` con `EFFECT_CLICK`/`EFFECT_TICK`/`EFFECT_HEAVY_CLICK` en API 29+ y `hasAmplitudeControl()`), diferimiento Layout/Draw (`rememberFloatOffset`/`Tremble`/`PopIn` → `State<Float>`, `DelataConfettiBurst` con `drawBehind` sin `.copy()`, `DelataReactionsOverlay` sin `BoxWithConstraints`, `derivedStateOf` en `PresentingScreen`, `DelataIcons` con `drawWithCache`, `DelataProgressBar` con `drawBehind`, `key(uid)` + `copiedBanner` auto-hide en `LobbyScreen`, `timerContent` aislado en `Writing`/`Presenting`/`Voting`), `edge-to-edge` reactivo en barras del sistema, `.imePadding()` redundante eliminado en `WritingScreen`, `contentDescription` en gear de `HomeScreen` y avatares, `DelataBackButton` unificado, limpieza de `ui/theme/{Color,Type,Theme}.kt`, 9 `@Preview`s (incl. `SuspenseScreenDarkPreview`) y corrección de 3 recortes de texto (`CÓMO JUGAR`, `COMPARTIR`, `ABIERTA`). | `./gradlew :app:testDebugUnitTest --rerun-tasks` ✅ (23/23 OK: 1 `ExampleUnitTest` + 10 `GameEngineUnitTest` + 12 `GameViewModelTest`); `android preview render` ✅ (9/9 PNGs renderizados e inspeccionados; 3 recortes detectados en `Home`/`Lobby` corregidos y re-verificados). |
| **Hito 4** | ✅ **Completado (2027-01-01)** | R8 Full Mode sin `packageScope` (`com.delata.**` y `com.google.firebase.**` optimizados; `rules.keep` documentado sin reglas amplias; `LocalQuestion` y `$$serializer` preservados por consumer rules), `ExampleUnitTest.kt` eliminado, matriz completa `GameStateMachine` (12×12), 12 premios de `AwardCalculator`, 8 `SpecialEvent` + `NONE` de `ResultCalculator`, `QuestionCatalogIntegrityTest` (165 preguntas, deserialización estricta `@Serializable`), flujo «Restablecer sesión anónima y borrar datos locales» con confirmación en `SettingsScreen.kt` + `DelataRepository.resetAnonymousSession` (con `leaveRoom` previo, fallback a `signOut()` offline y `PreferencesStore.clearAll()`), `backup_rules.xml` y `data_extraction_rules.xml` explícitos, y declaración *Data Safety* (incl. `User IDs`) en `docs/DEPLOYMENT.md`. | `./gradlew :app:testDebugUnitTest :app:analyzeReleaseR8Config :app:assembleRelease` ✅ (`31/31` tests OK: 14 `GameEngineUnitTest` + 15 `GameViewModelTest` + 2 `QuestionCatalogIntegrityTest`; R8 `Full Mode=true`, Dex `4.57 MB`, ofuscación `63.60%`, APK `3,163,002 bytes`); `android preview render` ✅ (`SettingsScreenPreview` verificado visualmente sin recortes). |
| **Hito 5** | ✅ **Completado (2027-01-01)** | Mejoras de producto ($0 Spark): tarjeta «Detectives de la ronda» en `RevealScreen.kt` (usando `RoundResult.predictionHits`, 0 bytes extra RTDB), botón discreto «Omitir pregunta» solo para host con `DelataDialog` en `PresentingScreen.kt` y `VotingScreen.kt` (+ transiciones `PRESENTING`/`VOTING` → `PRESENTING`/`CYCLE_RESULTS` en `GameStateMachine`), UX multi-envío (`Pregunta X de N`, progreso, doble-tap guard y recuperación post-*Process Death*) en `WritingScreen.kt` + `GameViewModel`, botón «Compartir resultados» (`Intent.ACTION_SEND` + `buildShareSummaryText`) en `StatisticsScreen.kt`, banco `questions_es.json` equilibrado (`165 → 195`: `110` int. 1, `56` int. 2, `29` int. 3), y panel «Emulador local (solo Debug)» restaurado bajo `BuildConfig.DEBUG` en `SettingsScreen.kt`. Sin cambios en `firebase/database.rules.json` ni `app/build.gradle.kts`. | `./gradlew :app:testDebugUnitTest :app:assembleRelease` ✅ (`35/35` tests OK: 15 `GameEngineUnitTest` + 18 `GameViewModelTest` + 2 `QuestionCatalogIntegrityTest`; APK `3,180,334 bytes`; R8 Full Mode procesando `241` entradas `com.delata.*` y `LocalQuestion`/`$$serializer`); `cd firebase && npx -y firebase-tools@15 emulators:exec --only database,auth "node tests/rules.test.mjs"` ✅ (código de salida `0`, incl. `skipQuestion` en `PRESENTING`/`VOTING` → `PRESENTING`/`CYCLE_RESULTS`); `android preview render` ✅ (6/6 PNGs renderizados e inspeccionados sin recortes ni solapamientos). |

## Decisiones Confirmadas

1. **Multi-pregunta en modo Clásico (`questionsPerPlayer > 1`):** Implementar soporte real multi-envío bajo `rooms/{code}/private/submissions/{cycle}/{uid}/{index}`, definiendo el esquema y las reglas de validación desde el **Hito 1** (y completando el flujo de UI en `WritingScreen` / `GameViewModel` según corresponda).
2. **Privacidad y limpieza en Spark / Google Play:** Purgar `private/` y `reactions/` al cerrar sala en `finishAndCloseRoom` (**Hito 1**) y añadir el botón **«Restablecer sesión anónima y borrar datos locales»** (`FirebaseAuth.currentUser?.delete()` + limpieza de `DataStore`) en `SettingsScreen.kt` (**Hito 4**).
3. **Seguimiento por sesiones:** Ejecutar un hito por sesión y actualizar la tabla **Progreso por Hitos** al inicio de este documento al cerrar cada hito.

---

## Resumen Ejecutivo del Diagnóstico Inicial (Fase 1)

Todos los hallazgos fueron verificados directamente sobre el código fuente, `:app:testDebugUnitTest` (8/8 tests OK), `:app:analyzeReleaseR8Config`, `app/release/mapping.txt`, `app/src/main/assets/questions_es.json` y el escaneo automatizado `play-policy-insights`.

| Dimensión | Estado inicial | Hallazgos clave |
|---|---|---|
| **Multijugador, RTDB y Reglas (Spark)** | ⚠️ Riesgo Alto | Race condition en `WRITING → SELECTING → PRESENTING`, 7 huecos en `database.rules.json` (incl. robo de `joinedAt` y bypass de `allowPassVote`), `leaveRoom` expulsa al propio usuario (`isKicked = true`), host offline sin recuperación en Lobby/Stats, `reactionCount` siempre en `0` (`DRAMA_KING` muerto), listener monolítico en `public/`. |
| **MVVM y Estado (`StateFlow` / `DataStore`)** | ⚠️ Riesgo Alto | Sin canal de efectos de un solo uso (`navController` capturado en callbacks de corrutinas), recuperación nula ante Process Death, `tickerJob` actualiza `DelataUiState` 4 veces/s incluso en fases sin timer o en background, `GameViewModel` de 707 líneas acoplado a `DelataApplication`. |
| **Compose, Edge-to-Edge, Game Feel y ANRs** | ⚠️ Riesgo Medio-Alto | **ANR Medio:** lectura/parseo síncrono de `questions_es.json` en Main thread y 14× `SoundPool.load` en `Application.onCreate()`. Múltiples lecturas de animaciones en Composition en vez de Layout/Draw, `Path` sin cachear en ~20 íconos `Canvas`, contraste de system bars roto en `SUSPENSE`/pantallas oscuras, 0 `@Preview` en todo el proyecto. |
| **Calidad, Pruebas, R8 y Play Policy** | ⚠️ Riesgo Alto | `packageScope` en `build.gradle.kts` **excluye `com.delata.**` y `com.google.firebase.**` de R8** (verificado en `mapping.txt`). Solo 7 tests de motor (4/12 premios cubiertos, 0 tests del JSON de 165 preguntas, 0 tests de ViewModel). `play-policy-insights`: **🟢 Compliant** con 1 recomendación accionable (borrado/reseteo de sesión anónima y purga real de salas). |
| **Producto ($0 Spark)** | 🚀 Gran potencial | 5 mejoras de alto impacto sin coste: reconexión automática a sala activa, mostrar aciertos de predicciones en `RevealScreen`, exponer el botón «Omitir pregunta», equilibrar intensidad 3 (`BOLD`, hoy solo 5/165 preguntas) y restaurar panel Debug de Emulador en `SettingsScreen`. |

---

## Eje 1: Multijugador, RTDB y Reglas de Seguridad (Plan Spark)

### 1.1. Race condition en transición encadenada `WRITING → SELECTING → PRESENTING`
- **Archivo / Símbolo:** [`GameViewModel.kt`](../app/src/main/java/com/delata/presentation/GameViewModel.kt) (`onRoomUpdated` L345-L355, `maybeHandleCoordinatorTick` L396-L402), [`DelataRepository.kt`](../app/src/main/java/com/delata/data/repository/DelataRepository.kt) (`transitionPhase` L562-L633, `buildQueueAndPresentFirst`, `runTransactionSuspend`).
- **Severidad:** **Alta**
- **Riesgo real:** Tras confirmar `transitionPhase(..., GamePhase.SELECTING)`, el ViewModel llama inmediatamente a `repo.buildQueueAndPresentFirst(code, _uiState.value.room ?: snapshot)`. Si el `ValueEventListener` todavía no emitió el nuevo snapshot con `phase = SELECTING` y `version = V + 1`, `buildQueueAndPresentFirst` intenta transicionar esperando `version = V` y `phase = WRITING` y **la transacción aborta**, dejando la sala atascada en `SELECTING` hasta el timeout de 2s (o 5s extra si el coordinador pierde conexión).
- **Solución propuesta:** Hacer que `runTransactionSuspend` devuelva el `DataSnapshot?` comprometido en `onComplete` para que `transitionPhase` retorne el nuevo `GameState?`, pasándolo directamente a `buildQueueAndPresentFirst`, y añadir idempotencia por `(cycle, version)` para que un reintento no duplique la cola.

### 1.2. Vulnerabilidades y huecos de validación en `firebase/database.rules.json`
- **Archivo / Símbolo:** [`firebase/database.rules.json`](../firebase/database.rules.json) (L12-L133).
- **Severidad:** **Alta**
- **Riesgo real (evaluación Red Team):**
  1. **Robo de transferencia de anfitrión vía `joinedAt` (L33-L42):** Un jugador puede sobrescribir libremente su propio campo `joinedAt = 1` en `public/players/$uid`. Como `tryClaimHostIfOffline` y el fallback del coordinador eligen `minByOrNull { it.joinedAt }`, un atacante garantiza heredar siempre el rol de coordinador/anfitrión.
  2. **Bypass de `allowPassVote = false` (L112):** La validación de `votes/$roundKey/$uid/targetUid` permite `'__PASS__'` incondicionalmente sin consultar `settings/allowPassVote`.
  3. **Escalación de lectura de votos privados vía fallback de `gameState` (L45, L107):** A los 4.5s de `phaseEndsAt`, cualquier jugador puede escribir `gameState` sin validar que solo cambie `phase`/`version`, pudiendo fijar `coordinatorUid = auth.uid` y `phase = 'SUSPENSE'` para leer `private/votes/$roundKey` incluso en modo `SECRET` o `ALWAYS_ANONYMOUS` y publicar un `currentResult` manipulado.
  4. **Bypass de `locked` / `status` al entrar a sala (L34):** `players/$uid/.write` no exige que `metadata/locked == false` ni `metadata/status == 'OPEN'` al crear un jugador nuevo; solo se comprueba en el cliente (`joinRoom`).
  5. **`$cycle` y `$roundKey` no ligados a la ronda activa (L89-L96, L106-L125):** Mientras `phase == 'VOTING'` (o `'WRITING'`), un jugador puede escribir votos/preguntas en cualquier `$roundKey` o `$cycle` arbitrario (pasado o futuro).
  6. **Riesgo de agotamiento de cuota Spark (DoS de almacenamiento/descarga):** Faltan reglas `$other: { ".validate": false }` y límites de tamaño en `gameState`, `currentResult`, `history`, `questionQueue`, `reactions` y `presence`. Además, un jugador expulsado (`isKicked == true`) conserva lectura sobre todo `public/` (L12).
- **Solución propuesta:**
  - Bloquear la mutación de `joinedAt` tras la creación (`!data.exists() ? newData.val() == now : newData.val() == data.val()`), impedir que un no-host escriba `isKicked`, e introducir `hasLeft: Boolean` para salida voluntaria.
  - Exigir `settings/allowPassVote == true` para `'__PASS__'`.
  - Exigir `metadata/locked == false && metadata/status == 'OPEN'` al crear un nuevo jugador en `players/$uid`.
  - Almacenar `activeRoundKey` en `gameState` y validar `$roundKey == gameState/activeRoundKey` en `votes` y `predictions`, y `$cycle == '' + gameState/cycle` en `submissions`.
  - **Esquema multi-envío confirmado (Hito 1):** Soportar `submissions/$cycle/$uid/$index` validando `$index` numérico dentro de `0 ..< settings/questionsPerPlayer` (máx. 5), `authorUid == auth.uid` y longitud de `text` entre 4 y 165.
  - Añadir `$other: { ".validate": false }` y límites de longitud en todos los nodos modificables por clientes.

### 1.3. Auto-expulsión irreversible al salir voluntariamente y cierre indebido desde `StatisticsScreen`
- **Archivo / Símbolo:** [`DelataRepository.kt`](../app/src/main/java/com/delata/data/repository/DelataRepository.kt) (`leaveRoom` L422-L437), [`StatisticsScreen.kt`](../app/src/main/java/com/delata/presentation/statistics/StatisticsScreen.kt) (L220-L228), [`DelataApp.kt`](../app/src/main/java/com/delata/presentation/navigation/DelataApp.kt) (L219-L233).
- **Severidad:** **Alta**
- **Riesgo real:**
  1. `leaveRoom()` escribe `isKicked = true` sobre el propio jugador. Si sale por accidente y reintenta unirse con el código, `joinRoom()` (L201) lo bloquea permanentemente con `DelataError.Kicked` y la regla L34 impide reescribir su nodo.
  2. En `StatisticsScreen` (L220-L228), el botón **«SALIR DE LA SALA»** de un jugador **no-host** llama a `onFinishRoom` → `viewModel.finishRoom()` → `repo.finishAndCloseRoom()`, que falla por permisos y nunca marca la salida limpia del jugador ni cancela su `onDisconnect`.
- **Solución propuesta:** Reemplazar el uso de `isKicked = true` en `leaveRoom` por `hasLeft = true` + `isConnected = false` (permitiendo reingreso limpio si la sala sigue abierta) y añadir un callback `onLeaveRoom` dedicado en `StatisticsScreen` para no-hosts.

### 1.4. Salas huérfanas: transferencia automática de anfitrión deshabilitada en `LOBBY`, `CONFIGURING` y `CYCLE_RESULTS`
- **Archivo / Símbolo:** [`GameViewModel.kt`](../app/src/main/java/com/delata/presentation/GameViewModel.kt) (`maybeHandleCoordinatorTick` L368-L380), [`DelataRepository.kt`](../app/src/main/java/com/delata/data/repository/DelataRepository.kt) (`tryClaimHostIfOffline` L394-L420).
- **Severidad:** **Alta**
- **Riesgo real:** La línea 372 retorna inmediatamente si la fase es `LOBBY`, `CONFIGURING`, `CYCLE_RESULTS` o `FINISHED`, **antes** de verificar si el host está desconectado. Si el anfitrión pierde conexión en el Lobby, configurando reglas o en la pantalla de premios, **nadie toma el mando nunca** y todos los jugadores quedan atrapados. Además, `tryClaimHostIfOffline` dispara el robo inmediatamente al primer tick (250 ms) sin periodo de gracia, causando cambios bruscos por microcortes de Wi-Fi/4G; y su `updateChildren` posterior puede dejar desincronizado `metadata/hostUid` respecto a `gameState/coordinatorUid`.
- **Solución propuesta:** Evaluar la recuperación de host en todas las fases activas excepto `FINISHED` (incluyendo `LOBBY`, `CONFIGURING`, `CYCLE_RESULTS`), añadir un periodo de gracia de 4–5 segundos desde que el host pasa a `isConnected == false`, y reconciliar `gameState/coordinatorUid` cuando el host actual note discrepancia.

### 1.5. Sobreconsumo de cuota Spark (descargas/almacenamiento) y `onDisconnect` huérfanos
- **Archivo / Símbolo:** [`DelataRepository.kt`](../app/src/main/java/com/delata/data/repository/DelataRepository.kt) (`observeRoom` L248-L342, `finishAndCloseRoom` L439-L449, `sendReaction` L540-L557).
- **Severidad:** **Alta**
- **Riesgo real:**
  1. Un único `ValueEventListener` en `rooms/{code}/public` recibe y re-parsea TODO el subárbol (incluyendo todo `history` y todas las `reactions`) ante cada cambio mínimo (`lastSeenAt`, `progress`, cada emoji).
  2. `public/reactions` **nunca se purga** entre rondas ni se acota con `limitToLast(16)` en la consulta RTDB, creciendo sin límite durante la partida.
  3. `finishAndCloseRoom` nunca elimina `private/` ni `reactions/`, acumulando basura indefinidamente en el límite de 1 GB de Spark.
  4. Al cerrar `observeRoom` o salir con `leaveRoom`, los handlers `onDisconnect()` nunca se cancelan con `.cancel()`, y en `connectedListener` no se comprueba si el flujo ya cerró o si el jugador fue expulsado.
- **Solución propuesta:**
  - Suscribirse de forma granular (`metadata`, `settings`, `players`, `gameState`, `progress`, `currentResult`, `reactions.orderByChild("timestamp").limitToLast(16)`) y cargar `history` bajo demanda (`.get()` al entrar a `CYCLE_RESULTS`/`FINISHED` o vía `ChildEventListener`).
  - Purgar `reactions` al avanzar de ronda y limpiar `private/` + `reactions/` en `finishAndCloseRoom` *(confirmado)*.
  - Llamar `onDisconnect().cancel()` en `leaveRoom` y guardar `@Volatile` en `auth`/`database` + `AtomicLong` en `lastReactionSentMs`.

### 1.6. Bugs funcionales en el motor multijugador: `reactionCount = 0`, `questionsPerPlayer > 1` y avance temprano con desconectados
- **Archivo / Símbolo:** [`DelataRepository.kt`](../app/src/main/java/com/delata/data/repository/DelataRepository.kt) (L451-L483, L775-L796), [`ResultCalculator.kt`](../app/src/main/java/com/delata/domain/game/ResultCalculator.kt) (L76-L93), [`GameViewModel.kt`](../app/src/main/java/com/delata/presentation/GameViewModel.kt) (L343-L362), [`RoomSettingsScreen.kt`](../app/src/main/java/com/delata/presentation/roomsettings/RoomSettingsScreen.kt) (L144-L146).
- **Severidad:** **Alta**
- **Riesgo real:**
  1. `RoundResult.reactionCount` siempre se guarda en `0`, haciendo **inalcanzables** el premio **El Rey del Drama (`AwardType.DRAMA_KING`)** y la estadística `GroupStats.mostReactedQuestion`.
  2. `RoomSettingsScreen` permite configurar `questionsPerPlayer` en `2, 3 o 5`, pero en modo Clásico `playerSubmissions(code, cycle, uid)` solo almacena 1 pregunta por jugador y `WritingScreen` bloquea tras el primer envío.
  3. El avance temprano en `WRITING` y `VOTING` usa `activePlayers.size` (incluyendo jugadores desconectados); si un jugador se cae, la sala siempre espera al agotamiento completo del reloj.
- **Solución propuesta:** Al cerrar `REVEALING` (en `presentNextQuestionOrCycleResults`), contar las reacciones de esa `roundKey` y actualizar `history/{roundKey}/reactionCount` antes de purgarlas; soportar N envíos por jugador bajo `submissions/{cycle}/{uid}/{index}` *(confirmado)*; calcular `eligibleCount` usando `connectedPlayers.size.coerceAtLeast(1)` para avance temprano.

### 1.7. Cambio de `emulatorHost` en caliente no reinicializa `FirebaseApp`
- **Archivo / Símbolo:** [`FirebaseBootstrap.kt`](../app/src/main/java/com/delata/data/firebase/FirebaseBootstrap.kt) (L38-L61).
- **Severidad:** **Baja**
- **Riesgo real:** Si en Debug se cambia la IP del emulador (`10.0.2.2` → IP LAN), la instancia `delata_emulator` ya inicializada mantiene la `databaseUrl` antigua y `useEmulator` falla silenciosamente dentro de `runCatching`.
- **Solución propuesta:** Comparar `emulatorConfiguredHost != host` y, si cambia, eliminar la app existente (`existing.delete()`) antes de volver a inicializar con la nueva URL y puertos.

---

## Eje 2: Arquitectura MVVM y Estado (`StateFlow` / `DataStore`)

### 2.1. Falta de efectos de un solo uso (`Channel`/`SharedFlow`) y callbacks acoplados a `NavController`
- **Archivo / Símbolo:** [`GameViewModel.kt`](../app/src/main/java/com/delata/presentation/GameViewModel.kt) (L46, L151-L201, L656-L677), [`DelataApp.kt`](../app/src/main/java/com/delata/presentation/navigation/DelataApp.kt) (L45-L54), [`RevealScreen.kt`](../app/src/main/java/com/delata/presentation/reveal/RevealScreen.kt) (L283-L285).
- **Severidad:** **Alta**
- **Riesgo real:**
  - `createRoom`, `joinRoom`, `leaveRoom` y `finishRoom` aceptan lambdas `onSuccess`/`onDone` que capturan `navController` desde Compose; una rotación o recreación de `Activity` durante la llamada de red puede perder o duplicar la navegación.
  - `infoToast` en `DelataUiState` nunca se muestra en UI (estado muerto).
  - `DelataConfettiBurst(triggerKey = result.roundKey)` se redispara si el usuario rota la pantalla o vuelve del segundo plano.
  - `DelataApp` usa `collectAsState()` y el `tickerJob` sigue reproduciendo `DelataSound.TICK` y `DelataHaptic.TICK` con la app en segundo plano.
- **Solución propuesta:** Crear `sealed interface DelataUiEffect` (`NavigateToRoom`, `NavigateHome`, `ShowToast`, `PlayConfetti`) sobre un `Channel` consumido con `repeatOnLifecycle(Lifecycle.State.STARTED)` en `DelataApp`; migrar la recolección de estado a `collectAsStateWithLifecycle()` y pausar ticks/sonidos cuando el proceso no esté en primer plano.

### 2.2. Sin recuperación ante muerte de proceso (Process Death) ni rehidratación de voto propio
- **Archivo / Símbolo:** [`MainActivity.kt`](../app/src/main/java/com/delata/MainActivity.kt) (L19), [`GameViewModel.kt`](../app/src/main/java/com/delata/presentation/GameViewModel.kt) (L62-L88), [`UserPreferencesRepository.kt`](../app/src/main/java/com/delata/data/repository/UserPreferencesRepository.kt) (L16-L63).
- **Severidad:** **Alta**
- **Riesgo real:** Cuando un jugador comparte el código de sala por WhatsApp/Telegram y Android mata el proceso de DELATA por presión de memoria, al volver se pierden `activeRoomCode`, `myDraftQuestion`, `mySelectedVoteUid` y `mySelectedPredictionUid`, devolviendo al usuario a `Splash → Home`.
- **Solución propuesta:** Inyectar `SavedStateHandle` vía `CreationExtras` (`createSavedStateHandle()`) y guardar `lastActiveRoomCode` en `UserPreferencesRepository` (limpiándolo al salir/terminar). Al arrancar, ofrecer reconexión automática si la sala sigue `OPEN`, y leer `private/votes/{roundKey}/{uid}` y `private/predictions/{roundKey}/{uid}` propios al reincorporarse a `VOTING`.

### 2.3. "God ViewModel" acoplado a `DelataApplication` y emisiones innecesarias a 4 Hz en la raíz
- **Archivo / Símbolo:** [`GameViewModel.kt`](../app/src/main/java/com/delata/presentation/GameViewModel.kt) (L62-L105, L216-L241).
- **Severidad:** **Media**
- **Riesgo real:**
  1. `tickerJob` emite `_uiState.update { it.copy(remainingSeconds = ..., totalPhaseSeconds = ...) }` cada **250 ms** aunque `remSec` no haya cambiado y aunque la fase no tenga reloj (`LOBBY`, `CONFIGURING`, `CYCLE_RESULTS`, `FINISHED`). Como `DelataApp` observa `uiState` en la raíz, invalida el scope superior continuamente.
  2. `init` (L90-L104) invoca `repo.isConfigured(...)` en cada emisión de `prefs` (incluso al cambiar volumen o animaciones).
  3. El acoplamiento directo a `DelataApplication` impide escribir tests unitarios de `GameViewModel` con fakes.
- **Solución propuesta:**
  - Exponer `timerState: StateFlow<PhaseTimerState>` separado (actualizado solo cuando `remSec` cambia) o filtrar cambios redundantes; solo correr `isConfigured` con `distinctUntilChangedBy { it.useLocalEmulator to it.emulatorHost }`.
  - Extraer un `RoomCoordinator` e inyectar interfaces (`DelataRoomRepository`, `PreferencesStore`, `FeedbackController`) en el constructor de `GameViewModel`.

### 2.4. Escritura excesiva a `DataStore` al arrastrar el slider de volumen
- **Archivo / Símbolo:** [`SettingsScreen.kt`](../app/src/main/java/com/delata/presentation/settings/SettingsScreen.kt) (L89-L97), [`GameViewModel.kt`](../app/src/main/java/com/delata/presentation/GameViewModel.kt) (L142).
- **Severidad:** **Baja**
- **Riesgo real:** Cada movimiento de 1 px en el `Slider` lanza una transacción de escritura a disco en `DataStore`.
- **Solución propuesta:** Mantener un `remember(prefs.soundVolume) { mutableFloatStateOf(...) }` en `SettingsScreen` y persistir en `DataStore` solo en `onValueChangeFinished`.

---

## Eje 3: Rendimiento Compose, Edge-to-Edge, Game Feel (UI/UX) y Prevención de ANRs

### 3.1. Auditoría ANR (`anr-audit-and-fix`): I/O síncrono en hilo principal en `LocalQuestionCatalog` y `SoundManager`
- **Veredicto:** `ANR risk: yes (MEDIUM)`
- **Archivo / Símbolo:**
  1. [`LocalQuestionCatalog.kt`](../app/src/main/java/com/delata/data/datasource/LocalQuestionCatalog.kt) (`allQuestions` L17-L25) — Cadena probada: `WritingScreen` `onClick` → `GameViewModel.requestSuggestion()`/`useRandomDirectly()` (Main thread) o `viewModelScope.launch` (`Dispatchers.Main.immediate`) → `buildQueueAndPresentFirst` → `assets.open("questions_es.json").readText()` + `Json.decodeFromString`.
  2. [`DelataApplication.kt`](../app/src/main/java/com/delata/DelataApplication.kt) (L27) → [`SoundManager.kt`](../app/src/main/java/com/delata/audio/SoundManager.kt) (L51-L53) — Cadena probada: `Application.onCreate()` (Main thread) ejecuta 14 llamadas `soundPool.load(appContext, sound.resId, 1)` abriendo 14 recursos WAV y realizando IPC síncrono durante el cold start.
- **Candidatos descartados (`anr-audit-and-fix`):**
  - `DelataRepository.kt` (`.await()`): suspendido sobre `Task`, no bloquea el hilo principal.
  - `UserPreferencesRepository.kt` (`DataStore`): delega I/O a `Dispatchers.IO` internamente.
  - `HapticManager.trigger`: llamada Binder corta, no en bucle.
- **Severidad:** **Alta** (por estar en ruta de arranque en frío y en interacción de usuario).
- **Solución propuesta:** Precargar `LocalQuestionCatalog` con `suspend fun preload()` en `withContext(Dispatchers.IO)` (cacheando en memoria con sincronización segura) y mover el bucle `soundPool.load(...)` a una corrutina en `Dispatchers.IO` dentro de un scope de aplicación.

### 3.2. Recomposiciones a 60–120 Hz por leer animaciones en Composition (`jetpack-compose-performance`)
- **Archivo / Símbolo:**
  - [`DelataAnimations.kt`](../app/src/main/java/com/delata/ui/animation/DelataAnimations.kt) (L30-L156: `rememberFloatOffset`, `rememberTrembleOffset`, `rememberPopInScale`, `DelataConfettiBurst` L139).
  - [`DelataMascotHand.kt`](../app/src/main/java/com/delata/ui/components/DelataMascotHand.kt) (L46-L65: `Modifier.offset(x = trembleX.dp, y = bobY.dp)`).
  - [`DelataComponents.kt`](../app/src/main/java/com/delata/ui/components/DelataComponents.kt) (`DelataButton` L101-L138), [`DelataIcons.kt`](../app/src/main/java/com/delata/ui/components/DelataIcons.kt) (`DelataBackButton` L113-L149).
  - [`DelataReactionsOverlay.kt`](../app/src/main/java/com/delata/ui/components/DelataReactionsOverlay.kt) (L36-L86: `BoxWithConstraints` + lectura de `progress.value` en Composition + `Modifier.alpha(alpha)`).
  - [`SuspenseScreen.kt`](../app/src/main/java/com/delata/presentation/suspense/SuspenseScreen.kt) (L45-L77), [`SplashScreen.kt`](../app/src/main/java/com/delata/presentation/splash/SplashScreen.kt) (L64), [`RevealScreen.kt`](../app/src/main/java/com/delata/presentation/reveal/RevealScreen.kt) (L103), [`PresentingScreen.kt`](../app/src/main/java/com/delata/presentation/presenting/PresentingScreen.kt) (L75-L89, L165).
- **Severidad:** **Alta**
- **Riesgo real:** Todas estas animaciones leen el valor animado en el cuerpo del `@Composable`, forzando recomposiciones cada frame en vez de diferir a Layout/Draw. En `DelataReactionsOverlay`, además se usa `BoxWithConstraints` (subcomposition) y se recomponen hasta 12 emojis simultáneamente en cada frame. En `DelataConfettiBurst`, `particles.forEach` + `pt.color.copy(alpha = alpha)` asigna objetos en el loop de dibujo y `if (progress.value >= 1f) return` fuerza recomposición 60–120 veces/s.
- **Solución propuesta:**
  - Devolver `State<Float>` (o lambdas `() -> Float`) y leer únicamente dentro de `Modifier.graphicsLayer { translationX = ...; translationY = ...; scaleX = ...; scaleY = ...; alpha = ... }` o `Modifier.offset { IntOffset(...) }`.
  - En `DelataConfettiBurst`: usar `Spacer(Modifier.fillMaxSize().drawBehind { ... })`, loop indexado `for (i in particles.indices)`, pasar `alpha = alpha` directo a `drawRect(...)` sin `.copy()`, y controlar el fin de animación con un `Boolean` que cambia una sola vez al completar `animateTo`.
  - En `DelataReactionsOverlay`: eliminar `BoxWithConstraints` usando `Modifier.onSizeChanged` + `Modifier.graphicsLayer` que lea `progress.value` solo en Draw.
  - En `PresentingScreen`: usar `val isFront by remember(flip) { derivedStateOf { flip.value >= 90f } }` para recomponer una sola vez al cruzar 90°.

### 3.3. Allocación repetida de `Path` y `Stroke` dentro de `Canvas` en ~20 íconos 3D
- **Archivo / Símbolo:** [`DelataIcons.kt`](../app/src/main/java/com/delata/ui/components/DelataIcons.kt) (L51-L1027).
- **Severidad:** **Media**
- **Riesgo real:** Cada redibujo (p. ej. al pulsar botones 3D) instancia nuevos `Path()` y `Stroke()` en cada frame, generando presión innecesaria de GC (`jetpack-compose-performance` Categoría 6).
- **Solución propuesta:** Migrar los íconos a `Spacer(modifier.size(size).drawWithCache { ... onDrawBehind { ... } })` cacheando los `Path` y `Stroke` por tamaño.

### 3.4. `edge-to-edge`: contraste de barras del sistema e insets redundantes con IME
- **Archivo / Símbolo:** [`MainActivity.kt`](../app/src/main/java/com/delata/MainActivity.kt) (L16), [`DelataApp.kt`](../app/src/main/java/com/delata/presentation/navigation/DelataApp.kt) (L56-L60), [`WritingScreen.kt`](../app/src/main/java/com/delata/presentation/writing/WritingScreen.kt) (L75-L76), [`ProfileEntryScreen.kt`](../app/src/main/java/com/delata/presentation/profile/ProfileEntryScreen.kt) (L71-L73).
- **Severidad:** **Media**
- **Riesgo real:**
  1. `enableEdgeToEdge()` usa el tema del sistema, pero pantallas de fondo oscuro/rojo (`SplashScreen`, `StartingCountdownScreen`, `SelectingScreen`, `SuspenseScreen`) nunca cambian `isAppearanceLightStatusBars`/`isAppearanceLightNavigationBars` (o `SystemBarStyle`), dejando íconos oscuros ilegibles sobre fondos `#17131D` o `#F2343F`.
  2. `WritingScreen` encadena `.safeDrawingPadding().imePadding()` (redundante porque `safeDrawing` ya incluye IME) y aplica `safeDrawingPadding()` antes de `verticalScroll()`, recortando el scroll en lugar de dejar fluir el contenido detrás de las barras con `contentPadding` o protección de barra de estado.
- **Solución propuesta:** Actualizar `WindowInsetsControllerCompat` / `enableEdgeToEdge(statusBarStyle, navigationBarStyle)` de forma reactiva según si la pantalla actual tiene fondo oscuro/marca o papel claro; limpiar `.safeDrawingPadding().imePadding()` en `WritingScreen` (usar `WindowInsets.safeDrawing` una sola vez o `Scaffold` + `fitInside(WindowInsetsRulers.Ime.current)`).

### 3.5. Accesibilidad, microinteracciones, ciclo de vida de `SoundPool` y código muerto
- **Archivo / Símbolo:**
  - [`HomeScreen.kt`](../app/src/main/java/com/delata/presentation/home/HomeScreen.kt) (L83-L92 y L182-L191: botón de ajustes sin `contentDescription` porque `text = ""` y duplicado con el botón inferior «AJUSTES»).
  - [`HowToPlayScreen.kt`](../app/src/main/java/com/delata/presentation/howto/HowToPlayScreen.kt) (L98), [`ProfileEntryScreen.kt`](../app/src/main/java/com/delata/presentation/profile/ProfileEntryScreen.kt) (L78), [`RoomSettingsScreen.kt`](../app/src/main/java/com/delata/presentation/roomsettings/RoomSettingsScreen.kt) (L59): usan `"←"` en lugar de `DelataBackButton`.
  - [`LobbyScreen.kt`](../app/src/main/java/com/delata/presentation/lobby/LobbyScreen.kt) (L68, L248-L251: `copiedBanner` nunca desaparece; `AnimatedVisibility(visible = true)` no anima entradas y falta `key(player.uid)`).
  - [`SoundManager.kt`](../app/src/main/java/com/delata/audio/SoundManager.kt) (L39-L74: `lastPlayedMs` sin sincronización, sin `autoPause()`/`autoResume()` al pasar a background; `Application.onTerminate()` nunca se invoca en dispositivos reales).
  - [`HapticManager.kt`](../app/src/main/java/com/delata/haptics/HapticManager.kt) (L38-L57: aprovechar `VibrationEffect.EFFECT_CLICK` / `EFFECT_TICK` en API 29+ y verificar `hasAmplitudeControl()`).
  - Código muerto: [`Color.kt`](../app/src/main/java/com/delata/ui/theme/Color.kt), [`Type.kt`](../app/src/main/java/com/delata/ui/theme/Type.kt), [`Theme.kt`](../app/src/main/java/com/delata/ui/theme/Theme.kt) (duplica `DELATATheme`).
- **Severidad:** **Media**
- **Solución propuesta:** Añadir `contentDescription` opcional en `DelataButton`, unificar todos los botones atrás con `DelataBackButton`, añadir `key(player.uid)` en listas no-lazy, auto-ocultar `copiedBanner` tras 2s con `LaunchedEffect`, conectar `autoPause`/`autoResume` al ciclo de vida y eliminar los 3 archivos de plantilla muertos en `ui/theme/`.

---

## Eje 4: Calidad, Pruebas, R8 y Políticas de Google Play

### 4.1. `packageScope` en R8 excluye `com.delata.**` y `com.google.firebase.**` de optimización y shrinking
- **Archivo / Símbolo:** [`app/build.gradle.kts`](../app/build.gradle.kts) (L27-L34), [`app/src/main/keepRules/rules.keep`](../app/src/main/keepRules/rules.keep) (L1-L12), [`app/release/mapping.txt`](../app/release/mapping.txt).
- **Severidad:** **Alta**
- **Riesgo real:** Verificado en `app/release/mapping.txt` y mediante `:app:analyzeReleaseR8Config` (AGP 9.5.3 / R8 9.5.29): `packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")` deja **sin shrinking, sin inlining y sin ofuscación** tanto a `com.delata.**` como a `com.google.firebase.**`, inflando el tamaño del APK y perdiendo optimizaciones de rendimiento de Compose/coroutines. Como `DelataRepository` serializa y parsea manualmente (`toMap()` / `DataSnapshot.child(...)`), no usa reflexión de Firebase POJOs (no necesita reglas amplias de modelos Firebase); solo `LocalQuestion` usa `@Serializable` (cubierto por las consumer rules de `kotlinx-serialization`).
- **Solución propuesta:** Eliminar `packageScope` de `buildTypes.release.optimization`, verificar con `./gradlew :app:analyzeReleaseR8Config :app:assembleRelease` y añadir un test de regresión que compruebe deserialización de `LocalQuestion` y ausencia de reglas redundantes en `rules.keep`.

### 4.2. Cobertura de pruebas unitarias, reglas RTDB y ausencia total de `@Preview`
- **Archivo / Símbolo:** [`GameEngineUnitTest.kt`](../app/src/test/java/com/delata/GameEngineUnitTest.kt) (L1-L184), [`ExampleUnitTest.kt`](../app/src/test/java/com/delata/ExampleUnitTest.kt), [`firebase/tests/rules.test.mjs`](../firebase/tests/rules.test.mjs) (L1-L91), [`questions_es.json`](../app/src/main/assets/questions_es.json).
- **Severidad:** **Alta**
- **Riesgo real:**
  - Hoy pasan 8/8 tests (`ExampleUnitTest` + 7 tests en `GameEngineUnitTest`), pero faltan tests para: la matriz completa de transiciones de las 12 fases (`GameStateMachine`), los 8 premios restantes de `AwardCalculator` (`CONTRARIAN`, `HIVE_MIND`, `GHOST`, `CHAOS_CREATOR`, `DRAMA_KING`, `ALMOST_UNANIMOUS_AWARD`, `UNPREDICTABLE`, `WILDCARD`), 4 `SpecialEvent` de `ResultCalculator`, integridad del JSON de **165 preguntas** (y **desequilibrio detectado:** 110 intensidad 1, 50 intensidad 2, **solo 5 intensidad 3**), y tests de `GameViewModel` (concurrencia, desconexiones, fallback).
  - En `rules.test.mjs` faltan tests de transferencia de anfitrión offline/online, fallback de timeout, `allowPassVote`, `joinedAt` inmutable, multi-envío `submissions/{cycle}/{uid}/{index}` y `predictions`.
  - Existen **0 funciones `@Preview`** en `app/src/main/java/`, impidiendo usar `android preview` para verificación visual automatizada.
- **Solución propuesta:** Ampliar la suite unitaria del dominio + banco de 165 preguntas + `GameViewModelTest`, añadir casos red-team a `rules.test.mjs`, eliminar `ExampleUnitTest.kt` y crear `@Preview` de todas las pantallas clave (`Home`, `Lobby`, `Writing`, `Presenting`, `Voting`, `Suspense`, `Reveal`, `Statistics`, `Settings`) para validar con `android preview`.

### 4.3. Auditoría Google Play Policy (`play-policy-insights`)
- **Archivo / Símbolo:** [`DelataRepository.kt`](../app/src/main/java/com/delata/data/repository/DelataRepository.kt) (L86-L99), [`SettingsScreen.kt`](../app/src/main/java/com/delata/presentation/settings/SettingsScreen.kt) (L121-L150), [`AndroidManifest.xml`](../app/src/main/AndroidManifest.xml) (L10-L12), [`backup_rules.xml`](../app/src/main/res/xml/backup_rules.xml), [`data_extraction_rules.xml`](../app/src/main/res/xml/data_extraction_rules.xml).
- **Severidad:** **Media** (Resultado automático: **🟢 Compliant** — 0 violaciones críticas, 1 sugerencia accionable).
- **Riesgo real:**
  - La app no pide login tradicional ni permisos restringidos (`INTERNET`, `ACCESS_NETWORK_STATE`, `VIBRATE`), por lo que no requiere demo credentials ni declaraciones de permisos sensibles.
  - Sin embargo, crea y reutiliza un UID persistente de Firebase Anonymous Auth y almacena `name`, `avatarId`, preguntas, votos y presencia en RTDB **sin purgar salas cerradas** ni ofrecer un botón en `SettingsScreen` para borrar/restablecer la sesión anónima (`FirebaseAuth.currentUser?.delete()`) y limpiar `DataStore`, lo que entra en fricción con la política de *Account/Data Deletion* y con el texto propio de `SettingsScreen` (*«Los datos de la sala son temporales»*).
  - En Play Console **Data Safety** deberá declararse `User IDs` (*App functionality*, `linked_to_user: true`).
  - `backup_rules.xml` y `data_extraction_rules.xml` siguen siendo plantillas con comentarios `TODO`.
- **Solución propuesta *(confirmada)*:** Añadir en `SettingsScreen.kt` un control **«Restablecer sesión anónima y borrar datos locales»** (`auth.currentUser?.delete()` + limpiar `DataStore`) en el **Hito 4**, purgar `private/` y `reactions/` al cerrar sala en `finishAndCloseRoom` (**Hito 1**), configurar explícitamente `backup_rules.xml` / `data_extraction_rules.xml` y documentar la declaración exacta de Data Safety en `docs/DEPLOYMENT.md`.

---

## Eje 5: Mejoras de Producto (Alto Impacto / Bajo Riesgo, $0 Spark)

1. **Reconexión automática a sala activa («Volver a tu partida»):** Guardar `lastActiveRoomCode` en `DataStore` + `SavedStateHandle`. Si el usuario sale a WhatsApp a pegar el código o Android mata la app, vuelve instantáneamente a la sala con su voto y predicción intactos. *(0 coste Spark)*
2. **Tarjeta «Detectives de la ronda» en `RevealScreen`:** `RoundResult.predictionHits` ya se calcula y se sincroniza en RTDB, pero hoy **no se muestra en la revelación**. Mostrar quién acertó la predicción (con celebración especial si acertaste tú) añade un segundo pico emocional por ronda sin 1 solo byte extra en RTDB. *(0 coste Spark)*
3. **Exponer «Omitir pregunta» para el anfitrión en `PRESENTING` / `VOTING`:** `SettingsScreen` ya promete esta herramienta de convivencia y `GameViewModel.skipQuestion()` ya existe, pero no hay botón en la UI. Exponerlo discretamente para el host (con confirmación breve) mejora el control de sala y la seguridad de convivencia. *(0 coste Spark)*
4. **Equilibrar el banco local `questions_es.json` en intensidad 3 (`BOLD`) + compartir resumen/premio:** Hoy intensidad 3 tiene solo 5 preguntas frente a 110 de intensidad 1; añadir ~30 preguntas frescas de intensidad 2–3 (manteniendo respeto) hace que el modo **Atrevido** brille de verdad. Además, un botón «Compartir resultados/premios» en `StatisticsScreen` (texto formateado por `Intent.ACTION_SEND`) impulsa retención viral sin servidor. *(0 coste Spark)*
5. **Restaurar controles de Emulador Local (solo `BuildConfig.DEBUG`) en `SettingsScreen`:** Hoy `SettingsScreen` recibe `onUseEmulatorChange` y `onEmulatorHostChange` pero nunca los renderiza, rompiendo el flujo de desarrollo gratuito documentado en `README.md`. *(0 coste Spark)*

---

## Detalle de Archivos por Hito

- **Hito 0 (Completado):**
  - `.agents/skills/delata-rtdb-spark-guard/SKILL.md`
  - `.agents/skills/delata-game-feel/SKILL.md`
  - `docs/PLAN_MEJORA.md`
- **Hito 1 (RTDB, Concurrencia y Reglas Spark):**
  - `firebase/database.rules.json`
  - `firebase/tests/rules.test.mjs`
  - `app/src/main/java/com/delata/data/firebase/FirebasePaths.kt`
  - `app/src/main/java/com/delata/data/firebase/FirebaseBootstrap.kt`
  - `app/src/main/java/com/delata/data/repository/DelataRepository.kt`
  - `app/src/main/java/com/delata/domain/model/GameModels.kt`
  - `app/src/main/java/com/delata/domain/game/GameStateMachine.kt`
  - `app/src/main/java/com/delata/domain/game/ResultCalculator.kt`
  - `app/src/main/java/com/delata/presentation/GameViewModel.kt`
  - `app/src/main/java/com/delata/presentation/statistics/StatisticsScreen.kt`
  - `app/src/main/java/com/delata/presentation/navigation/DelataApp.kt`
- **Hito 2 (MVVM, Efectos One-Shot y Process Death):**
  - *Notas heredadas del Hito 1:*
    - `GameViewModel` ya mantiene `submittedCycle`/`submittedCount` para multi-envío y usa `transitionPhase(...) → GameState?` y `reconcileCoordinatorIfHost(...)`; al extraer `RoomCoordinator` e interfaces en Hito 2, preservar esos contratos.
    - Al reincorporarse tras *Process Death* en `VOTING`, rehidratar `private/votes/{roundKey}/{uid}` y `private/predictions/{roundKey}/{uid}` aprovechando `GameState.activeRoundKey`.
    - `firebase/database.rules.json` validado en emulador local (`cd firebase && npx -y firebase-tools@15 emulators:exec --only database,auth "node tests/rules.test.mjs"` ✅, código de salida `0`). UIDs sintéticos corregidos a `>= 4` chars (`player2`/`player3`) sin debilitar `hostUid/.validate`.
    - La UI multi-envío en `WritingScreen` (`questionsPerPlayer > 1`) sigue pendiente para el **Hito 5**, aunque el backend/reglas y `GameViewModel.submitMyQuestion` ya soportan índices `0..4`.
  - `app/src/main/java/com/delata/presentation/GameViewModel.kt`
  - `app/src/main/java/com/delata/presentation/navigation/DelataApp.kt`
  - `app/src/main/java/com/delata/MainActivity.kt`
  - `app/src/main/java/com/delata/data/repository/UserPreferencesRepository.kt`
  - `app/src/main/java/com/delata/presentation/settings/SettingsScreen.kt`
  - `app/src/test/java/com/delata/GameViewModelTest.kt`
- **Hito 3 (Cero ANRs, Rendimiento Compose, Edge-to-Edge y Game Feel):**
  - *Notas heredadas del Hito 2:*
    - `SoundManager.autoPause()` y `autoResume()` ya existen y están conectados a `AndroidFeedbackController.setForeground(...)` desde `DelataApp` (`ON_START`/`ON_STOP`); en Hito 3 mover el bucle `soundPool.load(...)` a `Dispatchers.IO` y sincronizar `lastPlayedMs` sin romper esa API.
    - `LocalQuestionCatalog` implementa `QuestionCatalogSource`; al añadir `suspend fun preload()` en `Dispatchers.IO`, preservar `nextSuggestion(...)` y `resetSession()` para no afectar `GameViewModel` ni `GameViewModelTest`.
    - `CollectPhaseTimer` en `DelataApp.kt` ya aísla las emisiones de `PhaseTimerState` en las pantallas cronometradas (`STARTING`, `WRITING`, `PRESENTING`, `VOTING`, `SUSPENSE`), evitando recomponer la raíz y pantallas no cronometradas; en Hito 3 aplicar el diferimiento Layout/Draw a las animaciones y `drawWithCache` en íconos.
    - `RevealScreen` ahora recibe `confettiTriggerKey: String?` disparado una sola vez por `DelataUiEffect.PlayConfetti`; mantener ese contrato al optimizar `DelataConfettiBurst` y añadir `@Preview`.
  - `app/src/main/java/com/delata/DelataApplication.kt`
  - `app/src/main/java/com/delata/data/datasource/LocalQuestionCatalog.kt`
  - `app/src/main/java/com/delata/audio/SoundManager.kt`
  - `app/src/main/java/com/delata/haptics/HapticManager.kt`
  - `app/src/main/java/com/delata/ui/animation/DelataAnimations.kt`
  - `app/src/main/java/com/delata/ui/components/DelataComponents.kt`
  - `app/src/main/java/com/delata/ui/components/DelataIcons.kt`
  - `app/src/main/java/com/delata/ui/components/DelataMascotHand.kt`
  - `app/src/main/java/com/delata/ui/components/DelataReactionsOverlay.kt`
  - Pantallas en `app/src/main/java/com/delata/presentation/` (incluyendo `@Preview`) y limpieza de `ui/theme/{Color,Type,Theme}.kt`.
- **Hito 4 (Tests completos, R8 Full Mode y Google Play Readiness):**
  - *Notas heredadas del Hito 3:*
    - Al eliminar `packageScope` en `app/build.gradle.kts` para activar R8 Full Mode, verificar que `LocalQuestion` (`@Serializable` cargado desde `assets/questions_es.json` en `LocalQuestionCatalog.preload()` sobre `Dispatchers.IO`) siga deserializando correctamente en `:app:assembleRelease`.
    - Al ampliar la suite de tests (12 fases, 12 premios, 8 eventos, 165 preguntas) y eliminar `ExampleUnitTest.kt`, preservar `GameViewModelTest` y los 9 `@Preview`s de pantalla (`android preview render --build-working-dir=app --fqn=...`).
    - Al añadir «Restablecer sesión anónima y borrar datos locales» en `SettingsScreen.kt` y configurar `backup_rules.xml` / `data_extraction_rules.xml`, mantener `DelataBackButton`, `SettingsScreenPreview` y el guardado de slider en `onValueChangeFinished`.
    - `DelataApplication` ahora mantiene `appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)` para precarga asíncrona de `LocalQuestionCatalog` y `SoundManager`.
  - `app/build.gradle.kts`
  - `app/src/main/keepRules/rules.keep`
  - `app/src/main/res/xml/backup_rules.xml`
  - `app/src/main/res/xml/data_extraction_rules.xml`
  - `app/src/main/java/com/delata/presentation/settings/SettingsScreen.kt`
  - `app/src/test/java/com/delata/GameEngineUnitTest.kt` (y tests de banco de 165 preguntas)
  - `docs/DEPLOYMENT.md`
- **Hito 5 (Mejoras de Producto $0 Spark):**
  - *Notas heredadas del Hito 4:*
    - Al añadir nuevas preguntas (intensidad 2–3) en `app/src/main/assets/questions_es.json`, actualizar la aserción de conteo (`165`) en `app/src/test/java/com/delata/QuestionCatalogIntegrityTest.kt` (y mantener IDs/textos normalizados únicos y `language == "es"`).
    - Al restaurar el panel Debug de emulador local en `SettingsScreen.kt` (solo `BuildConfig.DEBUG`), preservar el botón **«Restablecer sesión anónima y borrar datos locales»**, su diálogo de confirmación, `DelataBackButton` y el `Slider` con `onValueChangeFinished`, y volver a verificar `SettingsScreenPreview` con `android preview render`.
    - `DelataButton` admite ahora el parámetro opcional `maxLines: Int = 1` (retrocompatible) con texto centrado; reutilizarlo si algún botón nuevo de Hito 5 necesita 2 líneas.
    - R8 Full Mode está activo sin `packageScope`; validar `:app:assembleRelease` si se introducen nuevos modelos `@Serializable` o usos de reflexión en Hito 5.
  - `app/src/main/java/com/delata/presentation/reveal/RevealScreen.kt`
  - `app/src/main/java/com/delata/presentation/presenting/PresentingScreen.kt`
  - `app/src/main/java/com/delata/presentation/voting/VotingScreen.kt`
  - `app/src/main/java/com/delata/presentation/writing/WritingScreen.kt`
  - `app/src/main/java/com/delata/presentation/statistics/StatisticsScreen.kt`
  - `app/src/main/java/com/delata/presentation/settings/SettingsScreen.kt`
  - `app/src/main/assets/questions_es.json`
