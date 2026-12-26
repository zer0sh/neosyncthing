# Guia de Diseno UI/UX: NeoSyncthing para Android (Material Design 3 & Material You)

## 1. Fundamentos y Filosofia de Diseno
* **Claridad operativa**: El usuario debe entender en menos de 2 segundos si sus archivos estan sincronizados, transfiriendose o detenidos.
* **Respeto a las pautas de Android**: Adopcion estricta de Material Design 3 (M3) y Material You (colores dinamicos extraidos del fondo de pantalla en Android 12+), tema OLED negro puro y presets propios con modo claro y oscuro.
* **Control tecnico simplificado**: Mantener la potencia y descentralizacion de protocolos tipo Syncthing sin abrumar con cadenas hash largas ni rutas tecnicas innecesarias en primer plano.

---

## 2. Sistema de Diseno y Motor de Temas

### 2.1 Presets de Tema Disponibles
Todos los esquemas usan los roles completos de Material 3 (incluidos `surfaceContainer*`). Salvo OLED, cada tema tiene variante clara y oscura y sigue el modo del sistema.

| Tema | Enum (`AppTheme`) | Modo | Primario (oscuro / claro) | Caracter |
| :--- | :--- | :--- | :--- | :--- |
| **Material You** (predeterminado) | `DYNAMIC` | Sistema | Del fondo de pantalla | Monet en Android 12+. En versiones anteriores cae al esquema **Pixel** (azul de sistema). |
| **OLED negro** | `AMOLED` | Siempre oscuro | `#A6C8FF` | Negro absoluto `#000000`; azules claros de Android puro; elevacion con neutros tono 4/6/10/14. |
| **Terracota** | `TERRACOTTA` | Sistema | `#FFB59A` / `#9A4522` | Arcilla y cobre; terciario arena. |
| **Lavanda** | `LAVENDER` | Sistema | `#CBBEFF` / `#615597` | Violeta suave; terciario rosa empolvado. |
| **Salvia** | `SAGE` | Sistema | `#B6CDA8` / `#4F6445` | Verde grisaceo de baja croma; terciario azul pizarra. |
| **Grafito** | `GRAPHITE` | Sistema | `#FFB95D` / `#855400` | Neutros sin croma; el ambar es el unico acento (acciones). |

El nombre de constante `AMOLED` se conserva porque es el valor persistido; temas retirados (Indigo, Emerald, Cyan) vuelven a Material You al leer la preferencia.

### 2.2 Generacion de Esquemas
- Los esquemas viven en `ui/theme/ColorSchemes.kt` y **no se editan a mano**: los genera `scripts/generate_themes.py` con Material Color Utilities (paletas tonales HCT, variante `TONAL_SPOT`, contraste estandar).
- Cada tema fija (hue, chroma) por paleta: primaria, secundaria, terciaria, neutra y neutra variante. Para un tema nuevo se anade una entrada en `THEMES`, se ejecuta el script y se mapea en `AppTheme.colorScheme()`.
- El script falla si algun par rol/on-rol queda por debajo de WCAG AA (4.5:1 texto, 3:1 primario/outline sobre superficie).
- `AppTheme.colorScheme()` y `AppTheme.previewColors()` (en `Theme.kt`) son la unica fuente para aplicar un tema y pintar sus muestras en los selectores.

### 2.3 Colores Semanticos de Estado
Fijos por significado en todos los temas, con variante clara y oscura (`LocalSyncStateColors`, elegida por la luminancia de `surface`):

| Estado | Token | Oscuro | Claro |
| :--- | :--- | :--- | :--- |
| Sincronizado / En linea | `SyncStateGreen` | `#56D364` | `#116329` |
| Sincronizando / Activo | `SyncStateBlue` | `#79C0FF` | `#0550AE` |
| Pausado / Advertencia | `SyncStateAmber` | `#E3B341` | `#7D4E00` |
| Error | `SyncStateRed` | `#FF8E87` | `#A40E26` |
| Desconectado / Neutro | `SyncStateGray` | `#A5ADB7` | `#4E5761` |

Todos alcanzan 4.5:1 sobre `surface`, `surfaceContainerHigh/Highest` y sobre su propio tinte al 12-15 % en cada esquema. Los alias `SyncTextPrimary/Secondary/Tertiary` y `SyncSurfaceVariant` resuelven a `onSurface`, `onSurfaceVariant`, `outline` y `surfaceContainerHigh`.

### 2.4 Barras del Sistema
`MainActivity` reconfigura `enableEdgeToEdge` segun el tema efectivo (`AppTheme.isDark`), de modo que OLED mantiene iconos claros aunque el sistema este en modo claro. `values-night/themes.xml` usa una ventana base negra para evitar el destello blanco al abrir.

---

## 3. Especificacion de Pantallas

### 3.1 Pantalla 1: Resumen Global (Home)
* **Objetivo**: Panel de control operativo general; evita duplicar listas extensas.
* **Top App Bar**:
  * Titulo "NeoSyncthing", selector rapido de temas (icono paleta), boton de refresco y ajustes.
* **Card de Estado Global (Hero)**:
  * Anillo de progreso / barra de sincronizacion activa.
  * Tasa de transferencia actual (ej. `2.4 MB/s subida | 850 KB/s bajada`).
  * Boton directo de accion: "Pausar todo" / "Reanudar todo".
* **Seccion "Mis Carpetas"**:
  * Resumen compacto de las carpetas sincronizadas con estado porcentual y dispositivos vinculados.
* **Seccion "Dispositivos Conectados"**:
  * Tarjetas compactas mostrando dispositivos conectados, estado en linea y boton rapido de anadir.

### 3.2 Pantalla 2: Mis Carpetas (Folders)
* **Top App Bar**: Titulo "Mis Carpetas", boton de busqueda y boton pill `+` para mapear nueva carpeta.
* **Estructura de Tarjeta de Carpeta**:
  * **Cabecera**: Icono de carpeta en contenedor redondeado + Nombre descriptivo (ej. "Documentos de Trabajo") + Menu contextual (`⋮`).
  * **Subtexto tecnico**: Ruta local truncada (`/storage/emulated/0/...`) en estilo monospaced tenue.
  * **Cuerpo de estado**:
    * Barra de progreso horizontal si esta en transferencia activa.
    * Indicador de texto con icono de estado: "Sincronizado" (check verde), "Sincronizando", "Pausado" o "Solo envio".
  * **Footer de tarjeta**:
    * Dispositivos compartidos (etiqueta: "Compartido con: X dispositivos").
    * Tamano total en disco (ej. `4.2 GB`).

### 3.3 Pantalla 3: Dispositivos (Network Peers)
* **Top App Bar**: Titulo "Dispositivos", boton pill `+` para vincular y menu contextual.
* **Tarjeta destacada de "Este Dispositivo"**:
  * Nombre del equipo local, badge identificador "Este dispositivo", estado en linea, IP local y timestamp de sincronizacion.
* **Lista de Nodos Vinculados**:
  * Icono descriptivo segun tipo (Laptop, Servidor/NAS, Movil, Tablet) en contenedor cuadrado con esquinas redondeadas.
  * Nombre del dispositivo + Badge "En linea" / "No conectado".
  * Metricas: IP local o publica, porcentaje si esta transfiriendo, ultima sincronizacion y conteo de carpetas compartidas.

### 3.4 Pantalla 4: Ajustes (Settings)
* **Estructura**: tarjetas desplegables por categoria (transparencia y permisos, identidad, apariencia, reglas de sincronizacion, red del motor, perfiles de rendimiento, carpetas ignoradas, motor Syncthing).

### 3.5 Pantalla completa: Actividad
* **Acceso**: menu `⋮` de Inicio.
* **Top App Bar**: titulo "Actividad", volver y limpiar.
* **Filtros**: chips con contador (Todo, Completados, En curso, Errores, Conflictos).
* **Registro**: icono por direccion/estado (↓ recibido, ↑ cambio local, ⚠ conflicto, error), nombre, carpeta, tiempo relativo, accion y tamano.
* **Estado desactivado**: tarjeta ambar para activar el "Registro de transferencias en vivo".

---

## 4. Navegacion e Interaccion
* **Bottom Navigation Bar (M3)** con 4 destinos fijos:
  1. `Inicio` (Dashboard global y rendimiento).
  2. `Carpetas` (Gestion de directorios locales/remotos).
  3. `Dispositivos` (Nodos P2P y descubrimientos en red local).
  4. `Ajustes` (Permisos, reglas, red del motor, rendimiento y diagnostico).
* La bitacora de transferencias vive en la pantalla **Actividad** (menu `⋮` de Inicio).
* **Feedback Haptico y visual**:
  * Indicador de pildora activa (pill indicator) en el icono seleccionado de la barra inferior.
  * Tarjetas oscuras elevadas con contornos suaves sobre fondo OLED profundo.
