# Data Model: Cuenta y sesión

## Entidades y privacidad

| Entidad | Campos | Persistencia / acceso |
|---|---|---|
| Cuenta | uid, email, proveedor, emailVerified | Firebase Auth; credencial solo SDK. emailVerified informativo, no bloqueante. |
| Perfil | uid, nombre, apellido, username, genero, pais, fechaNacimiento, estado | perfiles/{uid}; lectura solo del dueño. estado activo/eliminando. Sin correo duplicado ni edad persistida. |
| ReservaUsername | username canónico, uid | usernames/{username}; lookup exacto para usuarios autenticados, sin listados; sin ningún otro dato privado. |
| Membresía | uid, alias=username, tres métricas y campos operativos de 005 | grupos/{codigo}/miembros/{uid}; solo miembros autorizados leen. No nombre, DOB o correo. |
| ProgresoOperacion | uid, tipo registro/eliminacion, etapa, ids de grupos por limpiar | DataStore privado operativo, sin contraseñas, correos ni DOB; retirar al completar. No es un estado de autorización adulta. |
| OfertaCuenta | mostrada: Boolean | DataStore local, global del dispositivo. Se marca al salir de la oferta inicial (registro, inicio de sesión o continuar sin cuenta); sin datos personales; se conserva al cerrar sesión. |
| Sesion | SinSesion, Autenticando, PreparandoPerfil, Activa, Eliminando, RequiereReautenticacion | En memoria, derivada de Auth + perfil + operación. Usuario anónimo antiguo no se considera Activa. |

Perfil y reserva se crean juntos por transacción y se vinculan al mismo UID. La reserva no es un directorio de nombres reales. A otros usuarios solo se expone username junto a métricas ya autorizadas en 005. No guardar perfil completo en Firebase Auth.displayName: evitar divulgación accidental del nombre.

## Reglas de validación

- Nombre/apellido: obligatorios después de quitar espacios exteriores; no imponer nuevas restricciones culturales ni recolectar datos extra.
- Username: `[a-z0-9._]{3,20}`; canónico en minúsculas; reserva transaccional única, inmutable. Disponibilidad previa nunca garantiza reserva.
- Género: femenino, masculino, otro, prefiero_no_decir; selección obligatoria, sin texto libre adicional.
- País: código ISO 3166-1 de lista cerrada localizada; elegir una opción.
- Fecha de nacimiento: fecha civil ISO YYYY-MM-DD válida, no futura. Calcular años completos con Clock inyectado y fecha local del registro; 13 inclusive y 18 exclusive. Para 29/02, la fecha de cumpleaños en año no bisiesto se trata como 28/02, política explícita de cálculo civil a probar. Al cumplir 18 después, la cuenta continúa.
- Email: trim exterior y formato válido de cualquier proveedor; no imponer Gmail ni transformaciones de puntos/aliases. SDK determina identidad; no inventar normalización de parte local.
- Contraseña: mínimo 8 caracteres, al menos una letra y un número; no trim automático. Confirmación igual, solo memoria y validación local antes de red. Limpiar ambos campos al salir, completar o perder el proceso; tras rotación solo memoria de ViewModel, nunca estado serializado.

La fecha autodeclarada no constituye verificación documental ni autorización adulta.

## Transiciones e invariantes

### Registro

SinSesion → validación local → Auth creada/enlazada → perfil+reserva en transacción → Activa.

Si username está ocupado, compensar identidad nueva o conservar flujo de alta incompleta aislado, pedir otro username y reintentar por el mismo UID; nunca habilitar ranking sin perfil activo. Si se cierra el proceso, detectar UID sin perfil y recuperar alta; preservar campos no secretos cuando el proceso siga vivo, solicitar contraseña de nuevo cuando haga falta. Datos personales del formulario solo en memoria en esta versión.

### Sesión y cambio de cuenta

Activa → cerrar sesión → SinSesion. Cancelar listeners de A, vaciar nombre/username/resultados y caché de grupos por UID antes de conectar B; descartar respuestas tardías usando generación de sesión. No borrar uso, límites, Focus ni calendario. Un fallo de red conserva la identidad conocida; una credencial revocada confirmada pasa a SinSesion con aviso.

### Eliminación

Activa → confirmación (cancelable sin cambios) → comprobación de red/reautenticación → Eliminando → membresías y referencias remotas eliminadas → reserva/perfil eliminados → Auth eliminada → SinSesion.

Tras aceptar e iniciar la mutación, la operación no se revierte. Cada etapa es idempotente y tolera documento ausente. Interrupción → Eliminando o RequiereReautenticacion; reanudar con red y app abierta. Requerir que reglas nieguen nuevas publicaciones/membresías si perfil no activo, incluyendo otros dispositivos. Eliminar documentos por cada grupo y actualizar contador/grupo con la transacción existente de 005. No usar únicamente lista de grupos local: consultar las membresías propias remotas con índice/reglas adecuados para descubrir otras sesiones. No permitir que una persona sin sesión publique mientras se limpia.

Si Auth.delete termina y el proceso muere antes de borrar marcador local, tratar identidad ausente como finalización del último paso solo cuando el progreso registra que limpieza Firestore había finalizado. No conservar tombstones con datos personales ni prometer borrar respaldos gestionados como si fueran documentos activos. Verificar política de retención de producción antes de publicar.
