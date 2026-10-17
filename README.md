# Syncthing Android (Modern Native Client)

Cliente nativo y ligero de Syncthing para Android construido con Jetpack Compose y Material Design 3 (Material You), preparado para el ecosistema moderno de Android 14+ y compatible con la publicacion en Google Play Store mediante Android App Bundle (.aab).

---

## Caracteristicas Principales

* **Interfaz de Usuario Moderna:** Disenada 100% en Jetpack Compose, adoptando componentes Material 3 y paletas dinamicas acordes al fondo de pantalla del sistema (Dynamic Color / Material You).
* **Compatibilidad Multi-ABI (32 y 64 bits):**
  * `arm64-v8a`: Dispositivos modernos de 64 bits (estandar principal).
  * `armeabi-v7a`: Dispositivos clasicos de 32 bits (soporte para telefonos y tablets antiguas).
  * `x86_64`: Emuladores modernos y dispositivos con chips Intel/AMD de 64 bits.
  * `x86`: Emuladores y dispositivos legacy de 32 bits.
* **Soporte de Versiones de Android:**
  * `minSdk: 21` (Android 5.0 Lollipop) para garantizar compatibilidad retrospectiva con dispositivos legados.
  * `targetSdk: 35` (Android 15) cumpliendo con las directivas actuales de Google Play Store.
* **Servicio en Primer Plano Conforme con Android 14+:**
  * Uso de `ForegroundService` con tipo `dataSync`.
  * Canal de notificaciones persistente de baja prioridad con acciones de control.
  * Gestion inteligente de `WakeLock` y soporte para autoarranque mediante `BootReceiver`.
* **Cumplimiento de Politicas de Almacenamiento:**
  * Declaracion estructurada de `MANAGE_EXTERNAL_STORAGE` para permitir sincronizacion bidireccional sobre rutas POSIX reales sin el cuello de botella de SAF.
* **Arquitectura Desacoplada:**
  * El nucleo oficial de Go (`libsyncthingnative.so`) se ejecuta como binario de alto rendimiento.
  * La interfaz en Kotlin se comunica de forma asincrona mediante un cliente HTTP local (Ktor + OkHttp) consumiendo la API REST y eventos en `127.0.0.1:8384`.

---

## Estructura del Repositorio

```text
syncthing-android/
├── syncthing-core/    # Codigo fuente oficial de Syncthing (Go)
├── scripts/           # Scripts de automatizacion y cross-compilacion multi-ABI
│   └── build-native.sh
└── android/           # Proyecto Android (Gradle + Kotlin + Jetpack Compose)
    ├── app/
    │   ├── src/main/
    │   │   ├── java/net/syncthing/android/
    │   │   │   ├── SyncthingApp.kt
    │   │   │   ├── data/       # API REST y modelos de datos
    │   │   │   ├── service/    # ForegroundService y SyncthingRunner
    │   │   │   └── ui/         # Pantallas Compose y temas
    │   │   └── jniLibs/        # Binarios compilados (arm64, armeabi-v7a, x86_64, x86)
    │   └── build.gradle.kts
    ├── gradle/
    │   └── libs.versions.toml  # Catalogo de dependencias
    └── gradlew
```

---

## Flujo de Compilacion con Makefile

El proyecto cuenta con un `Makefile` centralizado en la raiz para automatizar la configuracion del entorno, la compilacion del nucleo nativo de Go y la generacion de los paquetes Android:

### 1. Preparacion del entorno y compilacion nativa

* **Verificar dependencias del sistema y entorno:**
  ```bash
  make setup
  ```

* **Compilar los binarios nativos multi-ABI (arm64-v8a, armeabi-v7a, x86_64, x86):**
  ```bash
  make build-native
  ```

* **Consultar el estado del proyecto y binarios:**
  ```bash
  make status
  ```

### 2. Generacion de APKs y Bundles

* **Compilar APK de depuracion (Debug):**
  ```bash
  make apk
  # o bien: make apk-debug
  ```

* **Compilar APK Release:**
  ```bash
  make apk-release
  ```

* **Generar Android App Bundle (.aab) para Google Play:**
  ```bash
  make bundle
  # o bien: make aab
  ```

### 3. Despliegue y pruebas en dispositivo (ADB)

* **Instalar APK en dispositivo conectado:**
  ```bash
  make install
  ```

* **Instalar y ejecutar aplicacion:**
  ```bash
  make run
  ```

* **Inspeccionar registros en vivo filtrados:**
  ```bash
  make logs
  ```
