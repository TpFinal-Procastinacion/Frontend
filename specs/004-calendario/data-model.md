# Data Model: Calendario

Este modelo describe la identidad y el estado de presentación de las tareas leídas del calendario de Android. Calendar Provider es fuente de solo lectura de eventos; el estado de completado es propiedad local de la app.

## TareaCalendario

Representa un evento del calendario mostrado como tarea en un día seleccionado.

| Campo | Tipo conceptual | Validación / significado |
|---|---|---|
| `calendarId` | Long | ID del calendario proveedor al que pertenece el evento; parte de la clave local. |
| `eventId` | Long | ID del evento en Calendar Provider; debe ser válido y sirve para distinguir eventos con el mismo título u horario. |
| `title` | String | Título proporcionado por el evento; usar el fallback localizado definido por UI si está vacío. No se modifica. |
| `startTime` | Instant | Inicio del evento; conservar el instante del proveedor y presentar en la zona horaria local. |
| `endTime` | Instant | Fin del evento; no anterior a `startTime`. |
| `allDay` | Boolean | Distingue evento de día completo para su presentación localizada sin inventar horario. |
| `isCompleted` | Boolean | Valor leído del almacenamiento Room local; se actualiza mediante la operación de toggle del repositorio. |

**Identidad**: `IdentidadTareaCalendario(calendarId, eventId)` es la clave local compuesta. `eventId` identifica la serie recurrente; el ID no depende del título ni del horario. Eventos con el mismo horario se mantienen como filas distintas. Para un empate en `startTime`, ordenar por `calendarId` y `eventId` de forma determinista.

**Eventos recurrentes**: el registro local se asocia al evento/serie, no a una instancia individual. Marcar una ocurrencia marca la serie completa; todas las ocurrencias visibles correspondientes reflejan el mismo `isCompleted`.

**Invariantes**:

- El repositorio solo actualiza la tabla local de completados; el Calendar Provider se consulta en modo lectura.
- No se cambia título, descripción, horario, calendario ni ningún metadato del evento del sistema.
- Un fallo de Room no se convierte en `isCompleted = true` durable ni en respuesta de éxito.
- No se guardan detalles de tareas fuera del dispositivo.
- El borrado local confirmado elimina todos los registros de completado de calendario.

## CalendarioUiState

Estado inmutable consumido por `CalendarioScreen`.

| Variante | Datos / comportamiento |
|---|---|
| `Cargando` | Carga de la semana y el día seleccionado en curso. |
| `ConDatos` | Semana visible, día de hoy, día seleccionado, días con sus indicadores de tareas y lista no vacía de `TareaCalendario` del día seleccionado. |
| `Vacio` | Semana y día seleccionado disponibles; lista del día seleccionada sin tareas. |
| `Error` | Fallo al leer o actualizar; mensaje recuperable y acción de reintento. Mantiene el contexto temporal para restablecer la pantalla. |
| `SinPermiso` | Falta permiso de lectura; identifica la capacidad pendiente y ofrece navegación a PermisosScreen. No se requiere permiso de escritura. |

`ConDatos` y `Vacio` conservan la semana seleccionada y el día actual resaltado; elegir otro día consulta/presenta sus eventos sin mutar eventos del calendario.

## Acciones y transiciones

- `seleccionarDia(date)`: acepta un día de la semana visible; actualiza la selección y la lista correspondiente.
- `alternarHecha(identidad)`: cambia el valor local persistido de completado para el evento/serie usando su `IdentidadTareaCalendario`; actualiza las filas solo tras confirmar la transacción Room y expone errores como `Error`.
- `refrescar()`: vuelve a comprobar permisos y consulta el proveedor, también al reanudar la aplicación.

Transiciones esperadas: `Cargando` → `ConDatos` / `Vacio` / `SinPermiso` / `Error`; selección de día → `ConDatos` / `Vacio`; toggle exitoso → estado de datos actualizado; fallo de actualización → `Error`; permiso revocado → `SinPermiso`.

## Persistencia Room

La tabla `CalendarTaskCompletion` contiene `calendarId`, `eventId` e `isCompleted`; su clave primaria es `(calendarId, eventId)`. Un DAO ofrece lectura de estados para las identidades visibles, alternancia transaccional, borrado de todas las filas para el flujo de eliminación de datos locales y un conteo agregado de series completadas para `005-amigos-ranking`, sin exponer el detalle de tareas a esa feature. Calendar Provider no almacena este estado.
