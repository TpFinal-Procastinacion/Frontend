# Feature Specification: Uso y Límites por App

**Feature Branch**: `002-uso-y-limites`

**Created**: 2026-10-01

**Status**: Draft

**Depends on**: `001-base-launcher` (HomeScreen, navegación inferior, tema de tokens, PermisosScreen, AjustesScreen base)

**Input**: User description: "Subdivisión del launcher de control de uso: UsoScreen, límites por app con deslizador y 'Ver más apps', avisos de umbral, LimiteAlcanzadoScreen, mecanismo de emergencia."

## Alcance de esta subdivisión

Segunda de 5 especificaciones derivadas de "Launcher de Control de Uso para Adolescentes". Depende de `001-base-launcher` para: la pestaña "Uso" de la navegación inferior, el tema de tokens (componentes reutilizables como barra de progreso y deslizador), `PermisosScreen` (permiso de estadísticas de uso) y la base de `AjustesScreen` (interruptores e infraestructura de preferencias).

**Incluye**: `UsoScreen` completa, el deslizador de límite diario por app y "Ver más apps" dentro de `AjustesScreen`, los avisos de umbral, `LimiteAlcanzadoScreen`, y el mecanismo de emergencia (minutos adicionales).

**No incluye**: Modo Focus (→ `003-modo-focus`, que reutiliza el mecanismo de bloqueo aquí definido), `CalendarioScreen` (→ `004-calendario`), `AmigosScreen` (→ `005-amigos-ranking`).

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Ver mi uso de hoy y su progreso (Priority: P1)

Como adolescente, al entrar a UsoScreen quiero ver cuánto tiempo usé el teléfono hoy, cómo se compara con ayer, el uso de los últimos 7 días y cuánto consumí de mi límite en cada app, para tomar conciencia de mi uso sin sentirme juzgado.

**Why this priority**: Es el valor central del producto — sin visibilidad del uso no hay autocontrol posible. Es la base de todas las demás funciones de esta subdivisión (límites, avisos) y de `003-modo-focus`.

**Independent Test**: Puede probarse completamente mostrando UsoScreen con datos de ejemplo (fakes) para distintos escenarios de uso (bajo, cerca del límite, excedido), montada sobre `HomeScreen`/navegación de `001-base-launcher` ya existente, sin necesidad de que exista Modo Focus, calendario o ranking.

**Acceptance Scenarios**:

1. **Given** el adolescente usó el teléfono hoy, **When** abre UsoScreen, **Then** ve el tiempo total usado hoy y la diferencia respecto a ayer (más o menos minutos).
2. **Given** existen datos de uso de los últimos 7 días, **When** abre UsoScreen, **Then** ve un gráfico con el uso diario de esos 7 días.
3. **Given** una app tiene un límite diario configurado y ya consumió parte de él, **When** abre UsoScreen, **Then** ve el uso de esa app con una barra de progreso y el porcentaje del límite consumido.
4. **Given** es medianoche (00:00 hora local), **When** el sistema detecta el cambio de día, **Then** reinicia a cero todos los contadores de uso diario.

---

### User Story 2 - Fijar y respetar límites por app (Priority: P1)

Como adolescente, quiero fijar un límite diario de minutos para cada app (o bloquearla, o dejarla sin límite) y recibir avisos amables cuando me acerco o llego al límite, para poder frenar mi uso de forma autónoma.

**Why this priority**: Es el mecanismo principal de reducción de uso; sin límites configurables y aplicados, el resto de las funciones (avisos, pantalla de límite alcanzado, y el mecanismo de bloqueo que luego reutiliza `003-modo-focus`) no tienen efecto.

**Independent Test**: Puede probarse de forma independiente mostrando el deslizador de límite en `AjustesScreen` (base provista por `001-base-launcher`) con una lista de apps de ejemplo, contra un fake del backend, y verificando en UsoScreen o al intentar abrir la app simulada que el límite configurado se refleja y dispara el aviso o bloqueo correspondiente.

**Acceptance Scenarios**:

1. **Given** el adolescente está en AjustesScreen, **When** mueve el deslizador de una app al extremo inicial, **Then** la app queda marcada como bloqueada (no se puede abrir).
2. **Given** el adolescente mueve el deslizador al extremo máximo, **When** guarda el cambio, **Then** la app queda sin límite de uso.
3. **Given** el adolescente mueve el deslizador a un valor intermedio, **When** guarda el cambio, **Then** ese valor se interpreta como minutos diarios permitidos para esa app.
4. **Given** una app tiene un límite configurado, **When** el uso acumulado hoy alcanza el umbral de aviso, **Then** el sistema muestra un aviso amable indicando que se está acercando al límite.
5. **Given** una app alcanza el 100% de su límite diario, **When** el adolescente intenta abrirla, **Then** el sistema muestra `LimiteAlcanzadoScreen` con el tiempo usado, un mensaje que acompaña (sin culpa) y alternativas.
6. **Given** el adolescente está en `LimiteAlcanzadoScreen` por haber superado su límite, **When** declara una emergencia, **Then** el sistema le concede minutos adicionales de uso.
7. **Given** AjustesScreen muestra solo algunas apps de ejemplo, **When** el adolescente toca "Ver más apps", **Then** ve el resto de las apps instaladas con su propio deslizador de límite.
8. **Given** el adolescente está en HomeScreen (provista por `001-base-launcher`), **When** quiere cambiar el límite de una app, **Then** puede hacerlo en 3 toques o menos.

---

### Edge Cases

- ¿Qué pasa si el adolescente cambia la hora del sistema del teléfono? El reinicio de contadores a medianoche debe basarse en la hora local vigente en cada momento; un cambio manual de hora puede adelantar o retrasar un reinicio, lo cual se acepta como limitación conocida.
- ¿Qué pasa si no hay Modo Focus implementado aún (`003-modo-focus` no entregada)? El bloqueo por límite debe funcionar de forma completamente independiente; la combinación con Modo Focus se especifica en `003`.
- ¿Qué pasa si el adolescente intenta abrir una app de emergencias, teléfono o ajustes del sistema estando bloqueada por límite? Esas apps nunca se bloquean, sin excepción (regla base definida en `001-base-launcher`, aplicada aquí).
- ¿Qué pasa si el adolescente desinstala una app que tenía un límite configurado? El límite configurado para esa app deja de aplicarse y desaparece de la lista de AjustesScreen y de UsoScreen.
- ¿Qué pasa si el adolescente pide minutos de emergencia repetidamente el mismo día? Resuelto: máximo 1 vez por app por día (ver Clarifications).

## Clarifications

### Session 2026-10-01 (heredada de la especificación original antes de la subdivisión)

- Q: ¿Cómo se declara una "emergencia" para obtener minutos adicionales, y con qué tope diario? → A: Botón con confirmación simple ("¿Seguro?"); tope fijo de 10 minutos adicionales, máximo 1 vez por app por día.

### Session 2026-10-05

- Q: ¿Cómo se divide el control del deslizador entre frontend y backend? → A: El frontend emite una posición normalizada de 0.0 a 1.0 (equivalente a 0–100%); 0 representa bloqueada y 1 sin límite. El backend mapea posiciones intermedias a minutos y devuelve el modo/etiqueta para presentar. El contrato fue aprobado por frontend y backend.
- Q: ¿Dónde se editan los límites y cómo se cumple el acceso desde Home en tres toques? → A: UsoScreen es solo de consulta; los límites se editan en Ajustes, en la barra junto a cada app. Desde Home se toca Ajustes, “Ver más apps” si hace falta y se mueve la barra, en tres interacciones como máximo.
- Q: ¿Qué diseño usar para LimiteAlcanzadoScreen, que no tiene frame propio? → A: Se aprueba una tarjeta con ícono/nombre de app, tiempo de hoy, progreso y mensaje amable; alternativas en filas; botón de emergencia solo disponible cuando corresponda; confirmación que informa los 10 minutos extra y una vez al día; éxito/error según estado recibido. Usa los tokens existentes.
- Q: ¿Cómo se confirma un cambio del deslizador? → A: Al soltarlo; no requiere botón Guardar adicional.
- Q: ¿Cómo se presenta LimiteAlcanzadoScreen cuando el motor detecta un bloqueo? → A: El backend envía el paquete/estado bloqueado y la UI abre la pantalla normal de la app; el contenido Compose no se aloja en la ventana overlay.
- Q: ¿Qué datos necesita la barra de progreso de LimiteAlcanzadoScreen? → A: Backend envía el porcentaje consumido (puede superar 100%); UI limita solo el dibujo y no calcula el porcentaje.

## Requirements *(mandatory)*

### Functional Requirements

**Medición de uso (UsoScreen)**

- **FR-008**: El sistema MUST medir el tiempo de uso de cada app instalada.
- **FR-009**: UsoScreen MUST mostrar el tiempo total usado hoy y su variación respecto al mismo momento de ayer (o al total de ayer, ver Assumptions).
- **FR-010**: UsoScreen MUST mostrar un gráfico del uso diario agregado de los últimos 7 días.
- **FR-011**: UsoScreen MUST mostrar, por cada app con límite configurado, su uso actual con una barra de progreso y el porcentaje consumido del límite.
- **FR-012**: El sistema MUST reiniciar todos los contadores de uso diario a las 00:00 hora local del dispositivo.

**Límites por app (AjustesScreen — parte de deslizador)**

- **FR-013**: AjustesScreen MUST listar todas las apps instaladas, cada una con un deslizador de límite diario.
- **FR-014**: AjustesScreen MUST mostrar inicialmente un subconjunto de apps de ejemplo y MUST ofrecer una opción "Ver más apps" para acceder al resto.
- **FR-015**: El deslizador de límite MUST interpretar su extremo inicial como "app bloqueada" (no se puede abrir), su extremo máximo como "sin límite", y cualquier valor intermedio como minutos diarios permitidos.
- **FR-016**: El sistema MUST avisar al usuario cuando el uso de una app se acerca al umbral de aviso configurado y nuevamente cuando alcanza el 100% del límite.
- **FR-017**: Al intentar abrir una app que superó su límite diario, el sistema MUST mostrar LimiteAlcanzadoScreen con el tiempo usado, un mensaje que acompaña (sin culpa ni castigo) y alternativas sugeridas.
- **FR-018**: El sistema MUST permitir declarar una emergencia desde LimiteAlcanzadoScreen mediante un botón con confirmación simple ("¿Seguro?"), concediendo un máximo de 10 minutos adicionales de uso por app, limitado a 1 vez por app por día.
- **FR-019**: Cambiar el límite diario de una app desde HomeScreen MUST ser alcanzable en 3 toques o menos.

**Estados de pantalla**

- **FR-041b**: UsoScreen y LimiteAlcanzadoScreen MUST contemplar los estados: cargando, con datos, vacío, error y sin permiso, según corresponda.

### Key Entities

- **LimiteApp**: Representa la configuración de límite diario de una app; incluye la app asociada (`AppInstalada`, definida en `001-base-launcher`), el tipo (bloqueada / minutos / sin límite) y el umbral de aviso.
- **UsoDiario**: Representa el tiempo de uso acumulado de una app en un día determinado; se reinicia a medianoche.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-002**: Los límites diarios se aplican con una precisión de ±1 minuto respecto al uso real medido por el sistema operativo.
- **SC-003**: El adolescente puede cambiar el límite diario de una app desde HomeScreen en 3 toques o menos.
- **SC-007**: El reinicio de contadores diarios ocurre dentro del minuto siguiente a las 00:00 hora local en el 100% de los casos probados.
- **SC-008b**: El cálculo de estadísticas de uso no introduce caídas de fluidez perceptibles (bloqueos del hilo de interfaz) en ningún escenario de prueba.

## Assumptions

- "Variación respecto a ayer" (FR-009) se interpreta como la diferencia entre el tiempo total usado hoy (hasta el momento actual) y el tiempo total usado durante todo el día de ayer.
- El umbral de aviso (90% en el diseño de ejemplo) es configurable por el sistema con un valor por defecto razonable (90%).
- No se especifican límites por categoría de apps (solo por app individual) en esta versión; posible extensión futura, fuera de alcance.

## Screen Contracts *(descriptive only — no implementation)*

### UsoScreen

- **UsoUiState** (inmutable), con sus variantes:
  - *Cargando*: estadísticas de uso aún no disponibles.
  - *ConDatos*: tiempo total de hoy, variación respecto a ayer, serie de 7 días para el gráfico, lista de apps con su uso, límite y porcentaje consumido.
  - *Vacío*: no hay uso registrado aún en el dispositivo (ej. primer día de uso del launcher).
  - *Error*: no se pudieron obtener las estadísticas de uso.
  - *SinPermiso*: el permiso de estadísticas de uso no está concedido (permiso gestionado por `PermisosScreen` de `001-base-launcher`).
- **Acciones de usuario**: seleccionar una app del detalle para ver más información; solicitar actualización manual de las estadísticas.
- **UsoViewModel (interfaz pública descriptiva)**: exponer el `UsoUiState` observable; recibir la acción de refrescar estadísticas; recibir la acción de seleccionar una app del detalle.

### AjustesScreen *(extensión del contrato de 001-base-launcher)*

- Extiende `AjustesUiState.ConDatos` (definido en `001-base-launcher`) agregando: `appsEjemplo: List<AppConLimite>`, `verMasAppsExpandido: Boolean`, `appsRestantes: List<AppConLimite>`.
- **Acciones de usuario adicionales**: mover el deslizador de límite de una app; tocar "Ver más apps".
- **AjustesViewModel — métodos adicionales**: `onMoverDeslizador(idPaquete, posicion)`; `onExpandirVerMasApps()`.

> **Nota de integración**: el `AjustesUiState` final combina los campos definidos en `001-base-launcher` (preferencias, borrado de datos) con los definidos aquí (deslizadores, "Ver más apps"). Ambas subdivisiones deben acordar la forma final de esta clase única antes de implementar la UI (Principio II).

### LimiteAlcanzadoScreen *(sin frame de Figma aún)*

- **LimiteAlcanzadoUiState** (inmutable), con sus variantes:
  - *Cargando*: información del límite alcanzado aún no disponible.
  - *ConDatos*: app afectada, tiempo usado, mensaje que acompaña, lista de alternativas sugeridas, disponibilidad de la opción de emergencia (ej. ya usada hoy para esta app o aún disponible).
  - *Vacío*: no aplica.
  - *Error*: no se pudo determinar el estado del límite de la app.
  - *SinPermiso*: no aplica directamente.
- **Acciones de usuario**: tocar "usar emergencia" (dispara un diálogo de confirmación simple "¿Seguro?"); confirmar la emergencia (concede hasta 10 minutos adicionales, máximo 1 vez por app por día); cancelar la confirmación; cerrar la pantalla y volver a HomeScreen; abrir una alternativa sugerida.
- **LimiteAlcanzadoViewModel (interfaz pública descriptiva)**: exponer el `LimiteAlcanzadoUiState` observable; recibir la acción de solicitar emergencia; recibir la acción de confirmar emergencia; recibir la acción de cancelar; recibir la acción de descartar/cerrar.

## Dependencias con otras subdivisiones

- Requiere de `001-base-launcher`: `HomeScreen` (tarjetas de aviso, 3-toques), navegación inferior (pestaña Uso), tema de tokens (barra de progreso, deslizador), `PermisosScreen` (permiso de estadísticas de uso), base de `AjustesScreen`.
- `003-modo-focus` depende de esta subdivisión: reutiliza el mecanismo de bloqueo por límite y la prioridad frente a Focus se define allí.
- El mecanismo de emergencia y el bloqueo definidos aquí deben mantenerse estables de cara a `003-modo-focus`, que agrega una segunda causa de bloqueo sobre la misma app.
