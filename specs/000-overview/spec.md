# Feature Specification: Launcher de Control de Uso para Adolescentes

**Feature Branch**: `000-overview` *(renombrado desde `001-launcher-control-uso`; ver nota de subdivisión abajo)*

**Created**: 2026-10-01

**Status**: ⚠️ SUBDIVIDIDO — ver nota abajo. Mantenido solo como referencia histórica y como fuente de las decisiones de Clarifications.

> **Nota de subdivisión (2026-10-01)**: Esta especificación fue dividida en 5 especificaciones independientes para permitir entrega y trabajo en paralelo incremental. **No usar este documento como fuente de requisitos para implementación** — usar en su lugar:
>
> | Spec | Contenido | Depende de |
> |---|---|---|
> | [`001-base-launcher`](../001-base-launcher/spec.md) | HomeScreen, apps, launcher predeterminado, PermisosScreen, navegación inferior, tema/tokens, interruptores de Ajustes, "Borrar mis datos" (local) | Ninguna |
> | [`002-uso-y-limites`](../002-uso-y-limites/spec.md) | UsoScreen, límites con deslizador y "Ver más apps", avisos, LimiteAlcanzadoScreen, emergencia | `001` |
> | [`003-modo-focus`](../003-modo-focus/spec.md) | Selección de apps, duración, horarios, prioridad frente a límites | `001`, `002` |
> | [`004-calendario`](../004-calendario/spec.md) | CalendarioScreen, selección de día, marcar tarea como hecha | `001` |
> | [`005-amigos-ranking`](../005-amigos-ranking/spec.md) | AmigosScreen, Firebase, autenticación, borrado en la nube | `001` |
>
> La sección `## Clarifications` de este documento sigue siendo la fuente de verdad de las decisiones tomadas (emergencia, alta de amigos, métricas de ranking, tarea "hecha" en calendario); cada spec derivado hereda solo las clarifications relevantes a su alcance.

**Input**: User description: "Desarrollar un launcher para Android que reemplace la pantalla de inicio del teléfono y ayude a adolescentes (13 a 17 años) a reducir el uso de redes sociales. El launcher permite abrir apps instaladas, medir tiempo de uso, fijar límites diarios, activar Modo Focus configurable, mostrar tareas del calendario del teléfono y comparar progreso con amigos en un ranking (vía Firebase). Pantallas: HomeScreen, UsoScreen, AmigosScreen, AjustesScreen, CalendarioScreen, más PermisosScreen y LimiteAlcanzadoScreen sin diseño aún. Modelo de autocontrol: el propio adolescente decide y configura todo."

## Clarifications

### Session 2026-10-01

- Q: ¿Cómo se agregan e identifican los amigos en el ranking de AmigosScreen? → A: Mediante link de invitación o código de grupo (sin cuentas con usuario/contraseña ni búsqueda pública de nombres de usuario).
- Q: ¿Cómo se declara una "emergencia" para obtener minutos adicionales, y con qué tope diario? → A: Botón con confirmación simple ("¿Seguro?"); tope fijo de 10 minutos adicionales, máximo 1 vez por app por día.
- Q: ¿Qué mide exactamente la clasificación del ranking en AmigosScreen y qué es la "Recompensa del día"? → A: El ranking ofrece un filtro para variar la métrica mostrada (no una sola métrica fija); el usuario puede elegir entre criterios como racha de cumplimiento de límites o menor tiempo de uso. "Recompensa del día" sigue sin definirse del todo y se trata como pendiente de diseño (ver Ambigüedades Pendientes).
- Q: ¿Cómo se representa el estado "hecha" de una tarea en el calendario nativo de Android, dado que los eventos no tienen un campo estándar de completado? → A: Mediante una extended property propia del evento (metadato interno de Android Calendar Provider, invisible en otras apps de calendario).
- Q: ¿Qué opciones concretas debe incluir el filtro de métrica del ranking en AmigosScreen? → A: Tres opciones: menor tiempo de uso, mayor cantidad de tareas completadas (del calendario), y racha de días cumpliendo los propios límites.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Ver mi uso de hoy y su progreso (Priority: P1)

Como adolescente, al entrar a UsoScreen quiero ver cuánto tiempo usé el teléfono hoy, cómo se compara con ayer, el uso de los últimos 7 días y cuánto consumí de mi límite en cada app, para tomar conciencia de mi uso sin sentirme juzgado.

**Why this priority**: Es el valor central del producto — sin visibilidad del uso no hay autocontrol posible. Es la base de todas las demás funciones (límites, avisos, Modo Focus).

**Independent Test**: Puede probarse completamente mostrando UsoScreen con datos de ejemplo (fakes) para distintos escenarios de uso (bajo, cerca del límite, excedido) y verificando que el tiempo total, la variación vs. ayer, el gráfico de 7 días y el detalle por app se muestran correctamente, sin necesidad de que exista Modo Focus, calendario o ranking.

**Acceptance Scenarios**:

1. **Given** el adolescente usó el teléfono hoy, **When** abre UsoScreen, **Then** ve el tiempo total usado hoy y la diferencia respecto a ayer (más o menos minutos).
2. **Given** existen datos de uso de los últimos 7 días, **When** abre UsoScreen, **Then** ve un gráfico con el uso diario de esos 7 días.
3. **Given** una app tiene un límite diario configurado y ya consumió parte de él, **When** abre UsoScreen, **Then** ve el uso de esa app con una barra de progreso y el porcentaje del límite consumido.
4. **Given** es medianoche (00:00 hora local), **When** el sistema detecta el cambio de día, **Then** reinicia a cero todos los contadores de uso diario.

---

### User Story 2 - Fijar y respetar límites por app (Priority: P1)

Como adolescente, quiero fijar un límite diario de minutos para cada app (o bloquearla, o dejarla sin límite) y recibir avisos amables cuando me acerco o llego al límite, para poder frenar mi uso de forma autónoma.

**Why this priority**: Es el mecanismo principal de reducción de uso; sin límites configurables y aplicados, el resto de las funciones (avisos, pantalla de límite alcanzado) no tienen efecto.

**Independent Test**: Puede probarse de forma independiente mostrando AjustesScreen con una lista de apps de ejemplo, moviendo el deslizador de cada una (bloqueada / minutos / sin límite) contra un fake del backend, y verificando en UsoScreen o al intentar abrir la app simulada que el límite configurado se refleja y dispara el aviso o bloqueo correspondiente.

**Acceptance Scenarios**:

1. **Given** el adolescente está en AjustesScreen, **When** mueve el deslizador de una app al extremo inicial, **Then** la app queda marcada como bloqueada (no se puede abrir).
2. **Given** el adolescente mueve el deslizador al extremo máximo, **When** guarda el cambio, **Then** la app queda sin límite de uso.
3. **Given** el adolescente mueve el deslizador a un valor intermedio, **When** guarda el cambio, **Then** ese valor se interpreta como minutos diarios permitidos para esa app.
4. **Given** una app tiene un límite configurado, **When** el uso acumulado hoy alcanza el umbral de aviso, **Then** el sistema muestra un aviso amable indicando que se está acercando al límite.
5. **Given** una app alcanza el 100% de su límite diario, **When** el adolescente intenta abrirla, **Then** el sistema muestra `LimiteAlcanzadoScreen` con el tiempo usado, un mensaje que acompaña (sin culpa) y alternativas.
6. **Given** el adolescente está en `LimiteAlcanzadoScreen` por haber superado su límite, **When** declara una emergencia, **Then** el sistema le concede minutos adicionales de uso.
7. **Given** AjustesScreen muestra solo algunas apps de ejemplo, **When** el adolescente toca "Ver más apps", **Then** ve el resto de las apps instaladas con su propio deslizador de límite.
8. **Given** el adolescente está en HomeScreen, **When** quiere cambiar el límite de una app, **Then** puede hacerlo en 3 toques o menos.

---

### User Story 3 - Activar Modo Focus (Priority: P2)

Como adolescente, quiero elegir qué apps bloquea el Modo Focus, activarlo manualmente por una duración elegida o programarlo por horario, para concentrarme sin distracciones durante un período definido por mí.

**Why this priority**: Complementa los límites diarios con un mecanismo de bloqueo temporal más estricto, pero el producto ya aporta valor central con solo límites y visibilidad de uso (US1+US2).

**Independent Test**: Puede probarse de forma independiente configurando una lista fake de apps elegibles, activando el Modo Focus con una duración corta simulada, e intentando abrir (simuladamente) una app bloqueada para verificar que se muestra el tiempo restante y que el bloqueo termina solo al cumplirse el tiempo.

**Acceptance Scenarios**:

1. **Given** el adolescente abre la configuración de Modo Focus, **When** selecciona qué apps quiere bloquear, **Then** esa selección se guarda como la lista de apps del Modo Focus.
2. **Given** el Modo Focus está configurado, **When** el adolescente lo activa manualmente eligiendo una duración, **Then** las apps elegidas quedan bloqueadas por esa duración.
3. **Given** el adolescente programó un horario para el Modo Focus, **When** llega ese horario, **Then** el Modo Focus se activa automáticamente con las apps configuradas.
4. **Given** el Modo Focus está activo, **When** el adolescente intenta abrir una app bloqueada, **Then** el sistema muestra cuánto tiempo falta para que termine el Modo Focus.
5. **Given** el Modo Focus está activo, **When** transcurre el tiempo configurado, **Then** el bloqueo termina automáticamente sin acción del usuario.
6. **Given** una app está bloqueada tanto por el Modo Focus como por haber alcanzado su límite diario, **When** el adolescente intenta abrirla, **Then** el sistema aplica la prioridad que el propio usuario configuró entre ambos mecanismos.

---

### User Story 4 - Organizar mi día con el calendario del teléfono (Priority: P2)

Como adolescente, quiero ver desde el launcher las tareas de hoy (y de otros días) leídas de mi calendario de Android, y marcarlas como hechas, para organizar mi tiempo sin salir del launcher.

**Why this priority**: Aporta valor de organización personal relacionado al objetivo de uso consciente del tiempo, pero es independiente de la reducción de redes sociales en sí (US1-US3).

**Independent Test**: Puede probarse con un fake del repositorio de calendario que entregue tareas de ejemplo para varios días (incluyendo un día vacío), navegando `CalendarioScreen` desde `HomeScreen`, seleccionando días y marcando tareas como hechas, verificando que el estado se refleja en la UI sin tocar el calendario real de Android.

**Acceptance Scenarios**:

1. **Given** el adolescente está en HomeScreen, **When** toca el botón arriba a la derecha, **Then** navega a CalendarioScreen.
2. **Given** CalendarioScreen está abierta, **When** se carga, **Then** muestra la semana actual con el día de hoy resaltado y la lista "Tareas de hoy" con sus horarios.
3. **Given** el adolescente selecciona otro día de la semana, **When** confirma la selección, **Then** ve las tareas correspondientes a ese día.
4. **Given** una tarea aparece en la lista, **When** el adolescente toca el círculo a su derecha, **Then** la tarea se marca como hecha y ese estado queda guardado en el calendario de Android.
5. **Given** un día no tiene tareas, **When** el adolescente lo selecciona, **Then** CalendarioScreen muestra el estado vacío correspondiente.

---

### User Story 5 - Comparar mi progreso con amigos (Priority: P3)

Como adolescente, quiero ver en AmigosScreen un podio, una recompensa del día y mi posición en la clasificación junto a mis amigos, para sentirme motivado a mantener mis hábitos de uso de forma social.

**Why this priority**: Aporta un incentivo social adicional, pero el producto funciona como herramienta de autocontrol individual sin esta función (US1-US4 ya entregan valor completo en solitario).

**Independent Test**: Puede probarse con un fake del repositorio de ranking que entregue datos de ejemplo (podio, recompensa, lista de posiciones) para los estados con datos, vacío, error y sin conexión, verificando que AmigosScreen los renderiza correctamente sin conexión real a Firebase.

**Acceptance Scenarios**:

1. **Given** existen datos de ranking disponibles, **When** el adolescente abre AmigosScreen, **Then** ve un podio, la recompensa del día y la clasificación completa con la posición de cada persona.
2. **Given** el dispositivo no tiene conexión a internet, **When** el adolescente abre AmigosScreen, **Then** ve el estado "sin conexión" en vez de datos desactualizados o un error genérico.
3. **Given** el adolescente aún no tiene amigos agregados, **When** abre AmigosScreen, **Then** ve el estado vacío correspondiente.

---

### User Story 6 - Usar el launcher como pantalla de inicio (Priority: P1)

Como adolescente, quiero que esta app reemplace la pantalla de inicio de mi teléfono y poder abrir cualquier app instalada desde HomeScreen, para que el control de uso conviva con el uso normal del teléfono sin fricción.

**Why this priority**: Es la función base que hace viable todo lo demás: si el launcher no es usable como pantalla de inicio, ningún otro requisito tiene efecto práctico.

**Independent Test**: Puede probarse instalando el launcher, fijándolo como predeterminado, y verificando que HomeScreen se muestra al presionar el botón de inicio, con saludo, tarjetas de aviso de ejemplo y acceso a abrir cualquier app instalada (incluyendo apps instaladas/desinstaladas después).

**Acceptance Scenarios**:

1. **Given** el launcher está instalado, **When** el adolescente lo selecciona como launcher predeterminado, **Then** el sistema operativo lo usa como pantalla de inicio.
2. **Given** HomeScreen está configurada como launcher predeterminado, **When** el adolescente presiona el botón de inicio del teléfono, **Then** HomeScreen se muestra en menos de 1 segundo.
3. **Given** HomeScreen está abierta, **When** se carga, **Then** muestra un saludo con el nombre del usuario, tarjetas de aviso (ej. app cerca del límite, sugerencia de activar Modo Focus) y accesos a redes sociales y demás apps.
4. **Given** el adolescente instala o desinstala una app del sistema, **When** vuelve a la sección "Apps" de HomeScreen, **Then** la lista refleja esa instalación o desinstalación.
5. **Given** el adolescente toca una app en la sección "Apps" de HomeScreen, **When** la app no está bloqueada ni excede su límite, **Then** la app se abre normalmente.

---

### User Story 7 - Entender y conceder permisos sin que la app se rompa (Priority: P2)

Como adolescente, quiero que la app me explique en lenguaje claro por qué necesita cada permiso y qué pasa si no lo doy, para decidir con confianza y seguir usando el resto de la app aunque no otorgue todos los permisos.

**Why this priority**: Es condición necesaria para que las funciones principales (medición de uso, bloqueo, calendario) operen legalmente y sin fallas, pero el valor de negocio ya está cubierto por las historias anteriores; esta historia asegura robustez y confianza, no una función nueva en sí.

**Independent Test**: Puede probarse simulando la ausencia o revocación de cada permiso (estadísticas de uso, superposición, calendario, notificaciones, launcher predeterminado) uno a la vez y verificando que solo la función dependiente de ese permiso se deshabilita con un aviso claro y un acceso directo para concederlo, mientras el resto de la app (incluido abrir apps) sigue funcionando.

**Acceptance Scenarios**:

1. **Given** el adolescente llega a una función que requiere un permiso no concedido, **When** se le solicita, **Then** ve una explicación en lenguaje claro de para qué se usa ese permiso antes de que el sistema operativo pida la autorización.
2. **Given** un permiso fue denegado o revocado, **When** el adolescente usa la función que depende de él, **Then** esa función específica se deshabilita con un aviso y un acceso directo para concederlo, sin cerrar ni romper la app.
3. **Given** cualquier permiso falta, **When** el adolescente intenta abrir una app desde HomeScreen, **Then** la apertura de apps sigue funcionando siempre.

---

### User Story 8 - Ajustar preferencias generales y borrar mis datos (Priority: P3)

Como adolescente, quiero activar o desactivar notificaciones, recordatorios y el tema claro/oscuro, y poder borrar todos mis datos cuando quiera, para tener control total sobre la app y mi privacidad.

**Why this priority**: Mejora la experiencia y la confianza del usuario, pero no es indispensable para el valor central de reducción de uso que ya entregan las historias P1/P2.

**Independent Test**: Puede probarse activando y desactivando cada interruptor en AjustesScreen, reiniciando la app (simulado) y verificando que los valores persisten; y ejecutando "Borrar mis datos" contra fakes de almacenamiento local y de Firebase, verificando que ambos se limpian tras la confirmación.

**Acceptance Scenarios**:

1. **Given** el adolescente cambia un interruptor (notificaciones, recordatorios o tema), **When** reinicia la app, **Then** el valor configurado persiste.
2. **Given** el adolescente toca "Borrar mis datos", **When** confirma la acción, **Then** se elimina su historial, límites, horarios y configuración local, junto con sus datos propios almacenados en Firebase.
3. **Given** el adolescente no confirma la acción de borrado, **When** cancela el diálogo de confirmación, **Then** ningún dato se elimina.

---

### Edge Cases

- ¿Qué pasa si el adolescente cambia la hora del sistema del teléfono? El reinicio de contadores a medianoche debe basarse en la hora local vigente en cada momento; un cambio manual de hora puede adelantar o retrasar un reinicio, lo cual se acepta como limitación conocida.
- ¿Qué pasa si una app está bloqueada tanto por el Modo Focus como por haber superado su límite diario, y termina el Modo Focus mientras el límite sigue superado? La app permanece bloqueada por el límite diario hasta el reinicio de medianoche o el uso de minutos de emergencia.
- ¿Qué pasa si el adolescente intenta abrir una app de emergencias, teléfono o ajustes del sistema estando bloqueada por límite o Modo Focus? Esas apps nunca se bloquean, sin excepción.
- ¿Qué pasa si no hay conexión a internet y el adolescente nunca pudo cargar el ranking por primera vez? AmigosScreen muestra el estado "sin conexión", distinto del estado vacío (sin amigos) y del estado de error.
- ¿Qué pasa si se revoca el permiso de calendario mientras CalendarioScreen está abierta? La pantalla pasa a su estado "sin permiso", mostrando el aviso y el acceso directo para reconceder el permiso, sin cerrar la app.
- ¿Qué pasa si el adolescente desinstala una app que tenía un límite configurado? El límite configurado para esa app deja de aplicarse y desaparece de la lista de AjustesScreen y de UsoScreen.
- ¿Qué pasa si el adolescente pide minutos de emergencia repetidamente el mismo día? Comportamiento marcado como ambigüedad pendiente (ver más abajo): se requiere definir un límite de usos o cantidad de minutos por día para evitar abuso del mecanismo.
- ¿Qué pasa si dos tareas del calendario tienen el mismo horario? Ambas se listan en "Tareas de hoy" ordenadas de forma estable (por ejemplo, por orden de creación), sin fusionarse.
- ¿Qué pasa si el adolescente activa el Modo Focus manualmente mientras ya hay uno programado por horario? El Modo Focus activo manualmente tiene prioridad; al terminar, el programado por horario puede activarse normalmente si corresponde.

## Requirements *(mandatory)*

### Functional Requirements

**Launcher e inicio (HomeScreen)**

- **FR-001**: El sistema MUST permitir fijarse como launcher predeterminado del dispositivo, reemplazando la pantalla de inicio del sistema operativo.
- **FR-002**: HomeScreen MUST mostrar un saludo con el nombre del usuario.
- **FR-003**: HomeScreen MUST mostrar tarjetas de aviso contextuales (ej. app cerca de su límite, sugerencia de activar Modo Focus).
- **FR-004**: HomeScreen MUST mostrar accesos directos a redes sociales y a las demás apps instaladas.
- **FR-005**: La sección "Apps" de HomeScreen MUST permitir abrir cualquier app instalada en el dispositivo y MUST reflejar instalaciones y desinstalaciones posteriores sin requerir reinicio de la app.
- **FR-006**: HomeScreen MUST mostrar un botón arriba a la derecha que navegue a CalendarioScreen.
- **FR-007**: La apertura de apps desde HomeScreen MUST funcionar siempre, incluso si falta algún permiso no relacionado directamente con esa app.

**Medición de uso (UsoScreen)**

- **FR-008**: El sistema MUST medir el tiempo de uso de cada app instalada.
- **FR-009**: UsoScreen MUST mostrar el tiempo total usado hoy y su variación respecto al mismo momento de ayer (o al total de ayer, ver Assumptions).
- **FR-010**: UsoScreen MUST mostrar un gráfico del uso diario agregado de los últimos 7 días.
- **FR-011**: UsoScreen MUST mostrar, por cada app con límite configurado, su uso actual con una barra de progreso y el porcentaje consumido del límite.
- **FR-012**: El sistema MUST reiniciar todos los contadores de uso diario a las 00:00 hora local del dispositivo.

**Límites por app (AjustesScreen)**

- **FR-013**: AjustesScreen MUST listar todas las apps instaladas, cada una con un deslizador de límite diario.
- **FR-014**: AjustesScreen MUST mostrar inicialmente un subconjunto de apps de ejemplo y MUST ofrecer una opción "Ver más apps" para acceder al resto.
- **FR-015**: El deslizador de límite MUST interpretar su extremo inicial como "app bloqueada" (no se puede abrir), su extremo máximo como "sin límite", y cualquier valor intermedio como minutos diarios permitidos.
- **FR-016**: El sistema MUST avisar al usuario cuando el uso de una app se acerca al umbral de aviso configurado y nuevamente cuando alcanza el 100% del límite.
- **FR-017**: Al intentar abrir una app que superó su límite diario, el sistema MUST mostrar LimiteAlcanzadoScreen con el tiempo usado, un mensaje que acompaña (sin culpa ni castigo) y alternativas sugeridas.
- **FR-018**: El sistema MUST permitir declarar una emergencia desde LimiteAlcanzadoScreen mediante un botón con confirmación simple ("¿Seguro?"), concediendo un máximo de 10 minutos adicionales de uso por app, limitado a 1 vez por app por día.
- **FR-019**: Cambiar el límite diario de una app desde HomeScreen MUST ser alcanzable en 3 toques o menos.

**Modo Focus**

- **FR-020**: El sistema MUST permitir al usuario elegir qué apps bloquea el Modo Focus.
- **FR-021**: El sistema MUST permitir activar el Modo Focus manualmente eligiendo una duración.
- **FR-022**: El sistema MUST permitir programar horarios recurrentes de activación automática del Modo Focus.
- **FR-023**: Mientras el Modo Focus esté activo, el sistema MUST bloquear únicamente las apps elegidas por el usuario para ese modo.
- **FR-024**: El Modo Focus MUST terminar únicamente al cumplirse el tiempo configurado (manual o programado), no antes.
- **FR-025**: Al intentar abrir una app bloqueada por el Modo Focus, el sistema MUST mostrar cuánto tiempo falta para que termine.
- **FR-026**: Cuando una app está bloqueada simultáneamente por el Modo Focus y por haber alcanzado su límite diario, el sistema MUST aplicar la prioridad que el usuario haya configurado entre ambos mecanismos.
- **FR-027**: El Modo Focus MUST ser independiente del calendario del dispositivo (no se activa ni desactiva en función de eventos del calendario).

**Calendario (CalendarioScreen)**

- **FR-028**: CalendarioScreen MUST mostrar la semana con el día actual resaltado.
- **FR-029**: CalendarioScreen MUST mostrar la lista "Tareas de hoy" con sus horarios, leída del calendario del sistema Android.
- **FR-030**: CalendarioScreen MUST permitir seleccionar otro día de la semana y ver sus tareas correspondientes.
- **FR-031**: CalendarioScreen MUST permitir marcar una tarea como hecha mediante el círculo a su derecha, y ese estado MUST quedar guardado en una extended property propia del evento en el calendario del sistema Android (metadato interno del Calendar Provider, invisible en otras apps de calendario), sin modificar el título ni la descripción visibles del evento.
- **FR-032**: El sistema MUST únicamente leer eventos y actualizar su estado de "hecha"; crear o editar eventos del calendario está fuera de alcance.

**Amigos (AmigosScreen)**

- **FR-033**: AmigosScreen MUST mostrar un podio, una recompensa del día y la clasificación completa con la posición de cada persona.
- **FR-033a**: AmigosScreen MUST ofrecer un filtro con tres opciones de métrica de clasificación, seleccionable por el usuario: (1) menor tiempo total de uso, (2) mayor cantidad de tareas completadas en el calendario, (3) racha de días consecutivos cumpliendo los propios límites configurados. La definición final del texto/diseño de "Recompensa del día" queda pendiente de una iteración de diseño posterior.
- **FR-034**: Los datos de clasificación MUST almacenarse en un servicio en línea (Firebase), limitados a los valores agregados estrictamente necesarios para calcular y mostrar las tres métricas del filtro de ranking (tiempo total agregado del día, conteo de tareas completadas, racha de días), sin detalle de uso por app.
- **FR-035**: El sistema MUST permitir agregar amigos al ranking mediante un link de invitación o un código de grupo, sin requerir la creación de una cuenta con usuario y contraseña ni exponer un directorio de nombres de usuario públicamente buscable.
- **FR-036**: El detalle de uso por app de un usuario MUST permanecer solo en su dispositivo y no MUST enviarse a Firebase ni a ningún servidor externo; solo el tiempo total agregado del día, el conteo de tareas completadas y la racha de cumplimiento de límites se envían a Firebase para el ranking.

**Ajustes generales (AjustesScreen)**

- **FR-037**: AjustesScreen MUST ofrecer interruptores de notificaciones, recordatorios y tema claro/oscuro, cuyo valor MUST persistir tras reiniciar la app.
- **FR-038**: AjustesScreen MUST ofrecer la opción "Borrar mis datos", que tras confirmación MUST eliminar el historial, límites, horarios y configuración local, junto con los datos propios del usuario almacenados en Firebase.

**Permisos**

- **FR-039**: El sistema MUST explicar en lenguaje claro, antes de solicitarlo, por qué necesita cada permiso sensible: estadísticas de uso, superposición sobre otras apps, calendario (lectura y escritura), notificaciones, acceso a internet y launcher predeterminado.
- **FR-040**: Si un permiso falta o es revocado, el sistema MUST deshabilitar únicamente la función que depende de ese permiso, mostrando un aviso claro y un acceso directo para concederlo, sin cerrar ni interrumpir el resto de la app.

**Estados de pantalla**

- **FR-041**: Cada pantalla (HomeScreen, UsoScreen, AmigosScreen, AjustesScreen, CalendarioScreen) MUST contemplar los estados: cargando, con datos, vacío, error y sin permiso, según corresponda a sus datos y permisos asociados.
- **FR-042**: AmigosScreen MUST contemplar adicionalmente el estado "sin conexión", distinto de error y de vacío.

### Key Entities

- **AppInstalada**: Representa una aplicación instalada en el dispositivo; incluye su identificador de paquete, nombre visible, ícono y si está marcada como red social.
- **LimiteApp**: Representa la configuración de límite diario de una app; incluye la app asociada, el tipo (bloqueada / minutos / sin límite) y el umbral de aviso.
- **UsoDiario**: Representa el tiempo de uso acumulado de una app en un día determinado; se reinicia a medianoche.
- **ModoFocusConfig**: Representa la configuración del Modo Focus; incluye la lista de apps bloqueadas, duración manual, horarios programados y la prioridad elegida frente a los límites por app.
- **SesionModoFocus**: Representa una activación concreta del Modo Focus en curso, con su hora de inicio y hora de fin.
- **TareaCalendario**: Representa un evento del calendario de Android relevante para "Tareas de hoy"; incluye título, horario, día y estado de hecha/no hecha.
- **PerfilAmigo**: Representa a otro adolescente en el ranking; incluye su identificador, nombre visible y la métrica que determina su posición (ver ambigüedad de ranking).
- **EntradaRanking**: Representa la posición y valor de un usuario (propio o amigo) en la clasificación almacenada en Firebase, calculado según la métrica de filtro seleccionada (ej. racha de cumplimiento de límites, menor tiempo de uso).
- **PreferenciasUsuario**: Representa la configuración general persistida localmente: notificaciones, recordatorios y tema claro/oscuro.
- **EstadoPermiso**: Representa si un permiso sensible está concedido, denegado o revocado, y qué función depende de él.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: HomeScreen se muestra en menos de 1 segundo tras presionar el botón de inicio del teléfono.
- **SC-002**: Los límites diarios se aplican con una precisión de ±1 minuto respecto al uso real medido por el sistema operativo.
- **SC-003**: El adolescente puede cambiar el límite diario de una app desde HomeScreen en 3 toques o menos.
- **SC-004**: El 100% de las pantallas principales (HomeScreen, UsoScreen, AmigosScreen, AjustesScreen, CalendarioScreen) puede demostrarse completamente con datos de ejemplo, en todos sus estados definidos, antes de integrarse con el backend real.
- **SC-005**: Ninguna app de emergencias, teléfono o ajustes del sistema queda bloqueada en ningún escenario de prueba (límite alcanzado, Modo Focus activo, o ambos).
- **SC-006**: Ante la ausencia o revocación de cualquier permiso sensible, el adolescente puede seguir abriendo apps desde HomeScreen sin interrupciones ni cierres inesperados de la aplicación.
- **SC-007**: El reinicio de contadores diarios ocurre dentro del minuto siguiente a las 00:00 hora local en el 100% de los casos probados.
- **SC-008**: El cálculo de estadísticas de uso y la carga de la lista de apps no introducen caídas de fluidez perceptibles (bloqueos del hilo de interfaz) en ningún escenario de prueba.

## Assumptions

- "Variación respecto a ayer" (FR-009) se interpreta como la diferencia entre el tiempo total usado hoy (hasta el momento actual) y el tiempo total usado durante todo el día de ayer; se documenta como supuesto y puede ajustarse en la fase de planificación si el diseño de Figma indica otro cálculo.
- El umbral de aviso (90% en el diseño de ejemplo) es configurable por el sistema con un valor por defecto razonable (90%), hasta que se resuelva la ambigüedad sobre si el usuario puede modificarlo.
- Mientras no se resuelva la ambigüedad de prioridad por defecto entre Modo Focus y límites por app, se asume que el Modo Focus tiene prioridad por defecto (bloqueo más estricto) si el usuario no eligió explícitamente una prioridad, por ser la opción más conservadora para el objetivo de reducción de uso.
- Las dos tarjetas superiores de AjustesScreen mencionadas en el diseño, cuyo contenido no está definido (perfil, apps favoritas u otras), se tratan como contenido pendiente de diseño y no se especifican como requisitos funcionales en esta versión; se marcan para resolver en una iteración de diseño posterior.
- No se especifican límites por categoría de apps (solo por app individual) en esta versión; se documenta como posible extensión futura, fuera de alcance inicial.
- Al borrar "mis datos" (FR-038), la presencia del usuario en el ranking de sus amigos se elimina junto con el resto de sus datos en Firebase, ya que estos se consideran "datos propios del usuario" según el enunciado; si se requiriera conservar el historial del ranking de otros usuarios, debe tratarse como una decisión de diseño explícita en una iteración posterior.
- PermisosScreen, LimiteAlcanzadoScreen, la selección de duración/apps del Modo Focus y "Ver más apps" de AjustesScreen no tienen frame de Figma aún; esta especificación define su comportamiento funcional y su contrato de pantalla de forma descriptiva, para que el diseño visual se desarrolle en paralelo sin bloquear la implementación de la lógica.
- Versión mínima soportada: Android 10, según decisión ya tomada por el equipo.

## Screen Contracts *(descriptive only — no implementation)*

> Por el Principio II de la constitución del proyecto, este contrato debe acordarse entre frontend y backend antes de implementar cualquiera de los dos lados. Es puramente descriptivo: nombres de estados, acciones y métodos, sin código ni detalles de implementación.

### HomeScreen

- **HomeUiState** (inmutable), con sus variantes:
  - *Cargando*: sin datos aún disponibles para mostrar.
  - *ConDatos*: nombre del usuario, lista de tarjetas de aviso, lista de accesos a redes sociales, lista de apps disponibles en la sección "Apps".
  - *Vacío*: no aplica a la sección principal (siempre hay apps instaladas), pero la lista de tarjetas de aviso puede estar vacía (sin avisos activos).
  - *Error*: no se pudo cargar la información necesaria (ej. lista de apps).
  - *SinPermiso*: alguna función depende de un permiso no concedido (ej. estadísticas de uso para las tarjetas de aviso), mostrando qué función está afectada.
- **Acciones de usuario**: abrir una app de la sección "Apps"; tocar una tarjeta de aviso (ej. ir a activar Modo Focus); navegar a CalendarioScreen; navegar a cualquiera de las 4 pestañas de la barra inferior.
- **HomeViewModel (interfaz pública descriptiva)**: exponer el `HomeUiState` observable; recibir la acción de abrir una app por su identificador; recibir la acción de navegar al calendario; recibir la acción de interactuar con una tarjeta de aviso; solicitar una actualización de la lista de apps ante cambios de instalación/desinstalación.

### UsoScreen

- **UsoUiState** (inmutable), con sus variantes:
  - *Cargando*: estadísticas de uso aún no disponibles.
  - *ConDatos*: tiempo total de hoy, variación respecto a ayer, serie de 7 días para el gráfico, lista de apps con su uso, límite y porcentaje consumido.
  - *Vacío*: no hay uso registrado aún en el dispositivo (ej. primer día de uso del launcher).
  - *Error*: no se pudieron obtener las estadísticas de uso.
  - *SinPermiso*: el permiso de estadísticas de uso no está concedido.
- **Acciones de usuario**: seleccionar una app del detalle para ver más información; solicitar actualización manual de las estadísticas.
- **UsoViewModel (interfaz pública descriptiva)**: exponer el `UsoUiState` observable; recibir la acción de refrescar estadísticas; recibir la acción de seleccionar una app del detalle.

### AjustesScreen

- **AjustesUiState** (inmutable), con sus variantes:
  - *Cargando*: lista de apps y preferencias aún no disponibles.
  - *ConDatos*: lista de apps de ejemplo con sus límites, estado de "ver más apps" (colapsado/expandido), lista completa de apps cuando está expandido, e interruptores de preferencias (notificaciones, recordatorios, tema).
  - *Vacío*: no aplica (siempre hay apps instaladas y preferencias por defecto).
  - *Error*: no se pudo cargar la lista de apps o las preferencias.
  - *SinPermiso*: no aplica directamente a esta pantalla salvo que dependa de estadísticas de uso para mostrar uso actual junto al deslizador.
- **Acciones de usuario**: mover el deslizador de límite de una app; tocar "Ver más apps"; cambiar un interruptor de preferencia; tocar "Borrar mis datos"; confirmar o cancelar el borrado de datos.
- **AjustesViewModel (interfaz pública descriptiva)**: exponer el `AjustesUiState` observable; recibir la acción de actualizar el límite de una app; recibir la acción de expandir "Ver más apps"; recibir la acción de cambiar una preferencia; recibir la acción de solicitar borrado de datos; recibir la acción de confirmar el borrado.

### CalendarioScreen

- **CalendarioUiState** (inmutable), con sus variantes:
  - *Cargando*: tareas del día aún no disponibles.
  - *ConDatos*: semana con el día actual resaltado, día seleccionado, lista de tareas del día seleccionado con horario y estado de hecha/no hecha.
  - *Vacío*: el día seleccionado no tiene tareas.
  - *Error*: no se pudieron leer los eventos del calendario.
  - *SinPermiso*: el permiso de calendario (lectura/escritura) no está concedido.
- **Acciones de usuario**: seleccionar un día de la semana; marcar/desmarcar una tarea como hecha.
- **CalendarioViewModel (interfaz pública descriptiva)**: exponer el `CalendarioUiState` observable; recibir la acción de seleccionar un día; recibir la acción de alternar el estado de hecha de una tarea.

### AmigosScreen

- **AmigosUiState** (inmutable), con sus variantes:
  - *Cargando*: datos de ranking aún no disponibles.
  - *ConDatos*: podio, recompensa del día, métrica de filtro seleccionada actualmente, lista de métricas de filtro disponibles, lista completa de clasificación con posición de cada persona según la métrica seleccionada.
  - *Vacío*: el usuario no tiene amigos agregados al ranking.
  - *Error*: ocurrió un problema al obtener los datos de ranking (con conexión presente).
  - *SinConexion*: no hay conexión a internet disponible para obtener el ranking.
- **Acciones de usuario**: solicitar actualización del ranking; seleccionar la métrica de filtro a mostrar; generar un link de invitación o código de grupo propio para compartir; ingresar un link de invitación o código de grupo recibido para unirse a un grupo de amigos.
- **AmigosViewModel (interfaz pública descriptiva)**: exponer el `AmigosUiState` observable; recibir la acción de refrescar el ranking; recibir la acción de cambiar la métrica de filtro seleccionada; recibir la acción de generar un link/código de invitación propio; recibir la acción de unirse mediante un link/código recibido.

### PermisosScreen *(sin frame de Figma aún)*

- **PermisosUiState** (inmutable), con sus variantes:
  - *Cargando*: estado de los permisos aún no evaluado.
  - *ConDatos*: lista de permisos sensibles con su explicación en lenguaje claro y su estado actual (concedido/denegado).
  - *Vacío*: no aplica (siempre hay una lista fija de permisos a mostrar).
  - *Error*: no se pudo consultar el estado de los permisos.
  - *SinPermiso*: no aplica (esta pantalla existe justamente para gestionar permisos).
- **Acciones de usuario**: solicitar la concesión de un permiso específico; abrir la configuración del sistema para un permiso revocado.
- **PermisosViewModel (interfaz pública descriptiva)**: exponer el `PermisosUiState` observable; recibir la acción de solicitar un permiso; recibir la acción de abrir ajustes del sistema para un permiso.

### LimiteAlcanzadoScreen *(sin frame de Figma aún)*

- **LimiteAlcanzadoUiState** (inmutable), con sus variantes:
  - *Cargando*: información del límite alcanzado aún no disponible.
  - *ConDatos*: app afectada, tiempo usado, mensaje que acompaña, lista de alternativas sugeridas, disponibilidad de la opción de emergencia (ej. ya usada hoy para esta app o aún disponible).
  - *Vacío*: no aplica.
  - *Error*: no se pudo determinar el estado del límite de la app.
  - *SinPermiso*: no aplica directamente.
- **Acciones de usuario**: tocar "usar emergencia" (dispara un diálogo de confirmación simple "¿Seguro?"); confirmar la emergencia (concede hasta 10 minutos adicionales, máximo 1 vez por app por día); cancelar la confirmación; cerrar la pantalla y volver a HomeScreen; abrir una alternativa sugerida.
- **LimiteAlcanzadoViewModel (interfaz pública descriptiva)**: exponer el `LimiteAlcanzadoUiState` observable; recibir la acción de solicitar emergencia (muestra confirmación); recibir la acción de confirmar emergencia; recibir la acción de cancelar; recibir la acción de descartar/cerrar.

### Selección de duración y apps del Modo Focus *(sin frame de Figma aún)*

- **ModoFocusConfigUiState** (inmutable), con sus variantes:
  - *Cargando*: configuración actual del Modo Focus aún no disponible.
  - *ConDatos*: lista de apps instaladas con su estado de selección para el Modo Focus, duración manual elegida, horarios programados, prioridad elegida frente a límites por app.
  - *Vacío*: no aplica (siempre hay apps instaladas para elegir).
  - *Error*: no se pudo cargar o guardar la configuración.
  - *SinPermiso*: no aplica directamente.
- **Acciones de usuario**: alternar la selección de una app para el Modo Focus; elegir una duración manual; agregar/editar/eliminar un horario programado; elegir la prioridad frente a límites por app; activar el Modo Focus manualmente.
- **ModoFocusViewModel (interfaz pública descriptiva)**: exponer el `ModoFocusConfigUiState` observable; recibir la acción de alternar una app; recibir la acción de fijar duración; recibir la acción de gestionar horarios; recibir la acción de fijar prioridad; recibir la acción de activar manualmente.

## Ambigüedades Pendientes

Todas las ambigüedades de alto impacto identificadas en la redacción inicial fueron resueltas en la sesión de clarificación del 2026-10-01 (ver sección Clarifications). Queda únicamente un detalle de contenido/texto diferido a la iteración de diseño en Figma, que no afecta la arquitectura ni el contrato de pantalla:

1. **Ranking (AmigosScreen) — texto de "Recompensa del día"**: se confirmaron las 3 métricas del filtro (menor tiempo de uso, tareas completadas, racha de días cumpliendo límites; ver FR-033a), pero el texto/diseño final de la "Recompensa del día" (insignia, frase motivacional u otro formato visual) queda pendiente de la iteración de diseño en Figma.

> Resuelto en la sesión de clarificación del 2026-10-01: la alta e identificación de amigos se realiza mediante link de invitación o código de grupo (ver FR-035 y sección Clarifications). El mecanismo de emergencia se declara con botón y confirmación simple, tope de 10 minutos adicionales, máximo 1 vez por app por día (ver FR-018 y sección Clarifications). El ranking usa un filtro con 3 métricas: menor tiempo de uso, tareas completadas y racha de días (ver FR-033a y sección Clarifications). La representación de "tarea hecha" en el calendario de Android usa una extended property propia del evento (ver FR-031 y sección Clarifications).

Preguntas adicionales identificadas, resueltas con un supuesto documentado en *Assumptions* pero abiertas a ajuste en diseño:

- Umbral de aviso: ¿configurable por el usuario o fijo por el sistema? (supuesto: configurable, por defecto 90%).
- Prioridad Modo Focus vs. límite por defecto, si el usuario no eligió explícitamente (supuesto: Modo Focus tiene prioridad por defecto).
- Contenido de las dos tarjetas superiores de AjustesScreen (perfil, apps favoritas u otro contenido) — pendiente de diseño en Figma.
- Límites por categoría de apps, además de por app individual — fuera de alcance inicial, posible extensión futura.
- Efecto de "Borrar mis datos" sobre la presencia del usuario en el ranking de sus amigos (supuesto: se elimina junto con el resto de sus datos en Firebase).
