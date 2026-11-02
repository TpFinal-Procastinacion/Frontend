<!--
Sync Impact Report
Version change: 2.0.0 -> 3.0.0 (MAJOR: XV changes required account data
  and removes the Gmail-only restriction)
Modified: XV.a/b (any valid email, date of birth instead of stored age),
  XV.d (date of birth explicitly private), XV.e (age calculated at registration;
  self-declaration for ages 13-17, no adult authorization).
Added sections: none
Removed sections: none
Preserved: existing v2.0.0 amendments (IV, X, XV, technical restrictions).
Follow-up: legal review before publication; no placeholders deferred.
Temporary review report: remove before committing the constitution.
-->

# Launcher Anti-Adicción Constitution

## Core Principles

### I. La Especificación Manda
No se programa funcionalidad que no esté trazada a una historia de usuario o
requisito. Cada pantalla de Figma debe corresponder a al menos una historia de
usuario en la especificación. La implementación es siempre consecuencia de la
especificación, nunca al revés.

### II. Contrato Frontend-Backend Primero (NON-NEGOTIABLE)
El contrato entre frontend y backend se define en la especificación ANTES de
implementar cualquiera de los dos lados. El contrato consiste en:
- una clase `UiState` por pantalla (inmutable), cubriendo todos sus estados:
  cargando, con datos, vacío y error;
- las acciones de usuario por pantalla (clics, cambios de configuración, etc.);
- la interfaz pública del `ViewModel` de cada pantalla.

Cualquier cambio al contrato debe acordarse entre ambos desarrolladores y
reflejarse primero en la especificación, nunca directamente en el código.

### III. Nomenclatura Única
El nombre del frame en Figma, el nombre de la pantalla en la especificación y
el nombre de la clase de código deben coincidir exactamente (ej.: frame
"HomeScreen" → `HomeScreen` → `HomeViewModel` → `HomeUiState`). No se admiten
sinónimos ni variaciones entre las tres capas.

### IV. Separación de Responsabilidades
La arquitectura se divide en capas estrictas:
- **Dominio**: reglas de negocio (límites de uso, bloqueos, horarios, metas),
  sin dependencias de Android.
- **Datos/Infraestructura**: Room, SharedPreferences/DataStore, Firebase
  (solo cuenta y ranking, siempre detrás de interfaces de repositorio),
  UsageStatsManager, PackageManager, servicios del sistema.
- **Presentación**: ViewModels que exponen `UiState` (LiveData) y reciben
  acciones de usuario.
- **UI**: pantallas y componentes visuales, que SOLO conocen ViewModel y
  UiState.

La UI nunca accede directamente a la base de datos, repositorios, APIs del
sistema ni lógica de negocio. La UI no contiene reglas de negocio ni cálculos
de tiempo de uso. El backend no conoce ningún componente visual.

### V. Desarrollo Paralelo con Fakes
El frontend se desarrolla contra implementaciones falsas (fakes) de los
repositorios o ViewModels, con datos de ejemplo para cada estado (cargando,
vacío, error, con datos). El backend se prueba sin depender de la UI. La
integración consiste en reemplazar el fake por la implementación real, sin
modificar la UI.

### VI. Sistema de Diseño Único
El diseño visual sale de un único sistema de tokens (colores, tipografía,
espaciados, radios, elevaciones) extraído de Figma y definido en un solo lugar
del tema de la app. Prohibido usar valores hardcodeados en las pantallas. Los
componentes reutilizables de Figma se implementan como componentes
reutilizables en código.

### VII. Dominio Orientado a Objetos
El dominio se modela con orientación a objetos real. Evitar clases anémicas
cuando haya reglas claras. Usar enums o value objects para valores cerrados
(tipo de límite, estado de bloqueo, categoría de app, franja horaria). Evitar
lógica duplicada, métodos gigantes y uso innecesario de `instanceof`.

### VIII. Patrones de Diseño con Propósito
Aplicar patrones de diseño solo si simplifican el diseño. No forzar patrones
por moda o dogma; cada patrón usado debe justificar una reducción real de
complejidad.

### IX. Permisos Sensibles como Especificación
Los permisos sensibles (acceso a estadísticas de uso, superposición sobre
otras apps, servicio de accesibilidad, launcher predeterminado) se tratan como
parte de la especificación: cada uno tiene su flujo de pantalla, su
explicación al usuario en lenguaje claro y su comportamiento definido cuando es
denegado o revocado. Ninguna funcionalidad puede asumir que un permiso está
concedido.

### X. Privacidad y Ética (NON-NEGOTIABLE)
Los datos de uso detallado por app, los límites, los horarios y la
configuración se procesan y almacenan solo en el dispositivo. Firebase se usa
únicamente para (a) el ranking de AmigosScreen y (b) la cuenta del usuario
(autenticación y perfil). Al ranking solo se envían los datos mínimos
necesarios y nunca el detalle de uso por app. No se incluyen SDKs de analítica
ni publicidad sin una especificación aprobada. Los datos online se tratan con
especial cuidado por tratarse de menores de edad, y el usuario puede cerrar
sesión y eliminar su cuenta y todos sus datos online desde AjustesScreen. No
usar patrones oscuros ni mecánicas que fomenten el uso compulsivo. El tono de
la interfaz debe acompañar, no culpar ni castigar.

### XI. Rendimiento del Launcher
Un launcher es la pantalla de inicio, así que debe abrir al instante. La lista
de apps y las estadísticas de uso no se calculan en el hilo principal ni se
recalculan completas en cada recomposición o redibujado. El consumo de
batería de los servicios en segundo plano debe ser mínimo y justificado.

### XII. Testing Obligatorio
Toda regla de negocio importante debe tener tests unitarios (backend). Todo
`UiState` debe tener una vista previa o prueba de UI por cada estado
(frontend). El contrato se verifica con al menos una prueba de integración
por pantalla.

### XIII. Usabilidad y Accesibilidad
Tamaños táctiles adecuados, contraste suficiente, soporte de tamaños de
fuente del sistema y textos en recursos de strings (no hardcodeados). Las
acciones principales deben alcanzarse en pocos toques.

### XIV. Especificar Antes de Implementar
No implementar código durante las fases de especificación, aclaración,
checklist, planificación y generación de tareas. Solo crear o actualizar los
documentos correspondientes en esas fases.

### XV. Cuenta y Datos Personales (NON-NEGOTIABLE)
- a) La cuenta se crea con exactamente estos datos: nombre, apellido, nombre
  de usuario (username), género, país, fecha de nacimiento, correo electrónico
  válido de cualquier proveedor y contraseña. La edad se calcula, no se pide
  como dato adicional. No se piden ni almacenan otros datos personales sin
  una especificación aprobada.
- b) El inicio de sesión se hace con el correo electrónico y la contraseña.
  La verificación de correo no es obligatoria para usar la cuenta en esta versión.
- c) La contraseña y su confirmación se gestionan solo mediante Firebase
  Authentication. La contraseña nunca se guarda en texto plano ni en
  Firestore/Realtime Database, ni en el almacenamiento del dispositivo, ni en
  logs. La confirmación de contraseña se valida solo en el dispositivo y nunca
  se envía.
- d) Hacia otros usuarios (amigos, ranking) solo es visible el username.
  Nombre, apellido, género, país, fecha de nacimiento, edad calculada y correo
  son privados y nunca se
  muestran a otros usuarios.
- e) Al registrarse, la edad calculada por años cumplidos a partir de la
  fecha de nacimiento autodeclarada debe estar entre 13 y 17 años inclusive.
  No se exige autorización adulta ni verificación documental para ese rango.
  Cumplir 18 años después del registro no cancela la cuenta. Esta regla de
  producto no sustituye la revisión legal previa a la publicación.
- f) La cuenta es opcional para las funciones locales: abrir apps, uso,
  límites, Modo Focus y calendario deben funcionar sin sesión. La cuenta solo
  es necesaria para las funciones online (AmigosScreen).
- g) La UI nunca accede a Firebase Authentication ni a Firestore. Ambos quedan
  detrás de interfaces de repositorio (por ejemplo, un repositorio de
  autenticación y uno de perfil).

## Flujo de Trabajo entre Roles

El backend (lógica, datos, servicios del sistema) lo desarrolla una persona en
Java con Android Studio. El frontend se diseña en Figma y se traduce a código
con SDD (Spec-Driven Development). Ambas partes trabajan en paralelo y se
unen sin retrabajo gracias al contrato definido en el Principio II: mientras
el contrato de `UiState`/acciones/`ViewModel` no cambie, cualquiera de los dos
lados puede reimplementarse internamente sin romper al otro.

## Restricciones Técnicas

- Plataforma: Android nativo, backend en Java.
- Persistencia local (Room, SharedPreferences/DataStore) para todo el
  producto. Excepción: Firebase (Authentication y Firestore) exclusivamente
  para la cuenta y el ranking, bajo las condiciones de los Principios X y XV;
  ningún otro servidor externo.
- Prohibido incluir SDKs de analítica o publicidad sin especificación
  explícita y aprobada.
- Todo valor visual (color, tipografía, espaciado, radio, elevación) debe
  provenir del sistema de tokens de tema, nunca hardcodeado en pantallas.

## Governance

Esta constitución tiene precedencia sobre cualquier otra práctica, guía o
preferencia individual de implementación. Toda especificación, plan de
implementación, lista de tareas y pull request debe verificar cumplimiento de
estos principios antes de avanzar de fase.

Cualquier excepción a un principio (especialmente los marcados como
NON-NEGOTIABLE) debe documentarse explícitamente en el documento de
especificación o plan correspondiente, con justificación y aprobación de
ambos desarrolladores (frontend y backend).

Las enmiendas a esta constitución requieren: documentación del cambio
propuesto, acuerdo explícito entre ambos desarrolladores, y actualización de
la versión y fechas abajo. El aumento de versión sigue semver: MAJOR para
eliminaciones o redefiniciones incompatibles de principios, MINOR para
agregar principios o secciones nuevas, PATCH para aclaraciones y correcciones
de redacción que no cambian el significado.

**Version**: 3.0.0 | **Ratified**: 2026-10-01 | **Last Amended**: 2026-11-02
