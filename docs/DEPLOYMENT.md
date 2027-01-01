# Guía de Configuración y Despliegue Gratuito ($0 USD) — DELATA

## 1. Crear proyecto Firebase Spark (GRATIS, sin tarjeta)
1. Entra a [Firebase Console](https://console.firebase.google.com/) y crea un proyecto nuevo (**plan Spark** — **NO** habilites Blaze ni Cloud Billing).
2. Activa **Authentication → Sign-in method → Anonymous**.
3. Crea **Realtime Database** en modo bloqueado (región cercana a tus jugadores).
4. Publica las reglas de `firebase/database.rules.json` en **Realtime Database → Rules**.
5. Registra la app Android con package name **`com.delata`**.
6. Descarga `google-services.json` y colócalo en:
   ```text
   app/google-services.json
   ```
   *(El archivo `app/build.gradle.kts` detecta automáticamente `google-services.json` y activa el plugin `com.google.gms.google-services`.)*

## 2. Probar localmente con Firebase Emulator Suite (sin tocar la nube)
1. Instala Firebase CLI (gratuito): `npm install -g firebase-tools`.
2. Inicia emuladores:
   ```bash
   cd firebase && firebase emulators:start --only auth,database
   ```
3. En la app (compilación **debug**), ve a **Ajustes → Conexión Firebase (Debug)** y activa **Usar Emulador Local** (`10.0.2.2` para emulador Android, o la IP local de tu PC en Wi-Fi para teléfonos físicos).

## 3. Compilar APK Debug
```bash
JAVA_HOME=/home/miguel/Downloads/android-studio/jbr ./gradlew :app:assembleDebug
```
Salida: `app/build/outputs/apk/debug/app-debug.apk`.

## 4. Generar APK Firmado para distribución manual gratuita
1. Crea tu keystore local (guarda la clave fuera de Git):
   ```bash
   keytool -genkey -v -keystore delata-release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias delata
   ```
2. En Android Studio: **Build → Generate Signed App Bundle / APK → APK** (modo Release).
3. Comparte el APK directamente para pruebas.

> **Nota sobre Google Play:** Distribuir por APK manual es **$0**. Publicar en Google Play requiere una cuota única externa de registro de desarrollador ajena a Firebase Spark.

## 5. Google Play Console — Declaración de Data Safety y Privacidad

Usa estos valores exactos al completar el formulario **Data Safety** en Google Play Console:

### Respuestas generales
- **¿La app recopila o comparte alguno de los tipos de datos requeridos?** **Sí** (recopilación mínima para el multijugador en Firebase Spark).
- **¿Se comparten datos con terceros?** **No**.
- **¿Todos los datos recopilados se cifran en tránsito?** **Sí** (HTTPS/TLS hacia Firebase Auth y Realtime Database).
- **¿Ofrece un mecanismo para solicitar el borrado de datos / cuenta?** **Sí** — dentro de la propia app en **Ajustes → Privacidad y convivencia → «Restablecer sesión anónima y borrar datos locales»** (ejecuta `FirebaseAuth.currentUser?.delete()` con fallback a `signOut()` si no hay conexión, cancela `onDisconnect()` y sale limpiamente si hay sala activa, y ejecuta `DataStore.clear()`). Además, al cerrar una sala (`finishAndCloseRoom`), el anfitrión purga explícitamente `private/` y `reactions/` en RTDB.

### Tipos de datos declarados

| Categoría Play Console | Tipo de dato | Recopilado | Compartido | Obligatorio | Vinculado al usuario | Finalidad |
|---|---|---|---|---|---|---|
| **Personal info** | **User IDs** (`UID` anónimo de Firebase Auth) | Sí | No | Sí (para modo online) | `linked_to_user: true` | `App functionality` (identidad temporal en salas, roles de anfitrión, permisos RTDB) |
| **Personal info** | **Name** (apodo libre elegido para la sala) | Sí | No | Sí (para modo online) | `linked_to_user: true` | `App functionality` (mostrar nombre del jugador en la sala) |
| **App activity** | **Other user-generated content** (preguntas, votos, predicciones y reacciones temporales de sala) | Sí | No | Sí (durante la partida) | `linked_to_user: true` | `App functionality` (dinámica de juego; `private/` y `reactions/` se purgan al cerrar la sala) |

### Permisos y copia de seguridad
- **Permisos en `AndroidManifest.xml`:** únicamente `INTERNET`, `ACCESS_NETWORK_STATE` y `VIBRATE`. No hay permisos restringidos, SDKs de anuncios/analítica ni login tradicional (no se requieren credenciales demo para revisión).
- **Backup / extracción de datos:** `app/src/main/res/xml/backup_rules.xml` y `app/src/main/res/xml/data_extraction_rules.xml` excluyen explícitamente todos los dominios (`root`, `file`, `database`, `sharedpref`, `external`) en cloud backup y `device-transfer`, evitando copiar tokens de Firebase Anonymous Auth o `delata_prefs.preferences_pb` (incluido `last_active_room_code`) entre dispositivos.
