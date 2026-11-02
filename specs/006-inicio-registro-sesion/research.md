# Research: Inicio y Registro de Sesión

Fecha: 2026-11-02. Investigación de documentación oficial y código del repositorio; no se consultó ni modificó un proyecto Firebase remoto.

## 1. Plataforma y arquitectura

**Decision**: continuar el módulo Android `app/`; Java 17 en nuevos puertos/reglas de dominio, Kotlin/Compose en presentación existente. Firebase Auth y Firestore ya están declarados en app/build.gradle.kts. Reutilizar LiveData y LauncherTokens.

**Rationale**: constitución IV, VI y restricciones técnicas; no hay razón para reescribir las features existentes ni usar el subproyecto React.

**Alternatives considered**: app React/web o migración global de Kotlin a Java: fuera de alcance.

## 2. Cuenta, persistencia y correo

**Decision**: email/password de cualquier proveedor; observar sesión del SDK, sin guardar contraseña ni tokens propios; no bloquear por emailVerified. Una identidad anónima antigua no equivale a cuenta registrada. No introducir caducidad propia.

**Rationale**: decisiones A1/A7/A9 y comportamiento de Firebase. currentUser puede existir aunque el token ya no sea válido; una revocación confirmada invalida presentación y listeners online, sin interrumpir el launcher. La falta de red por sí sola no equivale a revocación.

**Alternatives considered**: Google Sign-In, verificación obligatoria y sesión propia: contradicen alcance.

**Sources**: [Gestión Android de usuarios](https://firebase.google.com/docs/auth/android/manage-users), [Ciclo de usuarios](https://firebase.google.com/docs/auth/users/).

## 3. Recuperación y enumeración

**Decision**: enlace de recuperación al correo con respuesta genérica; protección de enumeración configurada y probada en el entorno de integración. No consultar métodos de login para descubrir cuentas. Registro duplicado y credenciales incorrectas se traducen a mensajes neutros; red y límite de intentos admiten mensajes operativos.

**Rationale**: FR-008/011. La UI genérica no elimina por sí sola señales del servicio: la documentación advierte que signUp puede seguir devolviendo EMAIL_EXISTS. No prometer ausencia absoluta de enumeración a nivel de API.

**Alternatives considered**: mensaje «correo inexistente» y recuperación manual: rechazados.

**Source**: [Email enumeration protection](https://docs.cloud.google.com/identity-platform/docs/admin/email-enumeration-protection?hl=en).

## 4. Registro, perfil y unicidad

**Decision**: reservar username con ID canónico y crear perfil en la misma transacción Firestore, después de obtener UID de Auth. La consulta anticipada de disponibilidad es indicativa; la transacción decide. Durante el formulario previo a Auth no exponer un directorio público: mostrar la comprobación definitiva al enviar; una comprobación anticipada sin identidad puede devolver «se comprobará al registrar».

**Rationale**: Firestore atomiza documentos, pero no la creación de Auth. Un coordinador recupera el perfil incompleto o compensa la creación de Auth ante un conflicto definitivo. No anunciar registro completo hasta perfil confirmado. Reintentar por UID sin duplicar reserva ni documento; solicitar de nuevo campos no conservados sin persistir contraseñas.

**Alternatives considered**: comprobar y escribir sin transacción permite usernames duplicados; almacenar contraseña para reintentar es inadmisible.

**Source**: [Transactions and batched writes](https://firebase.google.com/docs/firestore/manage-data/transactions).

## 5. Eliminación recuperable

**Decision**: operación idempotente por etapas, aprobada el 2026-11-02 y registrada en Clarifications/FR-013. Antes de mutar datos remotos, comprobar red y acceso reciente; marcar perfil en eliminación para impedir publicaciones; borrar membresías, agregados, referencias identificables y reserva; borrar perfil; eliminar Auth al final. Confirmar éxito solo al terminar. Progreso mínimo local sin secretos; perfil en eliminación como señal en otros dispositivos mientras exista.

**Rationale**: Auth/Firestore no comparten transacción. FirebaseUser.delete puede requerir reautenticación. Tras un fallo parcial la cuenta no vuelve al estado activo: se ofrece reanudar, y si corresponde reautenticar. Si la app se cierra, el siguiente arranque y reconexión retoman; no hay garantía de ejecución con app cerrada. Ante «Auth ya no existe» después de un cierre inesperado, verificar cierre de limpieza y retirar el progreso local.

**Alternatives considered**: «todo eliminado o intacto» no es garantizable con dos SDKs; borrado Auth primero puede dejar datos inaccesibles. Functions/extensión de borrado agregan infraestructura y consistencia eventual, tampoco atomicidad; no se incluyen.

**Sources**: [Borrar y reautenticar usuarios](https://firebase.google.com/docs/auth/android/manage-users), [Transacciones Firestore](https://firebase.google.com/docs/firestore/manage-data/transactions).

## 6. Migración de 005

**Decision**: retirar signInAnonymously automático sin sesión y signedInAnonymously en reglas de ranking. Cuenta activa + pertenencia habilitan ranking; alias visible deriva exclusivamente de username. Mantener el esquema de métricas/grupos. Los datos de grupos almacenados localmente deben quedar asociados al UID; al cambiar cuenta nunca publicar membresías de otra identidad.

**Rationale**: FirebaseRankingServices.ensureAnonymousUser y firebase/firestore.rules actualmente dependen de anonymous; cambiar solo UI rompería ranking o permitiría uso online sin cuenta. La API cambiarAlias no puede seguir publicando texto libre bajo XV.d.

**Alternatives considered**: mantener acceso anónimo contradice FR-017. Enlace de identidad antigua preserva UID, pero su mecanismo depende de la protección de enumeración: validar enlace soportado con configuración real; si requiere REST signUp con ID token, encapsularlo dentro del adaptador de Auth y sin logs. Si la identidad ya es una cuenta existente, no fusionar datos automáticamente: limpiar identidad anónima con su autorización antes del cambio, conservando funciones locales. Ningún fallo debe convertir datos de A en datos de B.

**Sources**: [Cuentas anónimas Android](https://firebase.google.com/docs/auth/android/anonymous-auth?hl=en), [Restricciones de enlace y enumeración](https://docs.cloud.google.com/identity-platform/docs/admin/email-enumeration-protection?hl=en).

## 7. Supuestos y dependencias

**Decision**: adoptar A4–A6 y A8–A11 sin inventar otra ronda: género cerrado, país ISO, username inmutable 3–20, contraseña 8+ con letras/números, recuperación por correo, sesión sin TTL propio, borrado sin rastro de identidad, sin edición de perfil.

**Rationale**: ya autorizados como supuestos provisionales. Probar política de contraseña compatible en configuración Auth; no afirmar configuración remota verificada.

**Alternatives considered**: edición de perfil, soporte manual y controles parentales amplían alcance.

Pendientes de sus fases: diseño Figma, acuerdo de contratos entre desarrolladores, configuración/edición de producción y revisión legal antes de publicar. No son una afirmación de cumplimiento legal ni bloquean la documentación técnica. No quedan decisiones técnicas NEEDS CLARIFICATION para este diseño.
