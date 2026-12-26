# Arquitectura

NeoSyncthing es un cliente Android que **no reimplementa Syncthing**: empaqueta el binario oficial de Go y lo controla por su API REST local. La app Kotlin/Compose es solo orquestación y presentación.

## Vista general

```mermaid
flowchart LR
    subgraph App["Proceso Android (Kotlin)"]
        UI["UI Compose<br/>MainActivity + screens/"]
        Repo["SyncthingRepository<br/>(singleton en SyncthingApp)"]
        Api["SyncthingApi<br/>(Ktor + OkHttp)"]
        Svc["SyncthingService<br/>(Foreground dataSync)"]
        Runner["SyncthingRunner"]
        Recv["NotificationActionReceiver<br/>BootReceiver"]
    end
    subgraph Native["Proceso nativo"]
        Core["libsyncthingnative.so<br/>(Syncthing v2, Go)"]
    end

    UI -- "collectAsState()" --> Repo
    UI -- "callbacks suspend" --> Repo
    Recv --> Repo
    Repo --> Api
    Svc --> Runner
    Svc -- "StateFlow estado/puerto" --> Repo
    Runner -- "ProcessBuilder serve" --> Core
    Api -- "HTTP 127.0.0.1:{puerto}<br/>X-API-Key" --> Core
```

## Capas

| Capa | Paquete | Responsabilidad |
| :--- | :--- | :--- |
| Presentación | `ui/` | Pantallas y componentes Compose. Sin lógica de red; reciben estado y callbacks. |
| Estado / orquestación | `data/SyncthingRepository.kt` | Long-polling de eventos, mapeo DTO → modelos UI, mutaciones de config, bitácora de actividad. Expone `StateFlow`. |
| Lógica pura | `data/ConfigJson.kt`, `data/PendingFolderPaths.kt`, `data/PerformancePrefs.kt`, `data/GuiCredentials.kt`, `data/activity/` | Funciones sin dependencias Android, cubiertas por tests unitarios. |
| Cliente REST | `data/SyncthingApi.kt` | Un método por endpoint. Devuelve `Result<T>` o `Boolean`; nunca lanza. |
| Ciclo de vida | `service/` | Foreground service, ejecución del binario, notificaciones, receivers, permisos. |

## Decisiones clave

- **Repositorio único** (`SyncthingApp.instance.repository`). Cada instancia lanza sus propios bucles de long-polling; tener una sola evita peticiones duplicadas y permite que la UI y las acciones de notificación compartan estado (p. ej. la bitácora de actividad).
- **Sin ViewModels**: el estado se eleva a `MainActivity` (`MainAppContainer`) y baja por parámetros. Los nombres "HomeViewModel/FoldersViewModel" del TODO se implementaron con este patrón. Si la app crece, migrar a ViewModels por pantalla sin tocar el repositorio.
- **Estado de servicio global**: `SyncthingService` expone `serviceState`, `activePort`, `systemStatus` y `lastErrorMessage` como `StateFlow` estáticos. El repositorio reacciona a `ACTIVE` arrancando sus bucles y los cancela en cualquier otro estado.
- **Escrituras de configuración con `PATCH`**: ver [REST_API.md](REST_API.md#put-vs-patch). Es un invariante del proyecto.
- **Preferencias** en `SharedPreferences("neosyncthing_prefs")`. El daemon guarda su propia config en `files/syncthing/config.xml`; la app solo la modifica vía REST.

## Flujo de datos

```mermaid
sequenceDiagram
    participant S as SyncthingService
    participant R as SyncthingRepository
    participant C as Core (REST)
    participant U as UI

    S->>R: serviceState = ACTIVE
    R->>C: GET config/status/pending/completion (refreshAll)
    R-->>U: StateFlows (folders, devices, stats…)
    R->>C: ensureGuiCredentials() (PATCH /rest/config/gui si no hay usuario)
    R->>R: applyPerformancePrefs() (PATCH solo si difiere)
    loop Long-polling (timeout 25 s)
        R->>C: GET /rest/events?since=N
        C-->>R: eventos
        R->>R: ActivityLog.merge (si registro en vivo)
        R->>C: refetch selectivo (config o conexiones)
    end
    loop Cada 4 s
        R->>C: GET /rest/system/connections (velocidad)
    end
    U->>R: acción (pausar, aceptar invitación…)
    R->>C: PATCH/POST/DELETE
    R->>R: refreshAll()
```

Bucles activos mientras el motor está `ACTIVE`:

| Bucle | Endpoint | Frecuencia | Propósito |
| :--- | :--- | :--- | :--- |
| Eventos generales | `/rest/events` | long-poll 25 s | Cambios de estado, conexiones, invitaciones, `ItemStarted/Finished`. |
| Eventos de disco | `/rest/events/disk` | long-poll 25 s, solo con registro en vivo | `LocalChangeDetected` (cambios salientes). |
| Velocidad | `/rest/system/connections` | 4 s | Delta de bytes → ↓/↑ por segundo. |
| Salud | `/rest/system/status` (en el servicio) | 5 s | 3 fallos seguidos → `ERROR`. |

## Navegación

`MainActivity` es la única Activity (`singleTask`). `MainAppContainer` decide qué mostrar:

1. `OnboardingScreen` si `onboarding_completed == false`.
2. Pantallas completas superpuestas: `ActivityScreen`, `PermissionsScreen` (con `BackHandler`).
3. `Scaffold` con barra inferior de 4 pestañas (`SyncFlowTab`): Inicio, Carpetas, Dispositivos, Ajustes.

Entradas externas: extra `extra_tab` desde notificaciones y deep links de emparejamiento (`syncthing://pair`, `neosyncthing://pair`, `https://zer0sh.github.io/neosyncthing-android/pair`) gestionados en `handleIntent`.

El paquete `ui/` agrupa las pantallas principales (`HomeScreen`, `FoldersScreen`, `DevicesScreen`, `SettingsScreen`, `ActivityScreen`, `PermissionsScreen`, `OnboardingScreen`), diálogos y componentes reutilizables en Material 3.
