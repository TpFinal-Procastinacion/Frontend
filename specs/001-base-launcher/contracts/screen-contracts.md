# Screen Contracts: Launcher Base y Permisos

Este documento formaliza los contratos descriptivos de `spec.md`, Principio II de la constitución. Son interfaces de producto frontend/backend para acordar antes de implementar. Los tipos concretos son inmutables; el ViewModel los expone mediante LiveData y recibe las acciones de UI; la UI solo consume estado y emite acciones.

**Acuerdo frontend/backend**: el 2026-10-05 ambos desarrolladores aprobaron el contrato descrito aquí, incluyendo el origen local del nombre de saludo y la clasificación explícita de apps sociales. El contrato combinado de Ajustes fue confirmado para integración con `002-uso-y-limites` el 2026-10-05.

## HomeScreen

### `HomeUiState`

| Variante | Datos / comportamiento |
|---|---|
| `Cargando` | Catálogo y datos iniciales aún no disponibles. |
| `ConDatos` | Saludo con nombre opcional del perfil local; cero o más tarjetas; accesos sociales; catálogo de apps iniciables. |
| `Vacío` | Estado vacío del catálogo si no hay destinos iniciables; una lista vacía de tarjetas por sí sola no convierte toda la pantalla en vacía. |
| `Error` | Error visible/recuperable al consultar el catálogo u otra información necesaria. |
| `SinPermiso` | Informa la función dependiente deshabilitada; no impide mostrar ni usar el catálogo de apps. |

### `HomeViewModel`

- Expone `HomeUiState` observable mediante LiveData.
- El nombre del saludo procede del perfil guardado localmente; si todavía no hay nombre disponible, presenta un saludo neutro sin nombre.
- Una app se marca social solo si su `packageName` está en una lista explícita de paquetes aprobada y mantenida localmente; no se infiere la categoría desde el nombre visible ni se consulta un servicio remoto. Las apps fuera de la lista permanecen disponibles en el catálogo general.
- Acepta `abrirApp(packageName)`, `interactuarConAviso(alertId)`, `navegarCalendario()` y `navegar(destino)`.
- Acepta/realiza `actualizarApps()` ante cambios de paquetes y al reanudar Home.
- Errores de inicio de una app o actualización se reflejan mediante el estado/aviso establecido, sin caídas de la pantalla.

## PermisosScreen

### `PermisosUiState`

| Variante | Datos / comportamiento |
|---|---|
| `Cargando` | Estado del sistema aún no evaluado. |
| `ConDatos` | Lista de capacidades, explicación, función asociada, clase y estado actual. Incluye una etiqueta de no disponible en versión cuando aplique. |
| `Error` | Consulta fallida y acción recuperable cuando corresponda. |

`Vacío` y `SinPermiso` no aplican a esta pantalla. Los estados de capacidad se detallan en [data-model.md](../data-model.md).

### `PermisosViewModel`

- Expone `PermisosUiState` observable mediante LiveData.
- Acepta `solicitarPermiso(capabilityId)` y `abrirAjustes(capabilityId)`, además de `refrescarEstados()` al regresar del sistema.
- Presenta primero la explicación propia y solo después invoca el flujo apropiado para la clase de permiso/capacidad.
- No simula un prompt runtime para `INTERNET`; el rol HOME y accesos especiales se llevan al flujo del sistema correspondiente.

## AjustesScreen (solo preferencias y borrado local)

### `AjustesUiState`

| Variante | Datos / comportamiento |
|---|---|
| `Cargando` | Preferencias aún no cargadas. |
| `ConDatos` | `preferencias: PreferenciasUsuario`; `borrado: EstadoBorradoLocal`; `appsEjemplo: List<AppConLimite>`; `verMasAppsExpandido: Boolean`; `appsRestantes: List<AppConLimite>`. Los campos de límites son responsabilidad de `002`; `001` los preserva al actualizar preferencias o el estado de borrado. |
| `Error` | Error de lectura/actualización/limpieza expuesto con recuperación disponible. |

`EstadoBorradoLocal` distingue `Inactivo`, `ConfirmacionRequerida`, `EnProgreso`, `Completado` y `Error`. La confirmación es la única transición que inicia el borrado; cancelar vuelve a `Inactivo` sin cambiar datos. El estado de borrado y las preferencias pertenecen a `001`; los campos de apps/límites y las acciones `onMoverDeslizador(idPaquete, posicion)` y `onExpandirVerMasApps()` pertenecen a `002`. El tipo compartido `AppConLimite` contiene `packageName`, `displayName` y `dailyLimitMinutes`; las reglas/rangos del deslizador pertenecen a `002`.

**Acciones compartidas**: `cambiarPreferencia(preferencia, valor)`, `solicitarBorrado()`, `confirmarBorrado()`, `cancelarBorrado()`, más las acciones de límites de `002`. Todas las actualizaciones de `001` preservan los campos de `002` en el estado combinado.

### `AjustesViewModel`

- Expone `AjustesUiState` observable mediante LiveData.
- Acepta `cambiarPreferencia(preferencia, valor)`, `solicitarBorrado()`, `confirmarBorrado()` y `cancelarBorrado()`.
- Persiste preferencias localmente; permiso runtime se consulta por separado y no se infiere a partir de la preferencia.
- La cancelación no muta datos; la confirmación limpia almacenes locales cubiertos por la especificación y comunica éxito/error. Sin operación Firebase en esta subdivisión.

## Navegación y componentes compartidos

- Destinos públicos: Home, Uso, Amigos, Ajustes y Calendario.
- Navegación inferior muestra Home, Uso, Amigos y Ajustes. Calendario es destino separado desde la acción superior de Home.
- Un destino aún no entregado enseña un mensaje localizado “no disponible en esta versión” o fake definido por contrato, no una vista vacía sin explicación.
- Tarjetas, indicadores, pestañas y demás componentes de diseño se construyen con el sistema común de tokens; sus parámetros no aceptan colores/espaciados hardcodeados por pantalla.

## Reglas de integración

1. Cada estado tiene preview o prueba de UI y textos provistos por recursos en español.
2. Frontend y backend acuerdan UiState, acciones y transiciones antes de implementar.
3. El contrato compartido de Ajustes se fusiona con `002` y el borrado remoto con `005` cuando esas subdivisiones se integren.
4. Ninguna función que dependa de un permiso se presenta como operativa cuando este falta; el resto de la app permanece disponible.
