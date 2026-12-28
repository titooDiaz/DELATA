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
