# Feature Specification: Launcher Base y Permisos

**Feature Branch**: `001-base-launcher`

**Created**: 2026-10-01

**Status**: Draft

**Depends on**: Ninguna (feature base)

**Input**: User description: "Subdivisión del launcher de control de uso: HomeScreen, lista y apertura de apps, launcher predeterminado, PermisosScreen, navegación inferior, tema y tokens, interruptores de AjustesScreen, 'Borrar mis datos' (solo almacenamiento local; el borrado en la nube de Firebase se especifica en 005-amigos-ranking)."

## Alcance de esta subdivisión

Esta es la **primera** de 5 especificaciones en que se dividió la feature original "Launcher de Control de Uso para Adolescentes". Esta especificación es la **base**: ninguna otra depende de ella, pero `002-uso-y-limites`, `003-modo-focus`, `004-calendario` y `005-amigos-ranking` dependen de que `HomeScreen`, la navegación inferior, el tema de tokens y `PermisosScreen` ya existan.

**Incluye**: `HomeScreen` completa, apertura y listado de apps instaladas, fijarse como launcher predeterminado, `PermisosScreen`, navegación por pestañas inferiores (estructura, no el contenido de cada pestaña), sistema de tokens de diseño (tema de Compose), interruptores simples de `AjustesScreen` (notificaciones, recordatorios, tema) y "Borrar mis datos" **solo en su parte local** (historial, límites, horarios y configuración en el dispositivo).

**No incluye** (se especifica en otras subdivisiones): el deslizador de límites por app y "Ver más apps" de `AjustesScreen` (→ `002-uso-y-limites`), el borrado de datos en Firebase (→ `005-amigos-ranking`), el contenido de `UsoScreen`, `CalendarioScreen`, `AmigosScreen` y la configuración de Modo Focus (cada una en su propia subdivisión), aunque la navegación inferior sí referencia sus pestañas como destinos.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Usar el launcher como pantalla de inicio (Priority: P1)

Como adolescente, quiero que esta app reemplace la pantalla de inicio de mi teléfono y poder abrir cualquier app instalada desde HomeScreen, para que el control de uso conviva con el uso normal del teléfono sin fricción.

**Why this priority**: Es la función base que hace viable todo lo demás: si el launcher no es usable como pantalla de inicio, ningún otro requisito (de esta o de las otras 4 subdivisiones) tiene efecto práctico.

**Independent Test**: Puede probarse instalando el launcher, fijándolo como predeterminado, y verificando que HomeScreen se muestra al presionar el botón de inicio, con saludo, tarjetas de aviso de ejemplo y acceso a abrir cualquier app instalada (incluyendo apps instaladas/desinstaladas después). No requiere que `UsoScreen`, `CalendarioScreen` ni `AmigosScreen` tengan contenido real — basta con que esas pestañas existan como destinos de navegación vacíos o con fakes mínimos.

**Acceptance Scenarios**:

1. **Given** el launcher está instalado, **When** el adolescente lo selecciona como launcher predeterminado, **Then** el sistema operativo lo usa como pantalla de inicio.
2. **Given** HomeScreen está configurada como launcher predeterminado, **When** el adolescente presiona el botón de inicio del teléfono, **Then** HomeScreen se muestra en menos de 1 segundo.
3. **Given** HomeScreen está abierta, **When** se carga, **Then** muestra un saludo con el nombre del usuario, tarjetas de aviso (ej. app cerca del límite, sugerencia de activar Modo Focus — contenido real provisto por `002`/`003`, pero la tarjeta en sí es responsabilidad de esta pantalla) y accesos a redes sociales y demás apps.
4. **Given** el adolescente instala o desinstala una app del sistema, **When** vuelve a la sección "Apps" de HomeScreen, **Then** la lista refleja esa instalación o desinstalación.
5. **Given** el adolescente toca una app en la sección "Apps" de HomeScreen, **When** la app no está bloqueada ni excede su límite (verificación delegada a `002`/`003` cuando existan), **Then** la app se abre normalmente.
6. **Given** HomeScreen está abierta, **When** el adolescente toca el botón arriba a la derecha, **Then** navega a CalendarioScreen (pantalla provista por `004-calendario`; esta especificación solo define el botón y la navegación).
7. **Given** el adolescente está en cualquier pestaña, **When** toca una de las 4 pestañas de la barra inferior (Home, Uso, Amigos, Ajustes), **Then** navega a esa pantalla (el contenido de Uso y Amigos lo proveen `002` y `005` respectivamente).

---

### User Story 2 - Entender y conceder permisos sin que la app se rompa (Priority: P1)

Como adolescente, quiero que la app me explique en lenguaje claro por qué necesita cada permiso y qué pasa si no lo doy, para decidir con confianza y seguir usando el resto de la app aunque no otorgue todos los permisos.

**Why this priority**: Es condición necesaria para que las funciones de todas las demás subdivisiones (medición de uso, bloqueo, calendario, ranking) operen sin fallas. Se eleva a P1 en esta subdivisión porque, al ser la base, debe existir desde el primer incremento entregable.

**Independent Test**: Puede probarse simulando la ausencia o revocación de cada permiso uno a la vez y verificando que solo la función dependiente de ese permiso se deshabilita con un aviso claro y un acceso directo para concederlo, mientras el resto de la app (incluido abrir apps) sigue funcionando. Los permisos de calendario (`004`) y notificaciones de límites (`002`) se listan aquí aunque su función concreta no exista todavía en esta subdivisión; `PermisosScreen` debe poder mostrarlos igual, con la función asociada marcada como "no disponible en esta versión" si corresponde al orden de entrega real.

**Acceptance Scenarios**:

1. **Given** el adolescente llega a una función que requiere un permiso no concedido, **When** se le solicita, **Then** ve una explicación en lenguaje claro de para qué se usa ese permiso antes de que el sistema operativo pida la autorización.
2. **Given** un permiso fue denegado o revocado, **When** el adolescente usa la función que depende de él, **Then** esa función específica se deshabilita con un aviso y un acceso directo para concederlo, sin cerrar ni romper la app.
3. **Given** cualquier permiso falta, **When** el adolescente intenta abrir una app desde HomeScreen, **Then** la apertura de apps sigue funcionando siempre.

---

### User Story 3 - Ajustar preferencias generales y borrar mis datos locales (Priority: P2)

Como adolescente, quiero activar o desactivar notificaciones, recordatorios y el tema claro/oscuro, y poder borrar mis datos guardados en el dispositivo cuando quiera, para tener control sobre la app y mi privacidad.

**Why this priority**: Mejora la experiencia y la confianza del usuario desde el primer incremento, pero no es indispensable para que `HomeScreen` y `PermisosScreen` (P1 de esta subdivisión) funcionen.

**Independent Test**: Puede probarse activando y desactivando cada interruptor en AjustesScreen, reiniciando la app (simulado) y verificando que los valores persisten; y ejecutando "Borrar mis datos" contra un fake de almacenamiento local, verificando que se limpia tras la confirmación. No depende de Firebase ni de que `005-amigos-ranking` esté implementada: si existe, su borrado en la nube se orquesta por separado (ver `005`).

**Acceptance Scenarios**:

1. **Given** el adolescente cambia un interruptor (notificaciones, recordatorios o tema), **When** reinicia la app, **Then** el valor configurado persiste.
2. **Given** el adolescente toca "Borrar mis datos", **When** confirma la acción, **Then** se elimina su historial, límites, horarios y configuración almacenados localmente en el dispositivo.
3. **Given** el adolescente no confirma la acción de borrado, **When** cancela el diálogo de confirmación, **Then** ningún dato se elimina.
4. **Given** `005-amigos-ranking` está implementada y el usuario tiene datos en Firebase, **When** confirma "Borrar mis datos", **Then** el borrado local definido aquí se complementa con el borrado remoto definido en `005` (orquestación conjunta, ver Dependencias).

---

### Edge Cases

- ¿Qué pasa si el adolescente intenta abrir una app de emergencias, teléfono o ajustes del sistema? Esas apps nunca se bloquean, sin excepción — esta regla se define aquí como base aunque el mecanismo de bloqueo por límite/Focus se implemente en `002`/`003`.
- ¿Qué pasa si el adolescente desinstala una app? HomeScreen refleja la desinstalación inmediatamente en la sección "Apps", sin reinicio de la app.
- ¿Qué pasa si una pestaña de la barra inferior (Uso, Amigos) todavía no tiene su subdivisión implementada? Debe mostrar un estado "no disponible" o un fake mínimo, nunca un crash o pantalla en blanco sin explicación.

## Requirements *(mandatory)*

### Functional Requirements

**Launcher e inicio (HomeScreen)**

- **FR-001**: El sistema MUST permitir fijarse como launcher predeterminado del dispositivo, reemplazando la pantalla de inicio del sistema operativo.
- **FR-002**: HomeScreen MUST mostrar un saludo con el nombre del usuario.
- **FR-003**: HomeScreen MUST mostrar tarjetas de aviso contextuales (el contenido real de las tarjetas depende de datos provistos por `002-uso-y-limites` y `003-modo-focus`; esta especificación define el slot de presentación y su comportamiento cuando no hay avisos).
- **FR-004**: HomeScreen MUST mostrar accesos directos a redes sociales y a las demás apps instaladas.
- **FR-005**: La sección "Apps" de HomeScreen MUST permitir abrir cualquier app instalada en el dispositivo y MUST reflejar instalaciones y desinstalaciones posteriores sin requerir reinicio de la app.
- **FR-006**: HomeScreen MUST mostrar un botón arriba a la derecha que navegue a CalendarioScreen (pantalla provista por `004-calendario`).
- **FR-007**: La apertura de apps desde HomeScreen MUST funcionar siempre, incluso si falta algún permiso no relacionado directamente con esa app.
- **FR-007a**: El sistema MUST proveer una barra de navegación inferior con 4 pestañas (Home, Uso, Amigos, Ajustes); el contenido de las pestañas Uso y Amigos es responsabilidad de `002-uso-y-limites` y `005-amigos-ranking` respectivamente.

**Permisos**

- **FR-039**: El sistema MUST explicar en lenguaje claro, antes de solicitarlo, por qué necesita cada permiso sensible: estadísticas de uso, superposición sobre otras apps, calendario (lectura y escritura), notificaciones, acceso a internet y launcher predeterminado. (Los permisos de estadísticas de uso/superposición se usan en `002`/`003`; el de calendario en `004`; el de internet en `005`; esta especificación los lista todos en `PermisosScreen` independientemente de qué subdivisión los consuma primero.)
- **FR-040**: Si un permiso falta o es revocado, el sistema MUST deshabilitar únicamente la función que depende de ese permiso, mostrando un aviso claro y un acceso directo para concederlo, sin cerrar ni interrumpir el resto de la app.

**Ajustes generales (parte local)**

- **FR-037**: AjustesScreen MUST ofrecer interruptores de notificaciones, recordatorios y tema claro/oscuro, cuyo valor MUST persistir tras reiniciar la app.
- **FR-038a**: AjustesScreen MUST ofrecer la opción "Borrar mis datos", que tras confirmación MUST eliminar el historial, límites, horarios y configuración almacenados **localmente** en el dispositivo. (El borrado de datos en Firebase se especifica en `005-amigos-ranking`, FR-038b, y se orquesta junto con esta acción cuando ambas subdivisiones están implementadas.)

**Diseño visual**

- **FR-TOK-01**: El sistema MUST definir un único sistema de tokens de diseño (colores, tipografía, espaciados, radios, elevaciones) extraído de Figma, en un solo lugar del tema de la app. Prohibido usar valores hardcodeados en las pantallas, incluidas las de las otras 4 subdivisiones.
- **FR-TOK-02**: Los componentes reutilizables de Figma (tarjetas, barras de progreso, deslizadores, pestañas) MUST implementarse como componentes reutilizables en código, disponibles para su uso por las demás subdivisiones.

**Estados de pantalla**

- **FR-041a**: HomeScreen y PermisosScreen MUST contemplar los estados: cargando, con datos, vacío, error y sin permiso, según corresponda.

### Key Entities

- **AppInstalada**: Representa una aplicación instalada en el dispositivo; incluye su identificador de paquete, nombre visible, ícono y si está marcada como red social. Entidad base reutilizada por `002` y `003`.
- **EstadoPermiso**: Representa si un permiso sensible está concedido, denegado o revocado, y qué función depende de él. Entidad base reutilizada por todas las demás subdivisiones.
- **PreferenciasUsuario**: Representa la configuración general persistida localmente: notificaciones, recordatorios y tema claro/oscuro.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: HomeScreen se muestra en menos de 1 segundo tras presionar el botón de inicio del teléfono.
- **SC-005**: Ninguna app de emergencias, teléfono o ajustes del sistema queda bloqueada en ningún escenario de prueba.
- **SC-006**: Ante la ausencia o revocación de cualquier permiso sensible, el adolescente puede seguir abriendo apps desde HomeScreen sin interrupciones ni cierres inesperados de la aplicación.
- **SC-008a**: La carga de la lista de apps no introduce caídas de fluidez perceptibles (bloqueos del hilo de interfaz) en ningún escenario de prueba.
- **SC-TOK-01**: El 100% de los valores visuales (color, tipografía, espaciado, radio, elevación) usados en cualquier pantalla de cualquier subdivisión provienen del tema único, sin valores hardcodeados.

## Assumptions

- Versión mínima soportada: Android 10, según decisión ya tomada por el equipo (aplica a todas las subdivisiones).
- PermisosScreen no tiene frame de Figma aún; esta especificación define su comportamiento funcional y su contrato de pantalla de forma descriptiva.
- Las dos tarjetas superiores de AjustesScreen mencionadas en el diseño original, cuyo contenido no está definido (perfil, apps favoritas u otras), se tratan como contenido pendiente de diseño y no se especifican como requisitos funcionales en esta versión.
- El idioma de la interfaz es español, con todos los textos en recursos de strings (aplica a todas las subdivisiones).

## Screen Contracts *(descriptive only — no implementation)*

> Por el Principio II de la constitución del proyecto, este contrato debe acordarse entre frontend y backend antes de implementar cualquiera de los dos lados.

### HomeScreen

- **HomeUiState** (inmutable), con sus variantes:
  - *Cargando*: sin datos aún disponibles para mostrar.
  - *ConDatos*: nombre del usuario, lista de tarjetas de aviso (puede estar vacía u obtenida de un fake mientras `002`/`003` no estén implementadas), lista de accesos a redes sociales, lista de apps disponibles en la sección "Apps".
  - *Vacío*: no aplica a la sección principal (siempre hay apps instaladas), pero la lista de tarjetas de aviso puede estar vacía.
  - *Error*: no se pudo cargar la información necesaria (ej. lista de apps).
  - *SinPermiso*: alguna función depende de un permiso no concedido, mostrando qué función está afectada.
- **Acciones de usuario**: abrir una app de la sección "Apps"; tocar una tarjeta de aviso; navegar a CalendarioScreen; navegar a cualquiera de las 4 pestañas de la barra inferior.
- **HomeViewModel (interfaz pública descriptiva)**: exponer el `HomeUiState` observable; recibir la acción de abrir una app por su identificador; recibir la acción de navegar al calendario; recibir la acción de interactuar con una tarjeta de aviso; solicitar una actualización de la lista de apps ante cambios de instalación/desinstalación.

### PermisosScreen *(sin frame de Figma aún)*

- **PermisosUiState** (inmutable), con sus variantes:
  - *Cargando*: estado de los permisos aún no evaluado.
  - *ConDatos*: lista de permisos sensibles con su explicación en lenguaje claro y su estado actual (concedido/denegado).
  - *Vacío*: no aplica.
  - *Error*: no se pudo consultar el estado de los permisos.
  - *SinPermiso*: no aplica (esta pantalla existe para gestionar permisos).
- **Acciones de usuario**: solicitar la concesión de un permiso específico; abrir la configuración del sistema para un permiso revocado.
- **PermisosViewModel (interfaz pública descriptiva)**: exponer el `PermisosUiState` observable; recibir la acción de solicitar un permiso; recibir la acción de abrir ajustes del sistema para un permiso.

### AjustesScreen *(parte local — el deslizador de límites se especifica en 002-uso-y-limites)*

- **AjustesUiState** (inmutable), con sus variantes relevantes a esta subdivisión:
  - *Cargando*: preferencias aún no disponibles.
  - *ConDatos*: interruptores de preferencias (notificaciones, recordatorios, tema). (El resto de los campos de `ConDatos` — apps de ejemplo, "Ver más apps" — se define en `002-uso-y-limites`, ya que ambas subdivisiones comparten esta misma pantalla y deben acordar un único `AjustesUiState` combinado al integrarse.)
  - *Error*: no se pudieron cargar las preferencias.
- **Acciones de usuario**: cambiar un interruptor de preferencia; tocar "Borrar mis datos"; confirmar o cancelar el borrado de datos.
- **AjustesViewModel (interfaz pública descriptiva)**: exponer el `AjustesUiState` observable; recibir la acción de cambiar una preferencia; recibir la acción de solicitar borrado de datos; recibir la acción de confirmar el borrado (orquesta borrado local; delega en `005` si corresponde borrado remoto).

> **Nota de integración entre subdivisiones**: `AjustesScreen` es compartida entre `001-base-launcher` (interruptores, borrado local) y `002-uso-y-limites` (deslizadores de límite, "Ver más apps"). Ambas especificaciones deben acordar un `AjustesUiState` único combinado antes de implementar la UI final, según el Principio II de la constitución.

## Dependencias con otras subdivisiones

- Ninguna subdivisión es prerrequisito de esta.
- `002-uso-y-limites`, `003-modo-focus`, `004-calendario` y `005-amigos-ranking` dependen de que existan: `HomeScreen` (para tarjetas de aviso y navegación), la barra de navegación inferior, el tema de tokens, y `PermisosScreen`.
- El contrato de `AjustesUiState` debe completarse en conjunto con `002-uso-y-limites` antes de implementar la UI final de esa pantalla compartida.
- El flujo de "Borrar mis datos" debe completarse en conjunto con `005-amigos-ranking` (FR-038b) antes de implementar la UI final de ese botón, si ambas subdivisiones ya están en desarrollo.
