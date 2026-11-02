# Screen Contracts — 006

Diseño de interfaz, sin implementación. Cada ViewModel expone `LiveData<NombreUiState>` de solo lectura. UiState inmutable; mensajes mediante claves de strings, errores por campo y eventos de navegación consumibles una sola vez. Resultados tardíos se descartan tras cambiar UID o generación de sesión. Ninguna pantalla conoce Firebase o repositorios.

## Tipos compartidos

`EstadoFormulario = Vacio | ConDatos | Cargando | Error | SinConexion`.
`ErrorCampo = Obligatorio | Formato | FueraDeRango | NoCoincide | NoDisponible | Debil`.
Eventos: `IrHome`, `IrRegistro`, `IrInicioSesion`, `IrRecuperacion`, `Volver`, `AvisoSesionRevocada` con identificador de consumo único. Cargando deshabilita envío duplicado, no el acceso al launcher local. Formularios conservan campos no secretos en memoria ante errores; nunca serializar contraseñas ni confirmación. No incluir Throwable ni mensajes crudos del proveedor en UI.

## InicioSesionScreen / InicioSesionViewModel / InicioSesionUiState

UiState: estado, correo, contraseñaEnEdicion (solo memoria), mostrarContrasena, erroresPorCampo, mensaje, evento.

Acciones públicas: `cambiarCorreo(String)`, `cambiarContrasena(String)`, `alternarMostrarContrasena()`, `iniciarSesion()`, `irRegistro()`, `irRecuperacion()`, `continuarSinCuenta()`.

Inicio vacío; envío válido → cargando → IrHome con cuenta activa; credenciales incorrectas/inexistentes → mismo error genérico; red ausente → SinConexion conservando edición; exceso de intentos → error amable de espera. Identidad con alta o eliminación incompleta se deriva al flujo de recuperación de operación, nunca directamente al ranking. Recuperación no se abre desde otro destino en esta versión.

## RegistroScreen / RegistroViewModel / RegistroUiState

UiState: estado, nombre, apellido, username, genero, pais, fechaNacimiento, correo, contraseñaEnEdicion, confirmacionEnEdicion, mostrarContrasena, disponibilidad (`Desconocida | Comprobando | DisponibleIndicativa | NoDisponible | ComprobarAlEnviar`), erroresPorCampo, mensaje, evento.

Acciones: `editarCampo(CampoRegistro, String)`, `elegirGenero(Genero)`, `elegirPais(CodigoPais)`, `elegirFecha(LocalDate)`, `alternarMostrarContrasena()`, `comprobarUsername()`, `registrarse()`, `irInicioSesion()`.

Confirmación distinta nunca envía red. Fecha fuera de rango produce error junto al campo. Disponibilidad sin identidad usa ComprobarAlEnviar; con identidad autorizada se puede consultar ID exacto sin listar. Reservar al confirmar con transacción. Registro solo termina con perfil/reserva confirmados; perfil incompleto permanece en flujo de registro recuperable. Error no borra campos aún en memoria; al perder proceso pedir secretos de nuevo. No incorporar pantalla de permiso adulto ni correo pendiente de verificar.

## RecuperarContrasenaScreen / RecuperarContrasenaViewModel / RecuperarContrasenaUiState

UiState: estado, correo, errorCorreo, confirmacionGenerica, mensaje, evento.
Acciones: `cambiarCorreo(String)`, `solicitarRecuperacion()`, `volverInicioSesion()`.

Formato inválido → error local; correo válido → cargando → misma confirmación genérica exista o no cuenta. SinConexion/error operativo permiten reintentar sin revelar existencia.

## HomeScreen / HomeViewModel / HomeUiState

Conservar estados existentes Loading/Data/Empty/Error/MissingPermission. Añadir a Data `nombreCuenta: String?` sin sustituir campos de 001; saludo deriva de nombreCuenta o saludo neutro. Observación asíncrona: renderizar launcher antes de resolver perfil. Sin red o sin cuenta no reemplazar Home por una pantalla bloqueante. Revocación/cierre/cambio limpia el saludo; no hay acciones nuevas.

## AjustesScreen / AjustesViewModel / AjustesUiState

Agregar a Data una sección `cuenta: CuentaUiState`, independiente de preferences, deletionState y límites existentes.

`CuentaUiState = SinSesion | ConDatos(nombre, username) | Cargando(operacion) | Vacio | Error(clave, recuperable) | SinConexion | ConfirmacionEliminar | Eliminando(etapa) | ReautenticacionRequerida`.

Acciones: `irInicioSesion()`, `cerrarSesion()`, `solicitarEliminarCuenta()`, `confirmarEliminacion()`, `cancelarEliminacion()`, `reintentarEliminacion()`, `reauthenticar(String)` (contraseña solo memoria, limpiar al completar).

Cancelar ConfirmacionEliminar no cambia nada; después de mutar, no ofrecer cancelación que simule restauración. Con borrado incompleto, permitir uso local y reanudar cuenta; no mostrar perfil activo ni éxito. Cerrar sesión ordinario conserva datos locales. No reutilizar LocalDataDeletionCoordinator para eliminar cuenta: ese coordinador borra datos del dispositivo.

## AmigosScreen / AmigosViewModel / AmigosUiState

Conservar estados de ranking de 005; agregar `SinSesion` con `irInicioSesion()`. Perfil ausente o eliminando no habilita ranking; derivar a completar operación desde Cuenta. Con cuenta activa usar username del perfil como alias, eliminar edición pública libre de alias. Mantener acciones de grupo y filtro existentes para cuenta activa.

## Matriz de previews y contrato

Cada formulario: vacío, datos válidos, cada error de campo, cargando, error genérico, sin conexión y fuente grande. Recuperación agrega confirmación; Ajustes agrega confirmación/borrado/reautenticación; Amigos agrega sin sesión y sin datos; Home prueba saludo con/sin cuenta en estados existentes. Una prueba de integración por cada una de las seis pantallas, con fakes antes de SDK real.

## Aprobación e implementación (2026-11-02)

- **T001**: el usuario confirmó en la sesión de `/speckit-implement` los contratos de pantalla, los de repositorios y la migración de 005 para ambos roles (conversación del 2026-11-02). No hay un documento de aprobación externo.
- **T002**: no existen frames de Figma. El usuario pidió diseñar las tres pantallas nuevas «a mi gusto» y corregirlas después; se usan `LauncherTokens` y componentes existentes. Los nombres de pantalla siguen siendo los de este contrato; cuando haya frames hay que contrastarlos y ajustar la UI.
- **Desviaciones respecto de este contrato**, decididas durante la implementación:
  - `CuentaUiState` vive en `CuentaViewModel` y se inyecta en `AjustesScreen` mediante un parámetro `accountSection` opcional. `AjustesUiState` y `AjustesViewModel` no cambian. El estado `Vacio` no aplica: sin datos de cuenta se muestra `SinSesion`.
  - La confirmación de contraseña se valida solo en `RegistroViewModel` y nunca llega al coordinador, que recibe únicamente la contraseña (`AccountCoordinator.register(draft, email, Secret)`).
  - El registro y el inicio de sesión pasan por `AccountCoordinator`; los ViewModels no usan `AuthRepository` directamente.
  - Para eliminar la cuenta se pide la contraseña en el diálogo y se reautentica antes de borrar; si Firebase exige acceso reciente, aparece `ReautenticacionRequerida`.
  - El contrato de dominio usa colecciones `perfiles`, `usernames` y `grupos/{codigo}/miembros` (con campo `uid`), como en el contrato de repositorios.
