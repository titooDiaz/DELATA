# DELATA

**Tus amigos saben demasiado.**  
*Todos tienen secretos. Tus amigos tienen pruebas.*

Videojuego social multijugador nativo para Android (**Kotlin + Jetpack Compose + Firebase Spark**) diseñado para funcionar con presupuesto **$0 USD/mes**.

## Características principales
- Multijugador real en tiempo real con **Firebase Anonymous Auth + Realtime Database (Spark)**.
- Salas privadas con códigos de 5 caracteres sin ambigüedad (`D7K4P`), copia y compartir nativo.
- Máquina de estados completa con transacciones y `.info/serverTimeOffset`.
- Presencia con `onDisconnect()` y transferencia automática de anfitrión.
- Privacidad real por estructura (`public/` vs `private/`) y `firebase/database.rules.json`.
- Banco local de **165 preguntas originales en español** across 15 categorías (`app/src/main/assets/questions_es.json`).
- **12 premios coleccionables** con fórmulas matemáticas verificables y estadísticas grupales.
- Dirección artística táctil propia (`DelataTheme`, Fredoka + Nunito OFL, mascota vectorial, `DelataButton`, cartas físicas, confeti y reacciones).
- **14 efectos de sonido originales** (`SoundPool`) + patrones hápticos (`HapticManager`) + controles de accesibilidad.

## Documentación
- [`docs/FREE_TIER_STRATEGY.md`](docs/FREE_TIER_STRATEGY.md) — Cuotas Spark verificadas y estimación de consumo.
- [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md) — Capas, flujo unidireccional y sincronización sin Cloud Functions.
- [`docs/DATABASE_SCHEMA.md`](docs/DATABASE_SCHEMA.md) — Esquema `public/` y `private/` en RTDB.
- [`docs/SECURITY.md`](docs/SECURITY.md) — Security Rules, pruebas y limitaciones honestas.
- [`docs/GAME_RULES.md`](docs/GAME_RULES.md) — Eventos especiales y fórmulas de premios.
- [`docs/ASSET_LICENSES.md`](docs/ASSET_LICENSES.md) — Licencias OFL y procedencia original.
- [`docs/TESTING.md`](docs/TESTING.md) — Pruebas unitarias, Emulator Suite y checklist manual.
- [`docs/DEPLOYMENT.md`](docs/DEPLOYMENT.md) — Configuración Spark, Emulador y compilación APK.

## Inicio rápido
1. Agrega tu `app/google-services.json` (plan Firebase Spark gratuito) o activa el **Emulador Local** en *Ajustes (Debug)*.
2. Compila e instala:
   ```bash
   ./gradlew :app:testDebugUnitTest :app:assembleDebug
   ```
