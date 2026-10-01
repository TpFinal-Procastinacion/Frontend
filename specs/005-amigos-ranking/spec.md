# Feature Specification: Amigos y Ranking

**Feature Branch**: `005-amigos-ranking`

**Created**: 2026-10-01

**Status**: Draft

**Depends on**: `001-base-launcher` (navegación, tema, permiso de internet, flujo de "Borrar mis datos" local)

**Input**: User description: "Subdivisión del launcher de control de uso: AmigosScreen, Firebase, autenticación, borrado en la nube."

## Alcance de esta subdivisión

Quinta y última de 5 especificaciones derivadas de "Launcher de Control de Uso para Adolescentes". Depende de `001-base-launcher` para la pestaña "Amigos" de la navegación inferior, el permiso de acceso a internet (gestionado por `PermisosScreen`) y el flujo local de "Borrar mis datos" (con el que esta subdivisión se integra para el borrado remoto). Dos de las tres métricas del filtro de ranking consumen datos producidos por otras subdivisiones: "menor tiempo de uso" lee agregados de `002-uso-y-limites`, y "tareas completadas" lee agregados de `004-calendario`. Esta subdivisión puede desarrollarse y entregarse en último lugar sin bloquear al resto (Priority P3 del spec original), ya que esas dependencias son solo de lectura de agregados ya definidos, no de UI.

**Incluye**: `AmigosScreen` completa (podio, recompensa del día, filtro de métrica, clasificación), alta e identificación de amigos vía link/código de grupo, modelo de datos y reglas de seguridad de Firebase (Cloud Firestore + Authentication anónima), y la parte en la nube de "Borrar mis datos".

**No incluye**: el cálculo de las métricas en sí (tiempo de uso → `002`, tareas completadas → `004`); esta subdivisión solo consume esos agregados y los sincroniza con Firebase.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Comparar mi progreso con amigos (Priority: P3)

Como adolescente, quiero ver en AmigosScreen un podio, una recompensa del día y mi posición en la clasificación junto a mis amigos, para sentirme motivado a mantener mis hábitos de uso de forma social.

**Why this priority**: Aporta un incentivo social adicional, pero el producto funciona como herramienta de autocontrol individual sin esta función (`001`-`004` ya entregan valor completo en solitario).

**Independent Test**: Puede probarse con un fake del repositorio de ranking que entregue datos de ejemplo (podio, recompensa, lista de posiciones) para los estados con datos, vacío, error y sin conexión, verificando que AmigosScreen los renderiza correctamente sin conexión real a Firebase. Los valores de las 3 métricas pueden simularse con el fake sin necesidad de que `002-uso-y-limites` ni `004-calendario` estén implementadas; la integración real de esos agregados se valida en la fase de integración de esta subdivisión.

**Acceptance Scenarios**:

1. **Given** existen datos de ranking disponibles, **When** el adolescente abre AmigosScreen, **Then** ve un podio, la recompensa del día y la clasificación completa con la posición de cada persona.
2. **Given** el dispositivo no tiene conexión a internet, **When** el adolescente abre AmigosScreen, **Then** ve el estado "sin conexión" en vez de datos desactualizados o un error genérico.
3. **Given** el adolescente aún no tiene amigos agregados, **When** abre AmigosScreen, **Then** ve el estado vacío correspondiente.

---

### User Story 2 - Borrar mis datos también en la nube (Priority: P3)

Como adolescente, quiero que al borrar mis datos también desaparezca mi presencia en el ranking de mis amigos, para tener control total sobre mi privacidad.

**Why this priority**: Completa el flujo de "Borrar mis datos" iniciado en `001-base-launcher`; sin esta parte, el borrado sería parcial y dejaría rastro en Firebase, violando el principio de privacidad del proyecto.

**Independent Test**: Puede probarse ejecutando "Borrar mis datos" (UI de `001-base-launcher`) contra un fake de Firebase, verificando que el documento de miembro del usuario se elimina de cada grupo al que pertenecía.

**Acceptance Scenarios**:

1. **Given** el adolescente toca "Borrar mis datos" y confirma, **When** el borrado se ejecuta, **Then** se elimina su historial, límites, horarios y configuración local (parte ya cubierta en `001-base-launcher`), junto con sus datos propios almacenados en Firebase.
2. **Given** el borrado se completó, **When** un amigo del adolescente abre su propio AmigosScreen, **Then** ya no ve al adolescente en la clasificación.

---

### Edge Cases

- ¿Qué pasa si no hay conexión a internet y el adolescente nunca pudo cargar el ranking por primera vez? AmigosScreen muestra el estado "sin conexión", distinto del estado vacío (sin amigos) y del estado de error.
- ¿Qué pasa si `002-uso-y-limites` o `004-calendario` todavía no están implementadas al momento de entregar esta subdivisión? El filtro de métrica debe seguir mostrando las 3 opciones, pero las métricas sin fuente de datos real pueden mostrarse con valor 0 o "no disponible" hasta que la subdivisión correspondiente esté integrada; esto no debe bloquear la entrega de esta subdivisión.

## Clarifications

### Session 2026-10-01 (heredada de la especificación original antes de la subdivisión)

- Q: ¿Cómo se agregan e identifican los amigos en el ranking de AmigosScreen? → A: Mediante link de invitación o código de grupo (sin cuentas con usuario/contraseña ni búsqueda pública de nombres de usuario).
- Q: ¿Qué mide exactamente la clasificación del ranking en AmigosScreen y qué es la "Recompensa del día"? → A: El ranking ofrece un filtro para variar la métrica mostrada (no una sola métrica fija). "Recompensa del día" sigue sin definirse del todo y se trata como pendiente de diseño.
- Q: ¿Qué opciones concretas debe incluir el filtro de métrica del ranking en AmigosScreen? → A: Tres opciones: menor tiempo de uso, mayor cantidad de tareas completadas (del calendario), y racha de días cumpliendo los propios límites.

## Requirements *(mandatory)*

### Functional Requirements

**Amigos (AmigosScreen)**

- **FR-033**: AmigosScreen MUST mostrar un podio, una recompensa del día y la clasificación completa con la posición de cada persona.
- **FR-033a**: AmigosScreen MUST ofrecer un filtro con tres opciones de métrica de clasificación, seleccionable por el usuario: (1) menor tiempo total de uso (fuente: `002-uso-y-limites`), (2) mayor cantidad de tareas completadas en el calendario (fuente: `004-calendario`), (3) racha de días consecutivos cumpliendo los propios límites configurados (fuente: `002-uso-y-limites`). La definición final del texto/diseño de "Recompensa del día" queda pendiente de una iteración de diseño posterior.
- **FR-034**: Los datos de clasificación MUST almacenarse en un servicio en línea (Firebase), limitados a los valores agregados estrictamente necesarios para calcular y mostrar las tres métricas del filtro de ranking (tiempo total agregado del día, conteo de tareas completadas, racha de días), sin detalle de uso por app.
- **FR-035**: El sistema MUST permitir agregar amigos al ranking mediante un link de invitación o un código de grupo, sin requerir la creación de una cuenta con usuario y contraseña ni exponer un directorio de nombres de usuario públicamente buscable.
- **FR-036**: El detalle de uso por app de un usuario MUST permanecer solo en su dispositivo y no MUST enviarse a Firebase ni a ningún servidor externo; solo el tiempo total agregado del día, el conteo de tareas completadas y la racha de cumplimiento de límites se envían a Firebase para el ranking.

**Borrado de datos (parte en la nube)**

- **FR-038b**: Al confirmar "Borrar mis datos" (flujo de UI definido en `001-base-launcher`), el sistema MUST eliminar también los datos propios del usuario almacenados en Firebase (su documento de miembro en cada grupo de amigos al que pertenece).

**Estados de pantalla**

- **FR-042**: AmigosScreen MUST contemplar los estados: cargando, con datos, vacío, error y sin conexión (en lugar de "sin permiso", ya que el único permiso relevante —internet— no tiene un flujo de concesión explícita por parte del usuario).

### Key Entities

- **PerfilAmigo**: Representa a otro adolescente en el ranking; incluye su identificador de instalación anónimo y alias visible.
- **EntradaRanking**: Representa la posición y valor de un usuario (propio o amigo) en la clasificación almacenada en Firebase, calculado según la métrica de filtro seleccionada.
- **GrupoAmigos**: Representa un grupo de amigos con su código/link de invitación y lista de miembros.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-AMI-01**: El 100% de los documentos escritos en Firebase para el ranking contienen únicamente los 3 agregados definidos (tiempo total, tareas completadas, racha), nunca detalle de uso por app.
- **SC-AMI-02**: Tras confirmar "Borrar mis datos", el usuario desaparece de la clasificación visible por sus amigos en menos de 1 minuto (tiempo de sincronización razonable de Firebase).

## Assumptions

- Al borrar "mis datos", la presencia del usuario en el ranking de sus amigos se elimina junto con el resto de sus datos en Firebase.
- Mientras `002-uso-y-limites` y/o `004-calendario` no estén integradas, las métricas correspondientes pueden mostrarse como "no disponible" sin bloquear la entrega de esta subdivisión.

## Screen Contracts *(descriptive only — no implementation)*

### AmigosScreen

- **AmigosUiState** (inmutable), con sus variantes:
  - *Cargando*: datos de ranking aún no disponibles.
  - *ConDatos*: podio, recompensa del día, métrica de filtro seleccionada actualmente, lista de métricas de filtro disponibles, lista completa de clasificación con posición de cada persona según la métrica seleccionada.
  - *Vacío*: el usuario no tiene amigos agregados al ranking.
  - *Error*: ocurrió un problema al obtener los datos de ranking (con conexión presente).
  - *SinConexion*: no hay conexión a internet disponible para obtener el ranking.
- **Acciones de usuario**: solicitar actualización del ranking; seleccionar la métrica de filtro a mostrar; generar un link de invitación o código de grupo propio para compartir; ingresar un link de invitación o código de grupo recibido para unirse a un grupo de amigos.
- **AmigosViewModel (interfaz pública descriptiva)**: exponer el `AmigosUiState` observable; recibir la acción de refrescar el ranking; recibir la acción de cambiar la métrica de filtro seleccionada; recibir la acción de generar un link/código de invitación propio; recibir la acción de unirse mediante un link/código recibido.

### Esquema de Firebase (descrito en prosa, detalle técnico diferido a la fase de planificación de esta subdivisión)

- Colección de grupos de amigos, cada uno con un código/link de invitación único.
- Subcolección de miembros por grupo, cada uno identificado por un id de instalación anónimo (Firebase Authentication anónima), con los 3 agregados de métrica y su alias visible.
- Reglas de seguridad: un usuario solo puede escribir su propio documento de miembro y solo puede leer los documentos de miembros de grupos a los que pertenece.

## Dependencias con otras subdivisiones

- Requiere de `001-base-launcher`: navegación (pestaña Amigos), permiso de internet, flujo de UI de "Borrar mis datos" (FR-038a) con el que se integra para el borrado remoto (FR-038b).
- Requiere de `002-uso-y-limites` (solo lectura de agregados): métrica "menor tiempo de uso" y "racha de días cumpliendo límites".
- Requiere de `004-calendario` (solo lectura de agregados): métrica "tareas completadas".
- No depende de `003-modo-focus`.
- Puede entregarse en último lugar (Priority P3) sin bloquear ninguna otra subdivisión, ya que ninguna otra depende de `005-amigos-ranking`.
