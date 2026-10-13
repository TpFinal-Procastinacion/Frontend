# Data Model: Uso y Límites por App

Este documento especifica los datos que el frontend presenta y los contratos locales entre UI/ViewModels/backend. No define almacenamiento, consultas de uso ni reglas de enforcement; esos detalles pertenecen al backend. Todo dato de uso permanece local conforme a la constitución.

## LimiteDiario

Valor semántico de un límite para una app. No usar valores centinela en minutos.

| Variante | Campos | Significado |
|---|---|---|
| `Bloqueada` | — | No permite tiempo adicional según la regla aplicada por backend. |
| `Limitada` | `minutos: Int` | Límite diario informado en minutos; el backend valida el valor permitido. |
| `SinLimite` | — | No hay un límite diario configurado. |

**Integración**: `001-base-launcher` ya modela `AppConLimite.dailyLimitMinutes`. Para soportar correctamente los tres estados que define esta especificación, frontend/backend deben acordar el tipo discriminado anterior (o un contrato equivalente explícito) antes de conectar el control real. El frontend no determina máximo, granularidad ni valor de emergencia.

**Contrato aprobado (2026-10-05)**: el control emite una posición normalizada `Float` en `[0.0, 1.0]`, con extremos `Bloqueada` y `SinLimite`; backend asigna el valor en minutos para posiciones intermedias y devuelve el modo/etiqueta autoritativo. El cambio se confirma al soltar el control.

## UsoApp

Resumen para una app instalada en un día local.

| Campo | Tipo conceptual | Validación / significado |
|---|---|---|
| `app` | `AppInstalada` | Identidad estable por `packageName`; nombre visible viene del catálogo local. |
| `minutosUsados` | entero no negativo | Tiempo informado por backend para el día consultado. |
| `limite` | `LimiteDiario?` | `null` cuando la app no tiene límite; permite distinguirla de bloqueada. |
| `porcentajeConsumido` | número no negativo | Valor de presentación calculado por backend; puede exceder 100 si hubo exceso/emergencia. La UI limita solo la representación gráfica, no el dato textual. |

**Relaciones**: un `UsoApp` corresponde a una app y una fecha; puede aparecer en UsoScreen si hay límite o si el backend incluye la fila en sus resultados.

## ResumenUsoDiario

| Campo | Tipo conceptual | Validación / significado |
|---|---|---|
| `fechaLocal` | fecha | Día que representa la zona horaria local del dispositivo. |
| `minutosTotales` | entero no negativo | Agregado del día; backend es responsable del cálculo. |

**Uso en pantalla**: `UsoUiState.Data` incluye el total de hoy, variación respecto a ayer y exactamente siete puntos ordenados cronológicamente para el gráfico. Los puntos faltantes (por ejemplo, días sin actividad) llegan como cero, no se sintetizan durante composición.

## AvisoUso

| Campo | Tipo conceptual | Validación / significado |
|---|---|---|
| `id` | identificador estable | Clave para renderizar/dismissal en la tarjeta existente de Home. |
| `packageName` | String | Paquete de la app relacionada. |
| `displayName` | String | Nombre legible del catálogo local. |
| `tipo` | enum | Aviso de proximidad o de límite alcanzado. |
| `mensaje` | texto localizado o recurso | Redacción breve, neutral y no culpabilizante. |

El momento y la frecuencia del aviso los decide backend; la UI solo presenta avisos vigentes y emite interacción.

**Límite de presentación**: UsoScreen es de consulta; no contiene un slider ni acción para cambiar límites. Los controles están en Ajustes.

## LimiteAlcanzado

Datos de presentación asociados a la app que superó el límite.

| Campo | Tipo conceptual | Validación / significado |
|---|---|---|
| `app` | `AppInstalada` | App afectada. |
| `minutosUsados` | entero no negativo | Tiempo que backend reporta para el día. |
| `porcentajeConsumido` | número finito no negativo | Porcentaje que envía backend para la barra; puede superar 100. UI limita solo la fracción gráfica y presenta el valor recibido. |
| `mensaje` | recurso/texto localizado | Mensaje de acompañamiento no punitivo. |
| `alternativas` | lista de `AppInstalada` o identificadores presentables | Acciones alternativas que backend ofrece; puede estar vacía. |
| `emergenciaDisponible` | Boolean | Disponibilidad decidida por backend; no se recalcula en UI. |
| `emergenciaConfirmacionPendiente` | Boolean | Indica que el usuario solicitó confirmar la acción. |
| `resultadoEmergencia` | estado opcional | Resultado de la confirmación: concedida o error explícito. |

## Estados de presentación

- `UsoUiState`: `Loading`, `Data`, `Empty`, `Error` y `MissingPermission`.
- `LimiteAlcanzadoUiState`: `Loading`, `Data` y `Error`. `Empty` y `MissingPermission` no aplican directamente.
- `AjustesUiState.Data`: preserva preferencias y borrado de `001`; añade la lista inicial de apps, el estado de expansión y el resto de apps. Cada fila incluye su modo semántico, posición/etiqueta de presentación y datos disponibles.

Los estados son inmutables. Los errores deben mostrarse y ofrecer reintento cuando sea posible; nunca convertirse en un estado de éxito vacío.

## Evento de navegación a límite alcanzado

El backend comunica el `packageName` y estado del bloqueo. La UI obtiene/carga `LimiteAlcanzadoUiState` para esa app, incluyendo el porcentaje consumido para la barra, y abre `LimiteAlcanzadoScreen` como pantalla normal de la app, no como contenido de la ventana overlay del motor de bloqueo.
