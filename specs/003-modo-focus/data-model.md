# Data Model: Modo Focus

Los tipos describen el contrato de dominio/presentación y no fijan una tecnología de persistencia. La configuración y los datos de sesión permanecen en el dispositivo. La UI solo presenta los datos suministrados por ViewModel/backend.

## AppInstalada seleccionable para Focus

Referencia una aplicación del catálogo definido por `001-base-launcher`.

| Campo | Tipo conceptual | Validación / significado |
|---|---|---|
| `packageName` | String | Clave estable no vacía; identidad de la app seleccionada. |
| `displayName` | String | Nombre legible localizado. |
| `icon` | Descriptor/recurso de icono | Dato de presentación ya disponible; no se usa como identidad. |
| `selected` | Boolean | Si el usuario incluyó la app en la configuración Focus. |

**Elegibilidad**: el catálogo presentado para selección excluye teléfono, emergencias y ajustes del sistema. El backend no debe aplicar Focus a esas apps aun si recibe una selección inválida.

## DuracionFocus

Opción seleccionable para una activación manual o programada.

| Campo | Tipo conceptual | Validación / significado |
|---|---|---|
| `minutes` | Int | Duración positiva; se provee como opción disponible por el contrato. |

La lista de valores permitidos es autoritativa desde el contrato y debe ser no vacía cuando se permita activar Focus. No se codifica un rango no definido por la especificación.

## HorarioFocus

Regla recurrente de inicio local.

| Campo | Tipo conceptual | Validación / significado |
|---|---|---|
| `id` | String/UUID | Identidad estable para editar o eliminar. |
| `daysOfWeek` | Set\<DayOfWeek\> | Al menos un día de la semana. |
| `startTime` | LocalTime | Hora local del dispositivo a la que inicia la sesión. |
| `durationMinutes` | Int | Mayor que cero; duración que determina el fin, incluso si cruza medianoche. |
| `enabled` | Boolean | Si el horario participa en futuras activaciones. |

El cálculo de ocurrencias y la conversión de hora local a una sesión concreta son responsabilidad backend; la UI presenta el próximo estado que reciba sin recalcularlo.

## PrioridadFocus

Enum con `Focus` y `LimiteDiario`. El valor inicial es `Focus` según la asunción de la especificación. La prioridad resuelve qué motivo y tiempo restante se muestra si coinciden causas; no suspende la aplicación independiente de la otra causa.

## ModoFocusConfig

Configuración editable del Modo Focus.

| Campo | Tipo conceptual | Validación / significado |
|---|---|---|
| `selectedPackageNames` | Set\<String\> | Referencias únicas a apps elegibles de `AppInstalada`. |
| `manualDurationMinutes` | Int | Debe ser una de las opciones disponibles. |
| `availableManualDurationsMinutes` | List\<Int\> | Opciones positivas provistas por el contrato; no vacía cuando Focus puede activarse manualmente. |
| `schedules` | List\<HorarioFocus\> | Horarios con IDs únicos y duración/días válidos. |
| `priority` | `PrioridadFocus` | Preferencia frente a límite diario. |

**Relaciones**: cada app seleccionada identifica una `AppInstalada`; cada sesión activa puede provenir de activación manual o de un `HorarioFocus`. La pantalla no persiste esta entidad por su cuenta.

## SesionModoFocus

Representa una activación concreta ya resuelta por el backend.

| Campo | Tipo conceptual | Validación / significado |
|---|---|---|
| `startedAt` | Instant | Instante de inicio inclusivo. |
| `endsAt` | Instant | Instante posterior al inicio; fin autoritativo de la sesión. |
| `source` | `Manual` o `Scheduled(scheduleId)` | Origen de la sesión. Una activación manual tiene prioridad operativa sobre una programada concurrente según la especificación. |
| `remainingSeconds` | Long | Valor no negativo preparado/actualizado por backend para la UI. |

Al terminar una sesión Focus no se elimina ni se cambia un límite diario aún vigente.

## Causas de bloqueo y estado de pantalla

`CausasBloqueoApp` es un conjunto tipado de `ModoFocus` y `LimiteDiario`, no vacío mientras la pantalla compartida representa una app bloqueada. `prioridadMostrada` elige una causa presente y `remainingSeconds` corresponde a esa causa. Cuando solo queda una causa, esta se presenta independientemente de la prioridad guardada.

`ModoFocusConfigUiState`:

- `Loading`: carga inicial de configuración.
- `Data(config, apps, activeSession?)`: configuración, catálogo elegible y sesión efectiva opcional.
- `Error(message, retryable)`: fallo explícito de carga o guardado con recuperación según operación.

`Empty` no aplica mientras existan apps elegibles para seleccionar. `MissingPermission` no aplica directamente según el contrato de la especificación.

## Invariantes y transiciones

- Cambiar selección, duración, horario o prioridad emite una acción; no muta estado de UI por cuenta propia.
- No se activa manualmente Focus sin apps seleccionadas o sin una duración disponible válida; el error vuelve como estado visible, no como éxito falso.
- Crear/editar/eliminar horarios y guardar configuración solo se confirman cuando el repositorio/backend devuelve éxito.
- Una sesión finaliza en `endsAt`; la UI consume el estado actualizado y no prolonga ni termina el bloqueo.
- Si coinciden causas, ambas siguen vigentes; al expirar una, la restante puede mantener la app bloqueada.
- Apps protegidas por la regla de exclusión nunca pasan a ser bloqueables por Focus.
