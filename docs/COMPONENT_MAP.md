# Mapa de componentes

Índice de archivos para inspecciones puntuales sin recorrer todo el código. Rutas relativas a `android/app/src/main/`.

## 1. Estructura

```text
android/app/src/main/
├── AndroidManifest.xml                  # Permisos, deep links, FileProvider, servicio y receivers
├── java/net/syncthing/android/
│   ├── SyncthingApp.kt                  # Application: locale, canales de notificación, repositorio singleton
│   ├── data/
│   │   ├── SyncthingApi.kt              # Cliente REST (Ktor/OkHttp): GET/POST/PATCH/DELETE, eventos
│   │   ├── SyncthingRepository.kt       # StateFlows, long-polling, mutaciones, actividad, perfiles
│   │   ├── ConfigJson.kt                # Cuerpos PATCH (merge de dispositivos) + presets de versionado
│   │   ├── PendingFolderPaths.kt        # Ruta destino de carpetas aceptadas
│   │   ├── PerformancePrefs.kt          # Cálculo del preset de rendimiento
│   │   ├── GuiCredentials.kt            # Generación/almacenamiento de credenciales de la Web GUI
│   │   ├── activity/                    # ActivityEntry + ActivityLog (mapeo, merge, filtros)
│   │   └── models/SyncthingModels.kt    # DTOs del core (config, conexiones, eventos, opciones…)
│   ├── service/
│   │   ├── SyncthingService.kt          # Foreground service, estados, reglas Wi-Fi/carga, wake lock
│   │   ├── SyncthingRunner.kt           # Lanza/detiene libsyncthingnative.so, puerto, API key, huérfanos
│   │   ├── NotificationHelper.kt        # Notificaciones de invitación y de aceptación
│   │   ├── NotificationActionReceiver.kt# Aceptar/Rechazar desde la notificación (goAsync)
│   │   ├── BootReceiver.kt              # Arranque automático
│   │   └── PermissionHelper.kt          # Comprobaciones e intents de permisos
│   └── ui/
│       ├── MainActivity.kt              # Activity única, navegación, deep links, cableado de callbacks
│       ├── components/                  # Componentes y diálogos Compose
│       ├── models/SyncFlowUiModels.kt   # UiFolder, UiDevice, UiGlobalStats, UiTrashItem…
│       ├── screens/                     # Pestañas y pantallas completas
│       ├── theme/                       # ColorSchemes.kt (generado), Color.kt (estados), Theme.kt, ThemeManager
│       └── util/                        # FileOpener, QrCodeGenerator
└── res/
    ├── values/strings*.xml              # Inglés (base), separados por módulo — ver I18N.md
    ├── values-es/strings*.xml           # Español
    ├── resources.properties             # unqualifiedResLocale=en (generateLocaleConfig)
    └── xml/                             # file_paths (FileProvider), network_security_config
```

## 2. Pantallas

`MainActivity` enruta con `SyncFlowTab` (`HOME`, `FOLDERS`, `DEVICES`, `SETTINGS`) y superpone pantallas completas.

| Pantalla | Archivo | Responsabilidad |
| :--- | :--- | :--- |
| Inicio | `ui/screens/HomeScreen.kt` | Menú ⋮ (Web UI, Actividad, Registro, Personalización, Servicio), HeroStatusCard, estadísticas, resúmenes. |
| Carpetas | `ui/screens/FoldersScreen.kt` | Lista, invitaciones con modal de revisión, alta/edición, diálogos de ignores/conflictos/papelera/pendientes. |
| Dispositivos | `ui/screens/DevicesScreen.kt` | Este dispositivo (QR/ID), remotos, invitaciones con modal, cercanos, emparejamiento. |
| Ajustes | `ui/screens/SettingsScreen.kt` | Categorías desplegables: privacidad, identidad, apariencia, reglas, red del motor, perfiles, ignoradas, motor. |
| Actividad | `ui/screens/ActivityScreen.kt` | Bitácora de transferencias con filtros (pantalla completa). |
| Permisos | `ui/screens/PermissionsScreen.kt` | Detalle y gestión de permisos (pantalla completa). |
| Onboarding | `ui/screens/OnboardingScreen.kt` | Asistente inicial: almacenamiento, batería, notificaciones, nombre y perfil. |

## 3. Componentes (`ui/components/`)

| Componente | Archivo | Descripción |
| :--- | :--- | :--- |
| Banner del motor | `EngineAlertBanner.kt` | Aviso cuando el motor está detenido o en error; reiniciar/diagnóstico. |
| Estado global | `HeroStatusCard.kt` | Progreso, velocidad, pausar/reanudar todo, última sincronización por carpeta. |
| Estadísticas | `StatsSummaryCard.kt` | Dispositivos, carpetas, archivos y tamaño total. |
| Tarjetas de dispositivo | `DeviceCard.kt` | `ThisDeviceCard`, `DeviceCardFull`, `DeviceCardCompact`. |
| Tarjetas de carpeta | `FolderCard.kt` | `FolderCardFull` (menú contextual), `FolderCardCompact`. |
| Invitaciones | `PendingDeviceCard.kt`, `PendingFolderCard.kt`, `PendingInvitationDialogs.kt` | Tarjeta + modal de revisión con advertencias. |
| Alta / edición de carpeta | `AddFolderDialog.kt`, `EditFolderDialog.kt` | SAF, chips, tipo, dispositivos, versionado. |
| Herramientas de carpeta | `FolderNeedDialog.kt`, `FolderIgnoresDialog.kt`, `FolderConflictsDialog.kt`, `FolderTrashDialog.kt` | Pendientes, `.stignore`, conflictos, `.stversions`. |
| Emparejamiento | `PairDeviceDialog.kt`, `NearbyDevicesDialog.kt`, `ShowDeviceQrDialog.kt`, `EditDeviceDialog.kt` | Alta, descubrimiento, QR, edición. |
| Red del motor | `DaemonNetworkSettings.kt` | Opciones globales `/rest/config/options`. |
| Diagnóstico | `LogViewerDialog.kt`, `SettingsDialog.kt` | Visor de `syncthing.log`, ajustes de puerto. |
| Acceso a la Web GUI | `WebUiCredentialsDialog.kt` | Usuario/contraseña copiables antes de abrir el navegador. |
| Tema | `ThemeSettingsDialog.kt` | Material You, OLED negro, Terracota, Lavanda, Salvia, Grafito (muestras vía `AppTheme.previewColors()`). |
| Navegación | `SyncFlowNavBar.kt` | Barra inferior de 4 pestañas. |

## 4. Motor y datos

- Servicio y binario: [NATIVE_ENGINE.md](NATIVE_ENGINE.md).
- Endpoints, `PATCH` y eventos: [REST_API.md](REST_API.md).
- Deep links de emparejamiento (`MainActivity.handleIntent`): `syncthing://pair?id=&name=`, `neosyncthing://pair?id=&name=`, `https://zer0sh.github.io/neosyncthing-android/pair?id=&name=` (y `https://syncthing.net/pair`). Abren la pestaña Dispositivos con el diálogo de emparejamiento prellenado.
