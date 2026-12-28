# Estrategia de Capa Gratuita ($0 USD/mes) — DELATA

## Compromiso económico
DELATA está diseñada para operar con un presupuesto de **$0 USD al mes** usando exclusivamente **Firebase Spark Plan** y recursos locales empaquetados en el APK. No requiere tarjeta bancaria, Cloud Billing, Blaze, Cloud Functions, Cloud Storage ni APIs comerciales.

## Recursos y cuotas oficiales verificadas (Firebase Spark)

| Servicio | Cuota Spark verificada | Uso en DELATA |
|---|---|---|
| Firebase Realtime Database — Conexiones simultáneas | **100 conexiones** (límite estricto) | Salas activas + presencia + estado |
| Firebase Realtime Database — Almacenamiento | **1 GB** | Solo salas activas temporales |
| Firebase Realtime Database — Descargas | **10 GB/mes** (~360 MB/día orientativo) | Listeners por sala individual |
| Firebase Authentication (Anónima) | **3,000 DAUs** (Identity Platform free tier), hasta 100M cuentas, ~100 creaciones/h/IP | Identidad anónima sin correo ni clave |
| Firebase App Check (Play Integrity) | Disponible sin costo en Spark | Opcional en modo monitoreo (ver `SECURITY.md`) |
| Firebase Crashlytics | Gratuito en Spark (máx. 64 KB logs/claves por reporte) | Opcional futuro sin costo |
| Cloud Functions / Extensions / Storage | **NO USADOS** (requieren Blaze o consumen cuotas extra) | Eliminados de la arquitectura |

> **Fuentes verificadas:** documentación oficial de Firebase (`firebase.google.com/pricing`, cuotas de Realtime Database y límites de Authentication anónima). Los límites pueden cambiar por Google; revisar antes de cada release público.

## Optimizaciones aplicadas en DELATA
1. **Cero escrituras por pulsación o por segundo:** Las preguntas se envían únicamente al confirmar. Los temporizadores se calculan localmente con `.info/serverTimeOffset` + `phaseEndsAt`.
2. **Cero listeners globales:** Nunca se escucha `/rooms`. Cada cliente solo observa `/rooms/{roomCode}/public`, `.info/connected` y `.info/serverTimeOffset`.
3. **Catálogo y avatares locales:** Las **165 preguntas** viven en `app/src/main/assets/questions_es.json` (~18 KB) y los avatares son emojis locales. Cero Cloud Storage.
4. **Reacciones con rate limit:** Mínimo 550 ms entre envíos por cliente; las animaciones de confeti, volteo de carta y emojis flotantes corren localmente.
5. **Sin historial infinito:** Cada ronda sobrescribe `currentResult` y guarda un resumen compacto en `history/{roundKey}`.
6. **Audio y fuentes locales:** 14 efectos WAV originales (~216 KB total) y tipografías OFL Fredoka/Nunito (~428 KB total) empaquetadas en el APK.

## Estimación teórica de consumo (NO medición real)

Supuestos orientativos:
- Payload medio de `rooms/{code}/public` ≈ 2.2 KB (5 jugadores) / 4.0 KB (10 jugadores).
- 1 ciclo de 5 rondas (~15 actualizaciones de estado/progreso/resultado + ~10 reacciones ≈ 35 eventos propagados a cada cliente).

| Escenario | Conexiones | Descarga estimada/partida | Riesgo Spark |
|---|---|---|---|
| 1 sala, 5 jugadores, 1 ciclo | 5 | ~0.4–0.9 MB | Muy bajo |
| 1 sala, 10 jugadores, 1 ciclo | 10 | ~1.5–2.8 MB | Bajo |
| 10 salas simultáneas (5 jug. c/u) | 50 | ~4–9 MB/ciclo | Moderado |
| 50 jugadores simultáneos | 50 | 50% del tope de conexiones | Moderado |
| 100 conexiones simultáneas | 100 | **100% del tope duro Spark** | **Crítico (bloquea nuevos accesos)** |

*Nota:* Estas cifras son **estimaciones matemáticas** previas a instrumentación real con el Firebase Usage Dashboard.

## Qué pasa si se agota una cuota en Spark
En el plan Spark no hay cobros automáticos: Firebase restringe temporalmente el servicio:
- **>100 conexiones simultáneas:** Nuevos jugadores reciben error de conexión hasta que otros salgan (`QuotaExceeded`).
- **>10 GB/mes de descargas:** RTDB pausa lecturas/escrituras hasta el reinicio mensual.
- **Rate limit de Auth anónima (~100/h/IP):** Únicamente afectaría redes NAT gigantes o pruebas automatizadas intensivas.

## Escalamiento futuro (fuera de presupuesto $0)
Si DELATA superara cientos de jugadores simultáneos o requiriera limpieza programada automática, anti-trampa autoritativo en servidor y moderación automática, sería necesario evaluar **Firebase Blaze** (Cloud Functions + RTDB sharding) o un servidor propio (WebSockets). **Publicar en Google Play** también implica un costo único externo de registro de desarrollador (fuera del MVP por APK manual).
