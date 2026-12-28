# Documentación técnica de NeoSyncthing

Bienvenido a la documentación interna de **NeoSyncthing** (`net.neosyncthing.android`), cliente nativo de Syncthing para Android construido con **Jetpack Compose**, **Material Design 3** y el motor oficial **Syncthing v2** en Go.

## Mapa de documentos

| Documento | Qué cubre |
| :--- | :--- |
| [ARCHITECTURE.md](ARCHITECTURE.md) | Capas (`data/`, `service/`, `ui/`), flujo de datos reactivo (`StateFlow`) y navegación. |
| [NATIVE_ENGINE.md](NATIVE_ENGINE.md) | Ciclo de vida del binario `libsyncthingnative.so`, `SyncthingRunner`, reglas y perfiles. |
| [REST_API.md](REST_API.md) | Endpoints consumidos, long-polling `/rest/events` e invariante `PUT` vs `PATCH`. |
| [SECURITY.md](SECURITY.md) | Modelo de permisos, aislamiento de `STGUIAPIKEY`, credenciales Web UI y loopback. |
| [BUILD_AND_RELEASE.md](BUILD_AND_RELEASE.md) | Toolchain, política `minSdk 21`, `Makefile`, firma y flavors `play` / `fdroid`. |
| [I18N.md](I18N.md) | Estructura modular de `strings_*.xml` y guía para añadir idiomas. |

Guía de contribución: [CONTRIBUTING.md](https://github.com/zer0sh/neosyncthing/blob/main/CONTRIBUTING.md).
