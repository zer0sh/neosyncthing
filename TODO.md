# Plan de Implementacion Funcional: NeoSyncthing para Android (TODO.md)

Este documento define la hoja de ruta y el desglose modular por caracteristicas funcionales para conectar el motor nativo de Syncthing con la interfaz de usuario Material Design 3 y Material You de NeoSyncthing.

---

## Estado Global del Proyecto

- [x] **Arquitectura y Core Nativo**: Binarios de Syncthing compilados para 4 arquitecturas (`arm64-v8a`, `armeabi-v7a`, `x86_64`, `x86`).
- [x] **Sistema de Compilacion**: Makefile centralizado con comandos de compilacion, empaquetado y despliegue por ADB.
- [x] **Diseno y UI Base**: Componentes Material Design 3 AMOLED y navegacion fija de 4 pestañas completada.
- [ ] **Funcionalidad y Reactividad**: Conexion del servicio en segundo plano, cliente REST y ViewModels en curso.

---

## Caracteristicas y Fases de Implementacion

### Fase 1: Ciclo de Vida del Demonio y Servicio en Segundo Plano (Core & Lifecycle)
*Objetivo: Lograr que el motor nativo de Syncthing arranque de forma limpia, extraiga su configuracion y se mantenga ejecutandose como Foreground Service respetando el ciclo de vida de Android.*

- [x] **1.1 Permisos de Sistema y Almacenamiento**:
  - Implementar flujo de solicitud de permisos en tiempo de ejecucion (`POST_NOTIFICATIONS` en Android 13+ y gestion de almacenamiento).
  - Gestionar solicitud de exencion de optimizacion de bateria (`REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`).
- [x] **1.2 Inicializacion del Demonio y Extraccion de API Key**:
  - Verificar generacion de `config.xml` y certificados TLS al primer arranque.
  - Invocacion CLI nativa Syncthing v2.x (`serve`, `--home`, `--gui-address`, `--gui-apikey`).
  - Clave API persistente en SharedPreferences para autenticacion inmediata.
- [x] **1.3 Foreground Service y Notificacion M3**:
  - Notificacion persistente de bajo consumo con estado en vivo ("Sincronizando...", "En espera").
  - Botones de accion directa en la notificacion: "Pausar" / "Detener".
  - Manejo de reinicio automatico del servicio tras el arranque del sistema (`BootReceiver`).

---

### Fase 2: Repositorio Central y Cliente REST Reactivo (Data & State Management)
*Objetivo: Disponer de una capa de datos desacoplada que consulte la API REST local de Syncthing y exponga flujos de estado (StateFlow) a toda la interfaz.*

- [x] **2.1 Ampliacion de Endpoints en SyncthingApi**:
  - Estado y salud del nodo: `/rest/system/status`, `/rest/system/ping`, `/rest/system/version`.
  - Configuracion de carpetas y dispositivos: `GET /rest/system/config`, `PUT /rest/system/config`.
  - Conexiones y ancho de banda: `/rest/system/connections`.
  - Porcentaje de sincronizacion: `/rest/db/completion`.
  - Control de pausas globales y por elemento: `/rest/system/pause`, `/rest/system/resume`.
- [ ] **2.2 Motor de Eventos en Tiempo Real (Long-Polling)**:
  - Consumo continuo de `/rest/events` para detectar eventos de conexion, transferencia de archivos y cambios en disco sin necesidad de encuestas pesadas.
- [x] **2.3 SyncthingRepository**:
  - Repositorio unificado que orqueste llamadas API, almacenamiento local y emision reactiva de datos mediante `StateFlow`.

---

### Fase 3: Pantalla 1 - Inicio / Dashboard Dinamico (Home Feature)
*Objetivo: Conectar la pantalla principal con datos reales del demonio y permitir control operativo inmediato.*

- [x] **3.1 HomeViewModel y Binding Reactivo**:
  - Vincular `HeroStatusCard` con la velocidad real de subida/bajada y el estado de salud del daemon.
  - Implementar accion del boton "Pausar todo" / "Reanudar todo" enviando peticiones a la API REST.
- [x] **3.2 Listados Resumidos en Home**:
  - Cargar las carpetas sincronizadas y su progreso real.
  - Mostrar tarjetas compactas de dispositivos actualmente conectados con indicador verde en vivo.
- [x] **3.3 Control de Estado del Servicio**:
  - Conmutador manual para encender o apagar el motor Syncthing desde la barra superior y hero card.

---

### Fase 4: Pantalla 2 - Gestion Integral de Carpetas (Folders Feature)
*Objetivo: Permitir al usuario visualizar, pausar, anadir y configurar directorios sincronizados en el telefono.*

- [x] **4.1 FoldersViewModel**:
  - Listado dinamico de carpetas obtenidas desde `/rest/system/config` y `/rest/config/folders`.
  - Calculo de estado porcentual y tamano real consumido en disco.
  - Vistas de estado vacio (Empty State) para Home y FoldersScreen.
- [x] **4.2 Dialogo / Pantalla para Anadir Carpeta**:
  - Selector nativo de directorio en almacenamiento interno o tarjeta SD via SAF (OpenDocumentTree).
  - Chips rapidos de sugerencia (Documents, Download, Camera, Music, Pictures).
  - Asignacion de identificador unico (`id`) y etiqueta amigable (`label`).
  - Selector de modo de sincronizacion (`sendreceive`, `sendonly`, `receiveonly`).
  - Lista de verificacion (checkboxes) para asignar dispositivos vinculados a la carpeta.
- [x] **4.3 Acciones por Carpeta**:
  - Menu contextual Material 3: Pausar/Reanudar carpeta individual, forzar escaneo en disco (`/rest/db/scan`), y desvincular carpeta con dialogo de confirmacion.
  - Limpieza automatica de lock huerfano en `SyncthingRunner` para recuperacion tras reinicio o actualizacion de app.

---

### Fase 5: Pantalla 3 - Nodos y Dispositivos P2P (Devices Feature)
*Objetivo: Permitir el descubrimiento, vinculacion y monitoreo de dispositivos remotos (PC, NAS, otros moviles).*

- [x] **5.1 DevicesViewModel**:
  - Mostrar la tarjeta de "Este Dispositivo" con el ID local real, boton de copiar al portapapeles y generacion de codigo QR para compartir con ZXing.
  - Listado de dispositivos vinculados con estado de conexion, IP remota, contador de carpetas compartidas e indicador de estado.
  - Aclaracion grafica y textual del flujo oficial de emparejamiento (uso del lector interno de Syncthing).
- [x] **5.2 Dialogo para Vincular Nuevo Dispositivo**:
  - Formulario para ingresar el Device ID (con validacion de longitud y caracteres Base32 de Syncthing).
  - Asignacion de nombre descriptivo / alias y configuracion de direcciones (dynamic).
  - Seleccion de carpetas compartidas inicialmente con el nuevo nodo.
- [x] **5.3 Acciones de Dispositivo**:
  - Pausar/Reanudar comunicacion con un dispositivo concreto.
  - Eliminar dispositivo emparejado con dialogo de confirmacion.

---

### Fase 6: Pantalla 4 - Historial y Registro de Actividad (History Feature)
*Objetivo: Presentar una bitacora clara de transferencias, conflictos y eventos del sistema.*

- [ ] **6.1 HistoryViewModel**:
  - Procesar eventos recibidos de `/rest/events` (`ItemStarted`, `ItemFinished`, `FolderSummary`).
  - Presentar la lista cronologica de archivos sincronizados con marca de tiempo, direccion (subida/bajada) y tamano.
- [ ] **6.2 Filtros y Limpieza**:
  - Filtrar por estado: completados, en curso, errores o conflictos.

---

### Fase 7: Optimizaciones de Red y Energia (Settings & Polishing)
*Objetivo: Garantizar autonomia de bateria y preparacion tecnica para Google Play.*

- [ ] **7.1 Condiciones de Red y Energia**:
  - Opcion "Solo sincronizar en redes Wi-Fi".
  - Opcion "Solo sincronizar mientras el dispositivo este conectado a la corriente".
- [ ] **7.2 Validacion con Dispositivo Real / Emulador**:
  - Verificacion de flujo completo de sincronizacion de archivos entre dos nodos.

---

### Fase 8: Internacionalizacion Completa y Rendimiento Ligero (i18n & Lightweight Performance)
*Objetivo: Soporte multilingüe profesional con fallback nativo en ingles y optimizacion de fotogramas para SoC de gama baja.*

- [x] **8.1 Arquitectura i18n con Fallback**:
  - Idioma base estandar en ingles en `values/strings.xml`.
  - Inicializacion de `values-es/strings.xml` con los 10 terminos cardinales (pestañas, estados principales y acciones globales).
  - Fallback automatico a ingles para terminos no localizados.
- [ ] **8.2 Traduccion Completa al Espanol y Multiidioma**:
  - Completar la traduccion exhaustiva de dialogos de ajustes, mensajes de error, explicaciones tecnicas y metadatos.
  - Preparar estructura para nuevos idiomas de la comunidad.
- [x] **8.3 Optimizacion Base para Dispositivos de Bajos Recursos**:
  - Anotacion `@Immutable` en modelos de interfaz para habilitar el skipping en recomposiciones de Compose.
  - Implementacion de `key` unicas en todos los `LazyColumn` (`HomeScreen`, `FoldersScreen`, `DevicesScreen`, `HistoryScreen`).
  - Reubicacion de listas estaticas de muestra fuera del ciclo composable para evitar churn de memoria y pausas de Garbage Collector.
- [ ] **8.4 Compilacion Optimizada y Perfiles de Rendimiento**:
  - Generacion de Baseline Profiles para acelerar el arranque en frio y reducir el consumo de CPU.
  - Pruebas comparativas de fluidez con R8 minification habilitado frente a builds de depuracion.

