# Arquitectura — DELATA

## Stack nativo Android
- **Lenguaje:** Kotlin (`2.2.10`)
- **UI:** Jetpack Compose + Material 3 (base) + Sistema visual propio (`DelataTheme`)
- **Navegación:** Navigation Compose
- **Estado:** MVVM + `ViewModel` + `StateFlow` + Corrutinas estructuradas
- **Persistencia local:** DataStore Preferences (preferencias sensoriales, accesibilidad, perfil y modo emulador debug)
- **Serialización:** Kotlinx Serialization JSON (`questions_es.json`)
- **Backend gratuito:** Firebase Anonymous Authentication + Firebase Realtime Database (Spark)
- **Audio / Háptica:** `SoundPool` + `Vibrator` / `VibratorManager`

## Capas del proyecto

```text
app/src/main/java/com/delata/
├── data/
│   ├── datasource/LocalQuestionCatalog.kt   # Banco local JSON (165 preguntas, 15 categorías)
│   ├── firebase/
│   │   ├── FirebaseBootstrap.kt             # Resolución segura: google-services.json o Emulator (solo debug)
│   │   ├── FirebasePaths.kt                 # Rutas tipadas de RTDB
│   │   └── FirebaseErrorMapper.kt           # Errores amigables para UI
│   └── repository/
│       ├── DelataRepository.kt              # Multijugador real en RTDB (transacciones, presencia, votos)
│       └── UserPreferencesRepository.kt     # DataStore Preferences
├── domain/
│   ├── game/
│   │   ├── GameStateMachine.kt              # Reglas de transición, versión, expiración y avance temprano
│   │   ├── QuestionNormalizer.kt            # Validación 120 chars, normalización y deduplicación
│   │   ├── ResultCalculator.kt              # Conteo, entropía, empates, unanimidad y eventos especiales
│   │   ├── AwardCalculator.kt               # 12 premios + métricas individuales y grupales
│   │   └── RoomCodeGenerator.kt             # Códigos de 5 caracteres sin ambigüedad (0/O/1/I excluidos)
│   └── model/                               # Modelos puros de dominio y catálogo de avatares
├── audio/SoundManager.kt                    # SoundPool con 14 WAV originales y anti-spam
├── haptics/HapticManager.kt                 # Patrones hápticos API 24–37
├── ui/
│   ├── animation/DelataAnimations.kt        # Flotación, temblor, pop-in, confeti (respetando accesibilidad)
│   ├── components/                          # DelataButton, DelataCard, DelataAvatar, DelataTimer, Mascot...
│   └── theme/                               # Paleta, Fredoka + Nunito OFL, formas y espaciado
└── presentation/
    ├── GameViewModel.kt                     # Orquestador MVVM + loop coordinador + ticker
    ├── navigation/DelataApp.kt              # NavHost + enrutado por GamePhase
    └── splash, home, howto, settings, profile, lobby, roomsettings, writing, presenting, voting, suspense, reveal, statistics
```

## Coordinación multijugador sin Cloud Functions
1. **Reloj compartido:** Cada cliente observa `.info/serverTimeOffset`. Los plazos se almacenan como `phaseEndsAt = estimatedServerNow + durationMs`.
2. **Transiciones atómicas:** `transitionPhase()` usa `runTransaction` sobre `public/gameState` validando `current.version == expectedVersion && current.phase == expectedPhase`.
3. **Avance temprano:** El coordinador avanza a `SELECTING` o `SUSPENSE` en cuanto todos los jugadores elegibles completan la fase.
4. **Recuperación ante desconexión:** Presencia con `.info/connected` + `onDisconnect()`. Si el anfitrión aparece desconectado, el jugador conectado más antiguo reclama liderazgo con transacción sobre `public/metadata`.
5. **Respaldo por expiración:** Si el coordinador se cuelga más de 5 segundos después de `phaseEndsAt`, el siguiente jugador conectado más antiguo puede cerrar la fase.
