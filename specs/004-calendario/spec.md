# Feature Specification: Calendario

**Feature Branch**: `004-calendario`

**Created**: 2026-10-01

**Status**: Draft

**Depends on**: `001-base-launcher` (botón de navegación en HomeScreen, tema, PermisosScreen)

**Input**: User description: "Subdivisión del launcher de control de uso: CalendarioScreen, selección de día, marcar tarea como hecha."

## Alcance de esta subdivisión

Cuarta de 5 especificaciones derivadas de "Launcher de Control de Uso para Adolescentes". Depende de `001-base-launcher` para el botón de navegación en `HomeScreen`, el permiso de lectura de calendario gestionado por `PermisosScreen` y el flujo de borrado de datos locales. No depende de `002-uso-y-limites` ni de `003-modo-focus` (el spec original aclara explícitamente que el Modo Focus no tiene relación con el calendario).

**Incluye**: `CalendarioScreen` completa — semana con día actual resaltado, lista "Tareas de hoy", selección de otro día, marcar tarea como hecha y persistir ese estado localmente en la app.

**No incluye**: creación o edición de eventos del calendario, escritura de metadatos en Calendar Provider, Modo Focus (`003`) ni ranking (`005`, aunque la métrica "tareas completadas" del ranking en `005-amigos-ranking` consume un conteo agregado producido aquí).

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Organizar mi día con el calendario del teléfono (Priority: P2)

Como adolescente, quiero ver desde el launcher las tareas de hoy (y de otros días) leídas de mi calendario de Android, y marcarlas como hechas, para organizar mi tiempo sin salir del launcher.

**Why this priority**: Aporta valor de organización personal relacionado al objetivo de uso consciente del tiempo, pero es independiente de la reducción de redes sociales en sí (`002`/`003`).

**Independent Test**: Puede probarse con un fake del repositorio de calendario que entregue tareas de ejemplo para varios días (incluyendo un día vacío), navegando `CalendarioScreen` desde `HomeScreen` (provista por `001-base-launcher`), seleccionando días y marcando tareas como hechas, verificando que el estado se refleja en la UI sin tocar el calendario real de Android. No requiere que `002`, `003` ni `005` estén implementadas.

**Acceptance Scenarios**:

1. **Given** el adolescente está en HomeScreen, **When** toca el botón arriba a la derecha, **Then** navega a CalendarioScreen.
2. **Given** CalendarioScreen está abierta, **When** se carga, **Then** muestra la semana actual con el día de hoy resaltado y la lista "Tareas de hoy" con sus horarios.
3. **Given** el adolescente selecciona otro día de la semana, **When** confirma la selección, **Then** ve las tareas correspondientes a ese día.
4. **Given** una tarea aparece en la lista, **When** el adolescente toca el círculo a su derecha, **Then** la tarea se marca como hecha y ese estado queda guardado localmente en la app, sin modificar el evento del calendario de Android.
5. **Given** un día no tiene tareas, **When** el adolescente lo selecciona, **Then** CalendarioScreen muestra el estado vacío correspondiente.

---

### Edge Cases

- ¿Qué pasa si se revoca el permiso de calendario mientras CalendarioScreen está abierta? La pantalla pasa a su estado "sin permiso", mostrando el aviso y el acceso directo para reconceder el permiso, sin cerrar la app.
- ¿Qué pasa si dos tareas del calendario tienen el mismo horario? Ambas se listan en "Tareas de hoy" ordenadas de forma estable (por ejemplo, por orden de creación), sin fusionarse.

## Clarifications

### Session 2026-10-01 (heredada y supersedida por la aclaración de 2026-10-08)

- Q: ¿Cómo se representa el estado "hecha" de una tarea en el calendario nativo de Android, dado que los eventos no tienen un campo estándar de completado? → A: Mediante una extended property propia del evento (metadato interno de Android Calendar Provider, invisible en otras apps de calendario).

### Session 2026-10-08

- Q: ¿Dónde se debe persistir el estado "hecha" si las extended properties no son privadas frente a otras apps con `READ_CALENDAR` y su escritura puede marcar un evento para sincronización? → A: En almacenamiento local de la app como fuente de verdad; no escribir el estado en el evento del sistema.
- Q: ¿Cómo se aplica el estado a eventos recurrentes? → A: A toda la serie del evento; todas sus ocurrencias comparten el completado local.

La decisión de 2026-10-08 sustituye la respuesta anterior sobre extended properties.

## Requirements *(mandatory)*

### Functional Requirements

**Calendario (CalendarioScreen)**

- **FR-028**: CalendarioScreen MUST mostrar la semana con el día actual resaltado.
- **FR-029**: CalendarioScreen MUST mostrar la lista "Tareas de hoy" con sus horarios, leída del calendario del sistema Android.
- **FR-030**: CalendarioScreen MUST permitir seleccionar otro día de la semana y ver sus tareas correspondientes.
- **FR-031**: CalendarioScreen MUST permitir marcar una tarea como hecha mediante el círculo a su derecha, y ese estado MUST quedar guardado en almacenamiento local de la app, sin modificar el evento ni sus metadatos en el calendario del sistema Android.
- **FR-032**: El sistema MUST únicamente leer eventos del calendario y actualizar localmente su estado de "hecha"; crear o editar eventos del calendario está fuera de alcance y CalendarioScreen MUST NOT solicitar permiso de escritura de calendario.
- **FR-033**: El estado local de tareas completadas MUST eliminarse cuando el usuario confirma el borrado de datos locales de la app.

**Estados de pantalla**

- **FR-041d**: CalendarioScreen MUST contemplar los estados: cargando, con datos, vacío, error y sin permiso.

### Key Entities

- **TareaCalendario**: Representa un evento del calendario de Android relevante para "Tareas de hoy"; incluye título, horario, día y estado de hecha/no hecha. Consumida por `005-amigos-ranking` para la métrica "tareas completadas" del ranking (lectura de solo el conteo agregado, no el detalle).

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-CAL-01**: Marcar una tarea como hecha se refleja en la UI de CalendarioScreen en menos de 1 segundo tras el toque.
- **SC-CAL-02**: El estado "hecha" persiste correctamente tras cerrar y reabrir la app, verificado contra el almacenamiento local de la app; el evento y sus metadatos en Calendar Provider permanecen sin cambios.

## Assumptions

- La lectura del calendario requiere permiso de lectura. El estado de completado se conserva solo en almacenamiento local de la app; no se escribe una propiedad extendida ni se modifica el evento.
- La identidad local del completado es la del evento/serie del Calendar Provider. Todas las ocurrencias del mismo evento recurrente comparten ese estado. El estado local se incluye en el borrado de datos locales confirmado por el usuario.

## Screen Contracts *(descriptive only — no implementation)*

### CalendarioScreen

- **CalendarioUiState** (inmutable), con sus variantes:
  - *Cargando*: tareas del día aún no disponibles.
  - *ConDatos*: semana con el día actual resaltado, día seleccionado, lista de tareas del día seleccionado con horario y estado de hecha/no hecha.
  - *Vacío*: el día seleccionado no tiene tareas.
  - *Error*: no se pudieron leer los eventos del calendario.
  - *SinPermiso*: no está concedido el permiso de lectura de calendario (gestionado por `PermisosScreen` de `001-base-launcher`).
- **Acciones de usuario**: seleccionar un día de la semana; marcar/desmarcar una tarea como hecha.
- **CalendarioViewModel (interfaz pública descriptiva)**: exponer el `CalendarioUiState` observable; recibir la acción de seleccionar un día; recibir la acción de alternar el estado de hecha de una tarea.

## Dependencias con otras subdivisiones

- Requiere de `001-base-launcher`: botón de navegación en `HomeScreen`, permiso de lectura de calendario gestionado por `PermisosScreen`, tema de tokens y borrado de datos locales.
- `005-amigos-ranking` depende de esta subdivisión para la métrica "tareas completadas" del filtro de ranking (lee el conteo agregado producido aquí, nunca el detalle de cada tarea).
- No depende de `002-uso-y-limites` ni de `003-modo-focus`.
