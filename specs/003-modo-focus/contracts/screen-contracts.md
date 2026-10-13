# Screen Contracts: Modo Focus

Contrato frontend-backend aprobado por ambos desarrolladores el 2026-10-06. Los estados son inmutables y se exponen por LiveData; las pantallas Compose consumen UiState y emiten acciones.

## ModoFocusConfigScreen

El frame aprobado usa exactamente el nombre `ModoFocusConfigScreen`; la pantalla se abre desde `AjustesScreen`.

### `ModoFocusConfigUiState`

| Variante | Contenido / comportamiento |
|---|---|
| `Loading` | Cargando configuración y catálogo elegible. |
| `Data` | `ModoFocusConfig`, apps con selección, duraciones manuales disponibles, horarios y sesión Focus activa si existe. |
| `Error` | Error explícito de lectura/guardado y disponibilidad de reintento cuando corresponda. |

`Empty` no aplica si hay apps elegibles; `MissingPermission` no aplica directamente. Si backend identifica una capacidad sensible necesaria, la especificación y este contrato deben actualizarse antes de mostrar un estado/permisos nuevo.

### `ModoFocusViewModel`

- Expone `LiveData<ModoFocusConfigUiState>`.
- Recibe `alternarSeleccionApp(packageName)`.
- Recibe `seleccionarDuracionManual(minutes)`.
- Recibe `agregarHorario(daysOfWeek, startTime, durationMinutes)`, `editarHorario(scheduleId, ...)` y `eliminarHorario(scheduleId)`.
- Recibe `seleccionarPrioridad(PrioridadFocus)`.
- Recibe `activarManualmente(durationMinutes)`.
- Recibe `refrescar()` para volver a consultar configuración/sesión al reanudar.
- Publica éxito/error de las operaciones en estado; la UI no simula persistencia ni activación.

El catálogo de apps elegibles y las duraciones admitidas son autoritativos del contrato; todas las duraciones son positivas. El catálogo excluye teléfono, emergencias y ajustes del sistema. Los horarios recurrentes usan días de semana + hora local de inicio + duración en la zona local del dispositivo. Backend evalúa horarios y sesión concreta, y una activación manual tiene prioridad operativa sobre una programada concurrente. La configuración y sesión efectiva permanecen en almacenamiento local.

## Bloqueo de app compartido con `002-uso-y-limites`

`LimiteAlcanzadoScreen` se reutiliza; no se añade una segunda pantalla de bloqueo por Focus. Su estado de datos se amplía con:

- `causasBloqueo: Set<CausaBloqueoApp>` (`ModoFocus`, `LimiteDiario`, no vacío).
- `prioridadMostrada: CausaBloqueoApp`, elegida conforme a `PrioridadFocus` cuando existan ambas.
- `remainingSeconds: Long` y/o instante `endsAt` para la causa visible, provistos/actualizados por backend.
- Los datos de `LimiteAlcanzado` se mantienen para presentar la información de límite cuando esa sea la causa mostrada.

### Resolución acordada

- Si solo aplica Focus, presentar Focus y el tiempo restante Focus.
- Si solo aplica el límite, preservar la presentación existente de `002`.
- Si aplican ambas, ambas causas permanecen vigentes; la prioridad guardada determina el motivo y tiempo restante destacados.
- Al expirar una causa, backend vuelve a emitir el estado con la causa restante; por ejemplo, un límite diario aún excedido mantiene el bloqueo al terminar Focus.
- Abrir teléfono, emergencias o ajustes del sistema nunca se bloquea por Focus.

Ambos desarrolladores aprobaron el 2026-10-06 esta extensión y su compatibilidad con el contrato de `002`. La navegación de eventos de bloqueo sigue la ruta local ya definida por `002`; UI no llama directamente a servicios Android.

## Pruebas del contrato

1. Configuración fake carga en `Loading` y termina en `Data` o `Error`.
2. Cada acción de selección, duración, horario, prioridad y activación produce el estado/resultado correcto; un error no parece éxito.
3. Rechazar selección no elegible de apps protegidas; verificar además que la pantalla no ofrece esas apps en el catálogo.
4. Simular horario recurrente con reloj fake, sesión corta, expiración y prioridad manual sobre horario; no depender del reloj real.
5. Presentar solo Focus, solo límite y ambas causas; verificar que prioridad solo cambia causa/tiempo mostrados y que la causa restante persiste.
6. Integrar navegación a la pantalla compartida y validar semántica, strings, escalado y accesibilidad.
