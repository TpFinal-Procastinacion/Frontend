# Feature Specification: Modo Focus

**Feature Branch**: `003-modo-focus`

**Created**: 2026-10-01

**Status**: Draft

**Depends on**: `001-base-launcher` (HomeScreen, navegación, tema), `002-uso-y-limites` (reutiliza el mecanismo de bloqueo por límite y su prioridad)

**Input**: User description: "Subdivisión del launcher de control de uso: selección de apps, duración, horarios y prioridad frente a límites para el Modo Focus."

## Alcance de esta subdivisión

Tercera de 5 especificaciones derivadas de "Launcher de Control de Uso para Adolescentes". Depende de `001-base-launcher` (base de HomeScreen/tema) y de `002-uso-y-limites`, ya que el Modo Focus **reutiliza el mismo mecanismo de bloqueo de apps** definido allí (una app bloqueada lo está por límite, por Focus, o por ambos) y su resolución de prioridad se define en términos del `LimiteApp` de `002`.

**Incluye**: configuración del Modo Focus (selección de apps, duración manual, horarios programados), activación manual y programada, bloqueo mientras está activo, prioridad frente a límites por app y `ModoFocusConfigScreen` para seleccionar apps/duración y gestionar horarios. El frame de Figma `ModoFocusConfigScreen` fue aprobado el 2026-10-06.

**No incluye**: el mecanismo de medición de uso ni el deslizador de límites (→ `002-uso-y-limites`, ya implementados y reutilizados aquí), `CalendarioScreen` (→ `004`, explícitamente sin relación con Modo Focus), `AmigosScreen` (→ `005`).

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Activar Modo Focus (Priority: P2)

Como adolescente, quiero elegir qué apps bloquea el Modo Focus, activarlo manualmente por una duración elegida o programarlo por horario, para concentrarme sin distracciones durante un período definido por mí.

**Why this priority**: Complementa los límites diarios (`002-uso-y-limites`) con un mecanismo de bloqueo temporal más estricto, pero el producto ya aporta valor central con solo límites y visibilidad de uso.

**Independent Test**: Puede probarse de forma independiente configurando una lista fake de apps elegibles (reutilizando `AppInstalada` de `001-base-launcher`), activando el Modo Focus con una duración corta simulada, e intentando abrir (simuladamente) una app bloqueada para verificar que se muestra el tiempo restante y que el bloqueo termina solo al cumplirse el tiempo. Requiere que `002-uso-y-limites` esté al menos especificada (su contrato de `LimiteApp` y `EstadoBloqueo`) para probar la combinación de ambos mecanismos, aunque puede probarse de forma aislada con un fake de límites "siempre permitido".

**Acceptance Scenarios**:

1. **Given** el adolescente abre la configuración de Modo Focus, **When** selecciona qué apps quiere bloquear, **Then** esa selección se guarda como la lista de apps del Modo Focus.
2. **Given** el Modo Focus está configurado, **When** el adolescente lo activa manualmente eligiendo una duración, **Then** las apps elegidas quedan bloqueadas por esa duración.
3. **Given** el adolescente programó un horario para el Modo Focus, **When** llega ese horario, **Then** el Modo Focus se activa automáticamente con las apps configuradas.
4. **Given** el Modo Focus está activo, **When** el adolescente intenta abrir una app bloqueada, **Then** el sistema muestra cuánto tiempo falta para que termine el Modo Focus.
5. **Given** el Modo Focus está activo, **When** transcurre el tiempo configurado, **Then** el bloqueo termina automáticamente sin acción del usuario.
6. **Given** una app está bloqueada tanto por el Modo Focus como por haber alcanzado su límite diario (definido en `002-uso-y-limites`), **When** el adolescente intenta abrirla, **Then** el sistema aplica la prioridad que el propio usuario configuró entre ambos mecanismos.

---

### Edge Cases

- ¿Qué pasa si una app está bloqueada tanto por el Modo Focus como por haber superado su límite diario, y termina el Modo Focus mientras el límite sigue superado? La app permanece bloqueada por el límite diario (mecanismo de `002-uso-y-limites`) hasta el reinicio de medianoche o el uso de minutos de emergencia.
- ¿Qué pasa si el adolescente intenta abrir una app de emergencias, teléfono o ajustes del sistema estando bloqueada por Modo Focus? Esas apps nunca se bloquean, sin excepción (regla base de `001-base-launcher`).
- ¿Qué pasa si el adolescente activa el Modo Focus manualmente mientras ya hay uno programado por horario? El Modo Focus activo manualmente tiene prioridad; al terminar, el programado por horario puede activarse normalmente si corresponde.

## Requirements *(mandatory)*

### Functional Requirements

**Modo Focus**

- **FR-020**: El sistema MUST permitir al usuario elegir qué apps bloquea el Modo Focus (sobre el universo de `AppInstalada` definido en `001-base-launcher`).
- **FR-021**: El sistema MUST permitir activar el Modo Focus manualmente eligiendo una duración.
- **FR-022**: El sistema MUST permitir programar horarios recurrentes de activación automática del Modo Focus.
- **FR-023**: Mientras el Modo Focus esté activo, el sistema MUST bloquear únicamente las apps elegidas por el usuario para ese modo.
- **FR-024**: El Modo Focus MUST terminar únicamente al cumplirse el tiempo configurado (manual o programado), no antes.
- **FR-025**: Al intentar abrir una app bloqueada por el Modo Focus, el sistema MUST mostrar cuánto tiempo falta para que termine.
- **FR-026**: Cuando una app está bloqueada simultáneamente por el Modo Focus y por haber alcanzado su límite diario (`LimiteApp` de `002-uso-y-limites`), el sistema MUST aplicar la prioridad que el usuario haya configurado entre ambos mecanismos.
- **FR-027**: El Modo Focus MUST ser independiente del calendario del dispositivo (no se activa ni desactiva en función de eventos del calendario de `004-calendario`).

**Estados de pantalla**

- **FR-041c**: La pantalla de configuración de Modo Focus MUST contemplar los estados: cargando, con datos, error y sin permiso, según corresponda.

### Key Entities

- **ModoFocusConfig**: Representa la configuración del Modo Focus; incluye la lista de apps bloqueadas (referencias a `AppInstalada`), duración manual, horarios programados y la prioridad elegida frente a los límites por app (referencia a `LimiteApp` de `002-uso-y-limites`).
- **SesionModoFocus**: Representa una activación concreta del Modo Focus en curso, con su hora de inicio y hora de fin.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-002b**: El Modo Focus se aplica con una precisión de ±1 minuto respecto a la duración configurada.
- **SC-005b**: Ninguna app de emergencias, teléfono o ajustes del sistema queda bloqueada por el Modo Focus en ningún escenario de prueba.

## Assumptions

- Mientras no se resuelva una preferencia explícita del usuario, se asume que el Modo Focus tiene prioridad por defecto (bloqueo más estricto) si el usuario no eligió explícitamente una prioridad frente a los límites de `002-uso-y-limites`, por ser la opción más conservadora para el objetivo de reducción de uso.

## Screen Contracts *(descriptive only — no implementation)*

### `ModoFocusConfigScreen`

Frame de Figma aprobado el 2026-10-06. La pantalla se abre desde `AjustesScreen`.

- **ModoFocusConfigUiState** (inmutable), con sus variantes:
  - *Cargando*: configuración actual del Modo Focus aún no disponible.
  - *ConDatos*: lista de apps instaladas (de `001-base-launcher`) con su estado de selección para el Modo Focus, duración manual elegida, horarios programados, prioridad elegida frente a límites por app (de `002-uso-y-limites`).
  - *Vacío*: no aplica (siempre hay apps instaladas para elegir).
  - *Error*: no se pudo cargar o guardar la configuración.
  - *SinPermiso*: no aplica directamente.
- **Acciones de usuario**: alternar la selección de una app para el Modo Focus; elegir una duración manual; agregar/editar/eliminar un horario programado; elegir la prioridad frente a límites por app; activar el Modo Focus manualmente.
- **ModoFocusViewModel (interfaz pública descriptiva)**: exponer el `ModoFocusConfigUiState` observable; recibir la acción de alternar una app; recibir la acción de fijar duración; recibir la acción de gestionar horarios; recibir la acción de fijar prioridad; recibir la acción de activar manualmente.

## Dependencias con otras subdivisiones

- Requiere de `001-base-launcher`: `AppInstalada`, tema de tokens, estructura de navegación.
- Requiere de `002-uso-y-limites`: el contrato de `LimiteApp` y el concepto de `EstadoBloqueo` por límite, para poder combinar ambos mecanismos de bloqueo y resolver la prioridad (FR-026).
- No es prerrequisito de `004-calendario` ni de `005-amigos-ranking` (el spec original aclara explícitamente que el Modo Focus no se relaciona con el calendario).
