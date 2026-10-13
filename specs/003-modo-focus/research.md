# Research: Modo Focus

**Fecha**: 2026-10-06

Este diseño no deja decisiones técnicas bloqueantes: el proyecto y las features previas fijan Kotlin/Compose, LiveData/ViewModel, tipos de app y límite, tokens, estructura por capas y patrón de pruebas con fakes. No se agrega dependencia ni se delega investigación externa.

## Decisiones

### UI Android Compose conectada por UiState y ViewModel

- **Decision**: `ModoFocusConfigScreen` consume estado inmutable y emite acciones a `ModoFocusViewModel`; el ViewModel usa interfaces locales reemplazables por fakes.
- **Rationale**: sigue el patrón de las pantallas `UsoScreen`, `AjustesScreen` y `LimiteAlcanzadoScreen`, y mantiene las reglas fuera de la UI.
- **Alternatives considered**: lógica de persistencia/sistema en el composable (rechazada por separación de responsabilidades); introducir otra biblioteca/reactividad (innecesario).

### Programación recurrente

- **Decision**: cada horario se modela con días de semana, hora local de inicio y duración positiva en minutos. La zona horaria es la local del dispositivo y la evaluación/activación exacta corresponde al backend; el contrato entrega la sesión efectiva.
- **Rationale**: concreta la programación recurrente elegida para esta feature y evita duplicar el cálculo temporal en UI.
- **Alternatives considered**: hora de fin fija (no refleja la duración acordada); eventos de calendario (excluidos expresamente por FR-027).

### Duraciones manuales

- **Decision**: el contrato entrega las duraciones disponibles como opciones positivas en minutos; la UI conserva la selección y no inventa límites ni convierte valores.
- **Rationale**: permite configurar duraciones sin introducir rangos no especificados y deja la política de producto/backend en una interfaz explícita.
- **Alternatives considered**: codificar una lista de presets o un rango arbitrario en pantalla (sin soporte en la especificación).

### Prioridad entre causas de bloqueo

- **Decision**: los bloqueos por Focus y por límite se mantienen independientes; si coinciden, la prioridad seleccionada determina cuál causa y tiempo restante se presentan. El valor inicial es Focus según la asunción de `spec.md`; al terminar una causa, la otra sigue bloqueando mientras continúe vigente.
- **Rationale**: mantiene la regla de continuidad del límite indicada en Edge Cases y refleja la decisión del usuario sobre el significado de prioridad.
- **Alternatives considered**: cancelar o suspender el bloqueo no prioritario (contradice la continuidad); elegir arbitrariamente la causa mostrada (ignora la preferencia explícita).

### Superficie del bloqueo

- **Decision**: reutilizar `LimiteAlcanzadoScreen` y ampliar su estado para representar causa y tiempo restante de Focus, solo límite o ambos.
- **Rationale**: reutiliza el mecanismo/pantalla de bloqueo de `002` y evita una experiencia duplicada para una misma app bloqueada.
- **Alternatives considered**: una pantalla de bloqueo exclusiva de Focus (duplicaría presentación y navegación).

### Apps elegibles, permisos y seguridad de acceso

- **Decision**: seleccionar por `packageName` desde `AppInstalada`; la lista entregada a la UI excluye apps de emergencias, teléfono y ajustes del sistema. `SinPermiso` no es estado de configuración a menos que el contrato de integración identifique una capacidad necesaria.
- **Rationale**: preserva la identidad estable de la app y la exclusión absoluta de FR-005b/001; la especificación declara que `SinPermiso` no aplica directamente.
- **Alternatives considered**: inferir identidad/categoría por nombre visible (inestable); mostrar permiso faltante sin dependencia concreta (estado falso).

### Dependencias y pruebas

- **Decision**: utilizar dependencias existentes (Compose Material 3, LiveData/ViewModel) y validar con tests unitarios, previews/pruebas Compose y pruebas de integración instrumentadas.
- **Rationale**: coincide con Gradle y con los planes de `001` y `002`, sin costo de mantenimiento ni restauración adicional.
- **Alternatives considered**: nueva librería de agenda/notificaciones o almacenamiento en UI (fuera del alcance frontend y no necesaria para sus contratos).

## Gates de contrato

- Backend y frontend acuerdan opciones de duración, zona local, sesión efectiva y responsabilidad de activar/desactivar horarios antes de implementar integración.
- La extensión del contrato de bloqueo compartido se acuerda junto con `specs/002-uso-y-limites/contracts/screen-contracts.md`.
- El frame pendiente de Figma usa exactamente el nombre aprobado para `ModoFocusConfigScreen`.
