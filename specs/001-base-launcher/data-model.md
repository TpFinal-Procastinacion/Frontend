# Data Model: Launcher Base y Permisos

Los tipos siguientes describen el contrato del dominio y de presentación, no una decisión de esquema de base de datos. Toda información de uso/preferencias permanece local.

## AppInstalada

Representa un destino de aplicación que Android informa como instalable/iniciable.

| Campo | Tipo conceptual | Validación / significado |
|---|---|---|
| `packageName` | String | Identificador no vacío del paquete; clave estable y acción de apertura. |
| `displayName` | String | Nombre legible obtenido del sistema; puede variar por idioma. |
| `icon` | referencia de recurso/descriptor de ícono | Se resuelve desde el sistema fuera del hilo principal; no persistir como dato de uso personal. |
| `isSocial` | Boolean | Marcado de categoría social cuando la fuente disponible lo determina; no es condición para iniciar la app. |
| `launchable` | Boolean | Solo destinos con actividad lanzable aparecen como accesos de apertura. |

**Relaciones**: una aplicación puede aparecer en `HomeUiState.socialApps` y/o `HomeUiState.apps`; no duplicar la identidad lógica por nombre.  
**Ciclo de vida**: catálogo de solo lectura reconstruido desde Android; actualizar ante instalación/desinstalación y al reanudar.

## EstadoPermiso

Representa un permiso, rol o acceso especial y su función dependiente. El nombre se conserva como contrato aunque el dominio lo modele con subtipos de capacidad.

| Campo | Tipo conceptual | Validación / significado |
|---|---|---|
| `id` | enum `CapabilityId` | Identifica de forma estable la capacidad del sistema. |
| `purpose` | StringResource | Explicación previa en español y lenguaje claro. |
| `dependentFeatures` | colección de `FeatureId` | Funciones que se deshabilitan cuando falta la capacidad; no incluye abrir apps por defecto. |
| `status` | enum `CapabilityStatus` | `granted`, `denied`, `revoked`, `notAvailableInThisVersion` o `error`. |
| `kind` | enum `CapabilityKind` | `runtimePermission`, `specialAccess`, `systemRole` o `normalManifestPermission`. |
| `grantAction` | acción del sistema opcional | Flujo de solicitud o Settings apropiado para el tipo; ausente si es información-only/no aplica. |

**Capacidades en alcance de catálogo**: acceso a estadísticas de uso, superposición, lectura y escritura de calendario, notificaciones, internet y rol launcher predeterminado. Leer/escribir calendario puede representarse como dos IDs para reflejar concesiones independientes. `INTERNET` no debe presentarse como autorización runtime revocable; puede ser un elemento informativo. Capacidades consumidas en futuras subdivisiones pueden marcarse no disponibles.

**Invariantes**:

- Un permiso ausente deshabilita solo sus funciones dependientes.
- Ningún estado de permiso bloquea el catálogo y lanzamiento de apps de HomeScreen.
- La pantalla reevalúa el estado tras volver de Settings o de un diálogo de sistema.

## PreferenciasUsuario

Configuración general persistida solo en el dispositivo.

| Campo | Tipo conceptual | Validación / significado |
|---|---|---|
| `notificationsEnabled` | Boolean | Preferencia del usuario; no garantiza concesión del permiso de notificaciones. |
| `remindersEnabled` | Boolean | Preferencia de recordatorios; el comportamiento puede estar indisponible hasta su feature dependiente. |
| `themeMode` | enum `ThemeMode` | `light` o `dark`, correspondiente a la preferencia claro/oscuro definida en esta subdivisión. |

**Persistencia**: almacenamiento local (propuesto: DataStore); valores observables como UiState. La preferencia y el permiso del sistema son estados separados.

## DatosLocalesUsuario

Unidad lógica de borrado confirmable, que agrupa los datos locales presentes ahora o añadidos por features dependientes.

| Categoría | Alcance |
|---|---|
| Historial | Registros de uso almacenados en el dispositivo. |
| Límites | Configuración de límites de uso por app. |
| Horarios | Configuración local de horarios. |
| Configuración | Preferencias generales y configuración local de la app. |

**Transiciones**: `intacto` → (solicitar borrado) `pendienteConfirmación` → (cancelar) `intacto` o (confirmar) `borrando` → `borrado`/`error`. La cancelación no altera datos. Un error de limpieza se expone claramente, no se representa como éxito. No incluye borrar datos remotos; cualquier coordinación con Firebase pertenece a `005-amigos-ranking`.

## Tipos de presentación

- `HomeUiState`: variantes `Cargando`, `ConDatos` (saludo, avisos, accesos sociales y apps), `Vacío` (sin avisos), `Error` y `SinPermiso` para la función dependiente concreta.
- `PermisosUiState`: variantes `Cargando`, `ConDatos` (permisos, propósitos y estado), `Error`; `Vacío`/`SinPermiso` no aplican según el contrato de la especificación.
- `AjustesUiState`: variantes `Cargando`, `ConDatos` (preferencias, estado de borrado, `appsEjemplo`, `verMasAppsExpandido` y `appsRestantes`) y `Error`. `AppConLimite` contiene paquete, nombre visible y minutos de límite diario; `002` define el comportamiento del deslizador. Las actualizaciones de preferencias/borrado deben preservar los campos de límites.
- Destino de navegación: Home, Uso, Amigos, Ajustes y Calendario. Los destinos aún no implementados muestran un estado explicativo, no una pantalla en blanco ni un crash.
