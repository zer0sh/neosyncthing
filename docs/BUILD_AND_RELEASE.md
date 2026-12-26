# Compilación, pruebas y publicación

## Requisitos

| Herramienta | Versión | Notas |
| :--- | :--- | :--- |
| JDK | 21 (completo, con `javac`) | Gradle 8.11.1 no soporta ejecutarse sobre JDK 24+. Un JRE no sirve: AGP necesita `javac`. |
| Android SDK | platform 35, build-tools 34+ | Ruta en `android/local.properties` (`sdk.dir`). |
| Android NDK | r26c | En `ndk/` o `ANDROID_NDK_HOME`. Solo para compilar el core. |
| Go | 1.23+ | Solo para compilar el core. |

Versiones de dependencias: `android/gradle/libs.versions.toml` (AGP 8.7.3, Kotlin 2.0.21, Compose BOM 2024.12.01, Ktor 3.0.3).

### Compatibilidad con `minSdk 21` (Android 5.0+)

- **Política de stack**: las versiones de AGP (`8.7.3`), Kotlin (`2.0.21`), Compose BOM (`2024.12.01`) y AndroidX en `android/gradle/libs.versions.toml` se mantienen intencionalmente en esta línea para conservar compatibilidad real con **Android 5.0 (`minSdk 21`)** y con los entornos de compilación de F-Droid, evitando actualizaciones de librerías que eleven el requisito mínimo a API 23/24+.
- *Core library desugaring* activado (`desugar_jdk_libs`): `java.time` funciona en API < 26, también dentro de las dependencias.
- APIs de plataforma posteriores a 21 van detrás de `Build.VERSION.SDK_INT` (p. ej. `Process.isAlive()`, `ConnectivityManager.activeNetwork`, exención de batería).
- Verificación: `./gradlew :app:lintDebug` debe terminar con 0 errores `NewApi` (Lint falla el build si aparecen).

## Flujo con Makefile

```bash
make deps           # verifica Go/Java, configura local.properties, licencias y compila el core
make setup          # verifica Go/Java, crea local.properties, acepta licencias SDK
make build-native   # compila libsyncthingnative.so para las 4 ABIs
make apk            # APK debug (compila el core si faltan binarios)
make apk-release    # APK release (minify + shrinkResources + firma)
make bundle         # AAB para Google Play (splits por ABI, densidad e idioma)
make install | run  # instala / instala y abre vía adb
make logs           # logcat filtrado
make test           # tests unitarios JVM
make lint           # Android Lint
```

Todos los APKs (y el `.aab`) se copian a `builds/` (ignorado en Git) con formato `NeoSyncthing-<variant>-<yyyyMMddHHmm>.apk`; `versionName` = `versionName` del catálogo + timestamp de compilación. El `applicationId` de release es `net.neosyncthing.android`, y el build debug añade `applicationIdSuffix = ".debug"` para convivir con el release.

## Compilación del core

`scripts/build-native.sh`:

1. Clona `syncthing-core/` si no existe (está en `.gitignore`).
2. Compila `build.go` para el host y lo usa con `-goos android -goarch <arch> -cc <clang del NDK>`.
3. `CGO_ENABLED=1`, `EXTRA_LDFLAGS="-checklinkname=0 -extldflags -Wl,-z,max-page-size=16384"` (alineación 16 KB, Android 15).
4. Copia el ejecutable a `android/app/src/main/jniLibs/<abi>/libsyncthingnative.so`.

| GOARCH | ABI | Compilador |
| :--- | :--- | :--- |
| `arm64` | `arm64-v8a` | `aarch64-linux-android21-clang` |
| `arm` (GOARM=7) | `armeabi-v7a` | `armv7a-linux-androideabi21-clang` |
| `amd64` | `x86_64` | `x86_64-linux-android21-clang` |
| `386` | `x86` | `i686-linux-android21-clang` |

## Tests

Tests unitarios JVM en `android/app/src/test/` (JUnit 4), centrados en la lógica pura:

| Test | Cubre |
| :--- | :--- |
| `ActivityLogTest` | Mapeo de eventos → actividad, merge en curso → finalizado, límite, filtros. |
| `ConfigJsonTest` | Merge de dispositivos de carpeta para `PATCH`, presets de versionado, fecha RFC 3339. |
| `PendingFolderPathsTest` | Ruta destino de carpetas aceptadas. |
| `FileOpenerTest` | `documentId` de DocumentsUI para abrir la carpeta exacta. |
| `GuiCredentialsTest` | Longitud, alfabeto y aleatoriedad de la contraseña de la GUI. |

```bash
cd android && ./gradlew :app:testDebugUnitTest
```

No hay tests instrumentados; la validación de flujos con el motor real se hace en dispositivo (`make run`).

## Release

- `release` aplica R8 (`proguard-rules.pro` conserva modelos `data.models.**` y anotaciones de kotlinx.serialization).
- Firma `release`: `build.gradle.kts` lee `android/keystore.properties` (ignorado en Git) o las variables de entorno `KEYSTORE_FILE`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` y `KEY_PASSWORD`.
- Baseline Profiles: **pospuesto** (TODO 8.4). Requiere un módulo `:baselineprofile` con Macrobenchmark y un dispositivo/emulador API 28+ para generarlos.
