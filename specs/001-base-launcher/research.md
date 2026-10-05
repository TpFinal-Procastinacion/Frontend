# Research: Launcher Base y Permisos

**Fecha**: 2026-10-02  
**Alcance**: Decisiones técnicas para Android 10+ (API 29), de acuerdo con `spec.md` y la constitución.

## Decisiones

### Sistema visual y extracción de Figma

- **Fuente**: `Figma.png`, export raster de las pantallas Home, Uso, Amigos, Ajustes y Calendario, proporcionado para esta tarea. Se muestrearon los colores directamente del PNG; el fondo oscuro exterior del tablero no es parte de la UI.
- **Decisión**: centralizar colores muestreados y tokens Compose compartidos en `app/src/main/java/com/launcher/antiadiccion/ui/theme/LauncherTokens.kt`. Paleta identificada: lienzo `#F8F5EE`, superficie de tarjeta `#F1EEE8`, superficie agrupadora `#D9D9D9`, superficie elevada `#C4C4C4`, navegación `#6A6A6A`, texto `#2E2E2C`, acento azul grisáceo `#5D768C`/`#405F7A` y contenedor de acento `#E8F8FD`. Tipografía usa la familia sans-serif del sistema Android; la escala Material 3 queda expuesta por el tema. Espaciado en pasos de 4 dp, radios de 8/16/24 dp y elevaciones de 2/4/8 dp como aproximación consistente con la densidad/raster del export.
- **Rationale**: la imagen permite medir la paleta visual común a las pantallas, pero no contiene metadatos de Figma sobre nombres de estilos, unidades, familia/tamaños tipográficos ni elevaciones. Los valores métricos se fijan explícitamente como aproximaciones implementables y centralizadas, no como mediciones exactas del archivo fuente.
- **Alternativas consideradas**: usar el fondo oscuro del tablero como fondo de app (descartado: pertenece al canvas del export); definir valores directamente en cada pantalla (viola el principio VI); declarar métricas como extraídas exactamente de Figma (el PNG no conserva esa información).

### Aplicación HOME y launcher predeterminado

- **Decisión**: declarar una actividad exportada como candidata a HOME con `ACTION_MAIN`, `CATEGORY_HOME` y `CATEGORY_DEFAULT`. En API 29+, consultar `RoleManager` para disponibilidad/estado de `ROLE_HOME` y, cuando proceda, solicitar el rol con `createRequestRoleIntent`; la selección siempre requiere acción del usuario.
- **Rationale**: el sistema operativo controla la selección del launcher; el resultado puede cancelarse o no concederse y debe representarse en la UI.
- **Alternativas consideradas**: asumir que instalar la app la hace predeterminada (no válido); mantener una pantalla de inicio sin integración HOME (no cumple FR-001).
- **Detalle de plataforma**: cualquier componente con intent filter debe declarar `android:exported` explícitamente al apuntar a API 31+.

### Catálogo y apertura de apps

- **Decisión**: usar `LauncherApps.getActivityList()` como fuente de actividades iniciables y `LauncherApps.startMainActivity()` para lanzarlas. Registrar `LauncherApps.Callback` para cambios de paquetes (incluyendo perfiles administrados visibles) y actualizar también al reanudar Home. Consultas, transformación del catálogo y carga de íconos ocurren fuera del hilo principal.
- **Rationale**: refleja altas/bajas sin reiniciar el proceso y mantiene la UI receptiva.
- **Alternativas consideradas**: catálogo estático o actualización solo al reiniciar (no cumple FR-005); bloquear apps localmente en esta subdivisión (la política pertenece a `002`/`003`).
- **Visibilidad de paquetes**: desde Android 11/API 30, el filtrado aplica a apps que apuntan a API 30+; cuando sea necesario declarar `<queries>` de forma acotada para `ACTION_MAIN` + `CATEGORY_LAUNCHER`. Evitar `QUERY_ALL_PACKAGES` salvo que no haya alternativa viable y su uso esté permitido por distribución.

### Permisos y capacidades

- **Decisión**: distinguir permisos runtime, accesos especiales, roles del sistema y permisos normales de manifest, en vez de modelarlos como un único diálogo. Antes de cada flujo, presentar explicación propia; luego abrir el diálogo o pantalla de Settings correspondiente y reevaluar el estado al regresar. Usage Access usa `Settings.ACTION_USAGE_ACCESS_SETTINGS`; overlay usa `Settings.ACTION_MANAGE_OVERLAY_PERMISSION`; ambos son accesos especiales. `POST_NOTIFICATIONS` es runtime desde API 33. Calendario read/write puede pedirse como runtime cuando la subdivisión que lo consuma implemente acceso directo al provider; si solo se necesita mostrar/crear un evento, evaluar intents de calendario para evitar acceso a datos.
- **Rationale**: Usage Access y overlay se conceden en Settings, el acceso a calendario y las notificaciones dependen de permisos runtime/API, el rol HOME se selecciona con el sistema y `INTERNET` es normal/no revocable por el usuario. Un estado unificado oculta diferencias reales de comportamiento.
- **Alternativas consideradas**: tratar todos como permisos runtime solicitables de la misma forma (no funciona para capacidades especiales ni roles); bloquear Home al faltar alguno (contradice FR-007).
- **Compatibilidad**: la pantalla mostrará los permisos de subdivisiones futuras con indicación de función no disponible cuando corresponda; la app no dependerá de ellos para enumerar o abrir aplicaciones. `INTERNET` se explica como permiso normal de instalación, sin simular concesión/revocación runtime.

### Arquitectura de UI y datos

- **Decisión**: Kotlin con Jetpack Compose para UI y tema compartido; ViewModels publican UiState inmutable mediante LiveData y consumen acciones; repositorios/adaptadores encapsulan DataStore y APIs Android. La versión se fija al crear el scaffold Gradle porque todavía no existe módulo Android en el repositorio.
- **Rationale**: Compose es el marco especificado para el tema y los contratos; Kotlin es el lenguaje del ecosistema Compose. DataStore cubre preferencias locales persistentes. Esta decisión no crea backend ni implica cambiar el rol Java de backend descrito en la constitución.
- **Alternativas consideradas**: UI con acceso directo a PackageManager/DataStore (viola separación); persistencia remota o SDK de analítica (viola privacidad).

### Borrado local

- **Decisión**: modelar la confirmación como acción explícita y delegar el borrado a un único punto de acceso local que limpia todas las categorías locales cubiertas por la especificación; cancelación no muta el almacenamiento. La coordinación con Firebase queda fuera de este plan y se integra solo con `005`.
- **Rationale**: el borrado debe cubrir datos producidos por features integradas aun cuando esta pantalla se haya implementado antes; el fake permite validar sin acoplar la UI a almacenes concretos.
- **Alternativas consideradas**: borrar solo preferencias visibles (dejaría historial/límites/horarios); incluir sincronización remota en este slice (fuera de alcance y contrario al diseño incremental).

## Riesgos y decisiones de integración

- El repositorio no incluye proyecto Android, configuración Gradle ni frame/exports de Figma. La creación del módulo y la aprobación de tokens son precondiciones de implementación, no razones para inventar versiones o valores visuales en estos documentos.
- `AjustesScreen` se comparte con `002-uso-y-limites`; el contrato combinado debe acordarse antes de construir la UI final.
- El permiso para `INTERNET` se presenta como información de uso, no como permiso que el usuario pueda conceder/revocar desde un diálogo runtime.
- Los permisos de notificaciones, calendario y acceso de uso deben describir estados no disponibles en la versión actual sin aparentar que la función ya está implementada.

## Referencias

- La especificación de esta feature: [spec.md](./spec.md).
- Principios y restricciones del proyecto: [constitution.md](../../.specify/memory/constitution.md).
- Android [`Intent`/HOME](https://developer.android.com/reference/android/content/Intent#CATEGORY_HOME), [`RoleManager`](https://developer.android.com/reference/android/app/role/RoleManager) e [intent filters](https://developer.android.com/guide/topics/manifest/intent-filter-element).
- [`LauncherApps`](https://developer.android.com/reference/android/content/pm/LauncherApps) y [`LauncherApps.Callback`](https://developer.android.com/reference/android/content/pm/LauncherApps.Callback).
- [Visibilidad de paquetes](https://developer.android.com/training/package-visibility) y [declaración de visibilidad](https://developer.android.com/training/package-visibility/declaring).
- [`UsageStatsManager`](https://developer.android.com/reference/android/app/usage/UsageStatsManager), [permisos especiales](https://developer.android.com/training/permissions/requesting-special), [Calendar Provider](https://developer.android.com/identity/providers/calendar-provider), [permiso de notificaciones](https://developer.android.com/develop/ui/compose/notifications/notification-permission) y [resumen de permisos](https://developer.android.com/guide/topics/permissions/overview).
