# Feature Specification: Inicio y Registro de Sesión

**Feature Branch**: `006-inicio-registro-sesion`

**Created**: 2026-10-29

**Status**: Draft

**Input**: User description: "Desarrollar el inicio y registro de sesión del launcher para Android dirigido a adolescentes (13 a 17 años): crear cuenta, iniciar y cerrar sesión, recuperar contraseña y eliminar cuenta, sin que las funciones locales dependan de la cuenta."

## Alcance de esta especificación

Cubre la cuenta del usuario: registro, inicio y cierre de sesión, recuperación de acceso, eliminación de cuenta y su integración mínima con HomeScreen, AjustesScreen y AmigosScreen. Cumple los Principios X y XV de la constitución (v3.0.0).

**Pantallas nuevas (pendientes de diseño, sin frame de Figma)**: InicioSesionScreen, RegistroScreen, RecuperarContrasenaScreen.

**Pantallas existentes modificadas (solo lo indicado)**: HomeScreen (saludo), AjustesScreen (sección "Cuenta"), AmigosScreen (estado "sin sesión").

**Fuera de alcance inicial**: control parental y cuentas de padres/madres; verificación de identidad con documentos; inicio de sesión con redes sociales o con la cuenta de Google del teléfono; sincronización de límites, uso o configuración entre dispositivos; iOS y tablets.

## Clarifications

### Session 2026-10-29

- Q: ¿Cómo se autoriza la cuenta de 13 a 15 años? → A: No es necesaria una autorización (anula la opción B de la ronda anterior).
- Q: ¿Debe confirmarse el correo antes de usar la cuenta? → A: No (A7 confirmada).

### Session 2026-11-02

- Q: ¿Se acepta una eliminación recuperable por etapas ante interrupciones? → A: Sí. Se bloquean las funciones online durante el borrado, se reanuda al reconectar y abrir la app y solo se confirma el éxito al terminar. Puede pedirse reautenticación para completar el último paso.
## User Scenarios & Testing *(mandatory)*

### User Story 1 - Crear una cuenta (Priority: P1)

Al abrir el launcher por primera vez, la persona adolescente elige "Registrarme", completa el formulario y al terminar queda con la cuenta creada y la sesión iniciada.

**Why this priority**: Sin registro no existe identidad para el ranking ni saludo personalizado; es la base de todo lo demás.

**Independent Test**: Con datos válidos en RegistroScreen, la cuenta se crea y se llega a HomeScreen con la sesión iniciada; con datos inválidos, cada campo muestra su error.

**Acceptance Scenarios**:

1. **Given** el formulario vacío, **When** completo nombre, apellido, username disponible, género, país, fecha de nacimiento que da entre 13 y 17 años, correo válido, contraseña y confirmación iguales, **Then** la cuenta se crea y la sesión queda iniciada.
2. **Given** un campo obligatorio vacío, **When** intento registrarme, **Then** se muestra un error amable junto a ese campo y no se crea la cuenta.
3. **Given** una fecha de nacimiento que da menos de 13 o más de 17 años (o una fecha futura), **When** valido el campo, **Then** se muestra un error amable junto a la fecha y no se avanza.
4. **Given** una contraseña y una confirmación distintas, **When** valido, **Then** se muestra el error en la confirmación sin enviar nada a la red.
5. **Given** un username ya usado, **When** lo valido, **Then** se indica que no está disponible y se permite cambiarlo.
6. **Given** un correo con formato inválido, **When** valido, **Then** se muestra el error junto al correo.

---

### User Story 2 - Usar el launcher sin cuenta (Priority: P1)

La persona que elige "Continuar sin cuenta" usa abrir apps, uso, límites, Modo Focus y calendario con normalidad. En HomeScreen ve un saludo neutro y en AmigosScreen una invitación a iniciar sesión.

**Why this priority**: Es una regla constitucional (Principio XV.f); la cuenta nunca puede bloquear el launcher.

**Independent Test**: Sin sesión, recorrer todas las funciones locales sin errores ni bloqueos; AmigosScreen muestra el estado "sin sesión".

**Acceptance Scenarios**:

1. **Given** primer arranque, **When** elijo "Continuar sin cuenta", **Then** llego a HomeScreen con saludo neutro y todas las funciones locales operativas.
2. **Given** sin sesión, **When** abro AmigosScreen, **Then** veo solo una invitación a iniciar sesión con acceso a InicioSesionScreen y la app no falla.
3. **Given** sin sesión y sin conexión, **When** uso el launcher, **Then** el comportamiento es idéntico al de con conexión.

---

### User Story 3 - Iniciar sesión y mantenerla (Priority: P1)

La persona con cuenta ingresa con correo y contraseña y la sesión se mantiene, incluso tras reiniciar el teléfono, hasta que la cierre.

**Why this priority**: Sin inicio de sesión persistente, la cuenta no es utilizable en el uso diario.

**Independent Test**: Iniciar sesión, reiniciar el teléfono y comprobar que HomeScreen sigue mostrando el nombre de la cuenta.

**Acceptance Scenarios**:

1. **Given** credenciales correctas, **When** inicio sesión, **Then** llego a HomeScreen con el saludo personalizado.
2. **Given** credenciales incorrectas o cuenta inexistente, **When** inicio sesión, **Then** veo el mismo mensaje genérico amable sin revelar si la cuenta existe.
3. **Given** sesión iniciada, **When** reinicio el teléfono y abro el launcher, **Then** la sesión sigue abierta.
4. **Given** sin conexión, **When** intento iniciar sesión, **Then** se muestra el estado "sin conexión" y la app no falla.

---

### User Story 4 - Recuperar el acceso (Priority: P2)

Si olvido mi contraseña, la restablezco de forma segura desde RecuperarContrasenaScreen, accesible desde InicioSesionScreen.

**Why this priority**: Evita perder la cuenta, pero no bloquea el uso del launcher.

**Independent Test**: Solicitar la recuperación con un correo y verificar el mensaje de confirmación genérico.

**Acceptance Scenarios**:

1. **Given** InicioSesionScreen, **When** elijo "Olvidé mi contraseña", **Then** accedo a RecuperarContrasenaScreen.
2. **Given** un correo ingresado, **When** solicito la recuperación, **Then** veo el mismo mensaje de confirmación exista o no la cuenta.
3. **Given** un correo con formato inválido, **When** solicito, **Then** se muestra el error junto al campo.

---

### User Story 5 - Gestionar mi cuenta desde Ajustes (Priority: P2)

En AjustesScreen, sección "Cuenta", veo mi nombre y username, puedo cerrar sesión y eliminar mi cuenta con todos mis datos online, previa confirmación.

**Why this priority**: Control del usuario sobre sus datos; exigido por el Principio X por tratarse de menores.

**Independent Test**: Cerrar sesión y verificar que el launcher sigue operativo; eliminar la cuenta y verificar que no se puede volver a ingresar con ella.

**Acceptance Scenarios**:

1. **Given** sesión iniciada, **When** abro la sección "Cuenta", **Then** veo mi nombre y mi username.
2. **Given** sesión iniciada, **When** cierro sesión, **Then** vuelvo al estado sin cuenta y los datos locales se conservan.
3. **Given** sesión iniciada, **When** elijo eliminar la cuenta y confirmo, **Then** se borran la cuenta y todos mis datos online y quedo sin sesión.
4. **Given** el diálogo de confirmación, **When** cancelo, **Then** no se borra nada.
5. **Given** sin conexión, **When** intento eliminar la cuenta, **Then** se informa que no se pudo completar y no se confirma el éxito; si el borrado ya comenzó, queda en eliminación recuperable y se reanuda al reconectar.

---

### User Story 6 - Saludo personalizado y presencia en Amigos (Priority: P3)

HomeScreen saluda con el nombre de la cuenta; AmigosScreen, con sesión, me identifica y me muestra a los demás solo por su username.

**Why this priority**: Es el beneficio visible de tener cuenta, pero depende de las historias anteriores.

**Independent Test**: Con sesión, el saludo muestra el nombre; ninguna pantalla muestra a otros usuarios más que su username.

**Acceptance Scenarios**:

1. **Given** sesión iniciada, **When** abro HomeScreen, **Then** el saludo incluye mi nombre.
2. **Given** sin sesión, **When** abro HomeScreen, **Then** el saludo es neutro.
3. **Given** sesión iniciada, **When** veo a otros usuarios en AmigosScreen, **Then** solo se muestra su username.

---

### Edge Cases

- Cierre de la app o pérdida de conexión durante el registro: no queda una cuenta a medias visible ni se pierden los datos ya tipeados en pantalla.
- Dos personas eligen el mismo username a la vez: la segunda recibe error de no disponible al confirmar, aunque la validación previa lo haya aceptado.
- Persona que cumple 18 años con la cuenta ya creada: se mantiene la cuenta; el rango solo se valida al registrarse.
- Fecha de nacimiento en el límite (cumple 13 o 18 hoy): se calcula por años cumplidos a la fecha del registro.
- Correo ya registrado: el mensaje se redacta de forma neutra para no facilitar deducir cuentas existentes.
- Sesión caducada o revocada con el launcher abierto: el launcher pasa al estado sin cuenta sin cerrarse ni afectar las funciones locales (ver ambigüedad A9).
- Rotación de pantalla o proceso eliminado a mitad del formulario: nunca se conserva la contraseña en almacenamiento persistente.
- Fuente grande del sistema: los formularios siguen siendo usables y no se cortan los mensajes de error.
- Intentos repetidos de inicio de sesión fallidos: se informa con amabilidad de que debe esperar antes de reintentar.
- Eliminación de cuenta interrumpida: el borrado es recuperable por etapas; se bloquean las funciones online y se reanuda al reconectar y abrir la app. Solo se confirma el éxito cuando se eliminan la cuenta y todos sus datos online. Puede requerirse volver a autenticar para finalizar; las funciones locales siguen disponibles.
- Cambio de cuenta en el mismo teléfono: al cerrar sesión no queda visible información de la cuenta anterior.

## Requirements *(mandatory)*

### Functional Requirements

**Registro (RegistroScreen)**

- **FR-001**: El sistema MUST pedir exactamente estos datos obligatorios: nombre, apellido, username, género, país, fecha de nacimiento, correo electrónico, contraseña y confirmación de contraseña; ningún otro dato personal.
- **FR-002**: El sistema MUST validar en el momento: campos completos, formato del correo, username disponible, contraseña igual a su confirmación y edad calculada entre 13 y 17 años cumplidos.
- **FR-003**: El sistema MUST mostrar errores claros y amables, en lenguaje simple, junto a cada campo afectado.
- **FR-004**: La confirmación de contraseña MUST validarse solo en el dispositivo y nunca enviarse.
- **FR-005**: Al finalizar el registro con éxito, el sistema MUST dejar la cuenta creada y la sesión iniciada.

**Inicio de sesión (InicioSesionScreen)**

- **FR-006**: El sistema MUST permitir iniciar sesión con correo y contraseña correspondientes a los registrados.
- **FR-007**: El sistema MUST mantener la sesión abierta tras reiniciar el teléfono hasta que el usuario la cierre.
- **FR-008**: Los errores de inicio de sesión MUST ser genéricos y no revelar si una cuenta existe.
- **FR-009**: InicioSesionScreen y RegistroScreen MUST poder alternarse entre sí.

**Recuperación (RecuperarContrasenaScreen)**

- **FR-010**: El sistema MUST permitir restablecer la contraseña de forma segura, accesible solo desde InicioSesionScreen.
- **FR-011**: La respuesta a la solicitud de recuperación MUST ser la misma exista o no la cuenta.

**Cuenta (AjustesScreen)**

- **FR-012**: La sección "Cuenta" MUST mostrar nombre y username y permitir cerrar sesión.
- **FR-013**: El sistema MUST permitir eliminar la cuenta y todos sus datos online, previa confirmación explícita. Si se interrumpe, MUST conservar un progreso recuperable, bloquear las funciones online y reanudar al reconectar y abrir la app, sin confirmar éxito hasta completar el borrado. Si se requiere acceso reciente, MUST solicitar reautenticación sin persistir la contraseña.
- **FR-014**: Cerrar sesión o eliminar la cuenta MUST NOT borrar ni alterar los datos locales (uso, límites, horarios, configuración).

**Integración y navegación**

- **FR-015**: Al abrir el launcher por primera vez, el sistema MUST ofrecer iniciar sesión, registrarse o continuar sin cuenta.
- **FR-016**: HomeScreen MUST mostrar el nombre de la cuenta si hay sesión y un saludo neutro si no la hay.
- **FR-017**: AmigosScreen MUST exigir sesión; sin sesión MUST mostrar su estado "sin sesión" con acceso a InicioSesionScreen y sin fallar.
- **FR-018**: Hacia otros usuarios el sistema MUST mostrar solo el username; nombre, apellido, género, país, edad y correo son privados.
- **FR-019**: Abrir apps, uso, límites, Modo Focus y calendario MUST funcionar sin cuenta y sin conexión.

**Estados y contrato**

- **FR-020**: Cada pantalla MUST contemplar los estados cargando, con datos, vacío, error y sin conexión; los formularios además MUST contemplar la validación por campo.
- **FR-021**: Cada pantalla MUST poder mostrarse con datos falsos en todos sus estados antes de integrar el backend real.

### Non-Functional Requirements

- **NFR-001 (Usabilidad)**: Teclado adecuado por campo (correo, texto, numérico), opción de mostrar u ocultar la contraseña, mensajes en lenguaje simple y tono que acompaña, sin culpar.
- **NFR-002 (Accesibilidad)**: Soporte de fuentes grandes del sistema, contraste suficiente, tamaños táctiles adecuados y todos los textos en recursos de strings.
- **NFR-003 (Seguridad)**: La contraseña se gestiona solo con Firebase Authentication y nunca se guarda en texto plano, en la base de datos, en el dispositivo ni en logs.
- **NFR-004 (Privacidad de menores)**: Solo se recogen los datos definidos en FR-001; sin analítica ni publicidad de terceros; sin patrones oscuros.
- **NFR-005 (Performance)**: El inicio de sesión no bloquea el hilo principal ni retrasa la apertura de HomeScreen.
- **NFR-006 (Arquitectura)**: La UI solo conoce el ViewModel y el UiState de su pantalla y nunca accede a Firebase; Firebase Authentication y el perfil quedan detrás de interfaces de repositorio distintas (autenticación y perfil).
- **NFR-007 (Plataforma)**: Android 10 o superior.
- **NFR-008 (Testing)**: Cada validación de FR-002 tiene criterio de aceptación verificable y cada UiState tiene vista previa por estado.

### Ambigüedades abiertas

Las decisiones A1 a A11 están resueltas; solo queda pendiente la revisión legal indicada en A3.

- **A1 (resuelta)**: Se acepta cualquier correo electrónico válido, no solo @gmail.com. **Alineación constitucional**: XV.a y XV.b enmendados a correo electrónico en v3.0.0 (2026-11-02).
- **A2 (resuelta)**: Se pide la fecha de nacimiento; la edad se calcula a partir de ella y debe estar entre 13 y 17 años cumplidos a la fecha del registro. **Alineación constitucional**: XV.a, XV.d y XV.e enmendados en v3.0.0 (2026-11-02): fecha de nacimiento privada y edad calculada al registrarse.
- **A3 (resuelta)**: No se exige autorización de un adulto; la edad se autodeclara mediante la fecha de nacimiento (sin verificación documental, fuera de alcance). Queda pendiente la revisión con la normativa de datos personales aplicable.
- **A4 (resuelta)**: Género: opciones cerradas (femenino, masculino, otro) más "prefiero no decir"; País: lista cerrada. Ambos campos requieren elegir una opción.
- **A5 (resuelta)**: Username: 3 a 20 caracteres, letras minúsculas, números, punto y guion bajo; único; no editable tras el registro; es el identificador visible para otros usuarios. El username no se usa para agregar amigos; eso sigue por código de grupo (spec 005).
- **A6 (resuelta)**: Contraseña: mínimo 8 caracteres, con letras y números.
- **A7 (resuelta)**: Verificación de correo: no obligatoria para usar la cuenta en esta versión.
- **A8 (resuelta)**: Recuperación: por enlace enviado al correo; sin acceso al correo no hay recuperación en esta versión (no hay control parental ni soporte manual).
- **A9 (resuelta)**: Sesión: sin caducidad propia; si se revoca o invalida con el launcher abierto, se pasa a sin cuenta con un aviso amable.
- **A10 (resuelta)**: Cuenta eliminada: desaparece del ranking de sus amigos sin dejar rastro identificable.
- **A11 (resuelta)**: Edición: en esta versión no se editan nombre, username ni contraseña desde AjustesScreen; la contraseña se cambia mediante la recuperación.

### Key Entities

- **Cuenta**: identidad autenticable del usuario (correo electrónico y credencial gestionada por Firebase Authentication; la credencial nunca es accesible a la app).
- **Perfil**: nombre, apellido, username, género, país y fecha de nacimiento. Solo el username es público; el resto es privado.
- **Sesión**: estado de autenticación actual (con sesión, sin sesión, revocada).

## Screen Contracts *(descriptive only — no implementation)*

Todas las pantallas siguen la nomenclatura única (Principio III): frame Figma = pantalla = ViewModel = UiState.

### InicioSesionScreen / InicioSesionViewModel / InicioSesionUiState *(frame pendiente)*

- **Estados**: cargando (autenticando); con datos (formulario con correo y contraseña, mostrar/ocultar contraseña); vacío (formulario inicial); error (credenciales incorrectas genéricas o fallo inesperado); sin conexión; validación por campo.
- **Acciones**: cambiar correo, cambiar contraseña, alternar mostrar contraseña, iniciar sesión, ir a RegistroScreen, ir a RecuperarContrasenaScreen, continuar sin cuenta.
- **ViewModel**: expone el UiState, valida campos, delega la autenticación en el repositorio de autenticación y notifica el resultado; nunca expone la contraseña en el UiState más allá del campo en edición.

### RegistroScreen / RegistroViewModel / RegistroUiState *(frame pendiente)*

- **Estados**: cargando (creando cuenta o comprobando username); con datos (formulario completo con errores por campo); vacío (formulario inicial); error (fallo al registrar); sin conexión; validación por campo (nombre, apellido, username, género, país, fecha de nacimiento, correo, contraseña, confirmación).
- **Acciones**: editar cada campo, elegir género, país y fecha de nacimiento, alternar mostrar contraseña, comprobar username, registrarse, ir a InicioSesionScreen.
- **ViewModel**: valida localmente (incluida la confirmación), consulta disponibilidad de username y crea cuenta y perfil mediante los repositorios de autenticación y de perfil.

### RecuperarContrasenaScreen / RecuperarContrasenaViewModel / RecuperarContrasenaUiState *(frame pendiente)*

- **Estados**: cargando (enviando); con datos (formulario con correo); vacío; error; sin conexión; confirmación genérica de envío; validación del correo.
- **Acciones**: editar correo, solicitar recuperación, volver a InicioSesionScreen.
- **ViewModel**: valida el formato y solicita la recuperación al repositorio de autenticación, mostrando siempre la misma respuesta.

### HomeScreen (modificada)

- **Agrega**: campo de nombre para el saludo en HomeUiState (vacío = saludo neutro).
- **Acciones nuevas**: ninguna. HomeViewModel observa el estado de sesión del repositorio sin bloquear la apertura.

### AjustesScreen (modificada)

- **Agrega**: sección "Cuenta" en AjustesUiState con estados sin sesión (invitación a iniciar sesión), con datos (nombre y username), cargando (cerrando sesión o eliminando), error y sin conexión; diálogo de confirmación de eliminación.
- **Acciones nuevas**: cerrar sesión, solicitar eliminar cuenta, confirmar eliminación, cancelar, ir a InicioSesionScreen.

### AmigosScreen (modificada)

- **Agrega**: estado "sin sesión" en AmigosUiState con invitación y acción para ir a InicioSesionScreen.
- **Acciones nuevas**: ir a iniciar sesión.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Una persona nueva completa el registro en menos de 3 minutos sin ayuda.
- **SC-002**: El 90% de las personas de prueba inicia sesión con éxito al primer intento con credenciales correctas.
- **SC-003**: Tras reiniciar el teléfono, el 100% de las sesiones abiertas siguen abiertas.
- **SC-004**: El 100% de las funciones locales (abrir apps, uso, límites, Modo Focus, calendario) opera sin cuenta y sin conexión.
- **SC-005**: HomeScreen abre sin demora perceptible, con y sin sesión.
- **SC-006**: Ningún dato privado (nombre, apellido, género, país, fecha de nacimiento, correo) aparece en pantallas visibles para otros usuarios.
- **SC-007**: Tras eliminar la cuenta, no queda ningún dato personal online de esa persona y no puede volver a ingresar con ella.
- **SC-008**: Cada mensaje de error de formulario es entendido sin ayuda por el 90% de las personas de prueba.

## Assumptions

- El público objetivo son adolescentes de 13 a 17 años en Android 10 o superior.
- Firebase se usa para el ranking y para la cuenta (Principio X), siempre detrás de repositorios.
- Los supuestos provisionales A4–A6 y A8–A11 rigen hasta ser confirmados; A7 está resuelta.
- AmigosScreen y su ranking (spec 005) ya existen; esta spec solo agrega su estado "sin sesión" y la identidad de usuario.
- La eliminación de datos online de la spec 005 se reutiliza o coordina con la eliminación de la cuenta.
- Dependencias: 001-base-launcher (HomeScreen), 005-amigos-ranking (AmigosScreen) y AjustesScreen existente.

