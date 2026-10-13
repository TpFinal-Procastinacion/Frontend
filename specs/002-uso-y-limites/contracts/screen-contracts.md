# Screen Contracts: Uso y Límites por App

Contrato descriptivo del frontend. Los UiState son inmutables y se exponen mediante LiveData; las pantallas Compose consumen UiState y emiten callbacks. El 2026-10-05 frontend y backend aprobaron el contrato normalizado del deslizador: la UI emite una posición `Float` entre `0.0` (bloqueada) y `1.0` (sin límite), y backend asigna los minutos a valores intermedios y devuelve el modo/etiqueta que se presenta. Los contratos de [Ajustes de `001-base-launcher`](../../001-base-launcher/contracts/screen-contracts.md) se preservan.

## UsoScreen

### `UsoUiState`

| Variante | Contenido / presentación |
|---|---|
| `Loading` | Estadísticas aún no disponibles; indicador y texto de carga. |
| `Data` | Total de hoy, variación contra ayer, siete puntos diarios ordenados, filas por app con uso/límite/porcentaje y fecha del resumen. |
| `Empty` | Sin uso registrado; mensaje neutral y navegación disponible. |
| `Error` | Error explícito y acción de reintento. |
| `MissingPermission` | Explicación de que falta Usage Access y acción para navegar a `PermisosScreen`. |

### `UsoViewModel`

- Expone `LiveData<UsoUiState>`.
- Recibe `refrescar()` y `seleccionarApp(packageName)`.
- Emite estado consumible por UI; la consulta/medición es externa al composable.

### Acciones de UI

- Solicitar actualización manual.
- Seleccionar una app para ver información de uso; UsoScreen es de consulta y no ofrece controles para cambiar límites.
- Navegar a PermisosScreen en `MissingPermission`.

La gráfica recibe valores ya agregados; las etiquetas accesibles describen día y duración. Cero actividad, error y falta de permiso no se confunden.

## AjustesScreen (extensión compartida)

### `AjustesUiState.Data`

Conserva `preferences` y `deletionState` de `001`; añade:

- `appsEjemplo: List<AppConLimite>` para el subconjunto inicial.
- `verMasAppsExpandido: Boolean`.
- `appsRestantes: List<AppConLimite>`.

Cada `AppConLimite` presenta `packageName`, `displayName`, el modo semántico del límite, posición normalizada del control y texto del valor actual. Para `Limitada`, presenta los minutos recibidos. La posición `0.0` equivale a 0% (bloqueada), `1.0` a 100% (sin límite) y las posiciones intermedias emiten su proporción al backend, que la traduce a minutos y devuelve el modo/etiqueta actual. La UI no calcula esa conversión.

### Acciones nuevas

- `onMoverDeslizador(packageName, position: Float)`: posición normalizada entre `0.0` (bloqueada) y `1.0` (sin límite); los valores intermedios se envían sin conversión para que backend los traduzca a minutos. El cambio se confirma al soltar el slider; el modo/etiqueta devuelto es el estado autoritativo. La UI presenta errores sin éxito falso y no persiste por sí misma.
- `onExpandirVerMasApps()`.
- Desde Home, abrir Ajustes, expandir “Ver más apps” si hace falta y mover la barra junto a la app en tres interacciones como máximo. UsoScreen no ofrece edición de límites.

Las callbacks existentes de preferencias, borrado y navegación a permisos permanecen intactas y preservan los nuevos campos.

## LimiteAlcanzadoScreen

### `LimiteAlcanzadoUiState`

| Variante | Contenido / presentación |
|---|---|
| `Loading` | Información del límite aún no disponible. |
| `Data` | App, tiempo usado, porcentaje consumido, mensaje neutral, alternativas, disponibilidad de emergencia, diálogo pendiente y resultado/error de la acción. |
| `Error` | Error visible; ofrece reintento/cierre según contexto. |

### `LimiteAlcanzadoViewModel`

- Expone `LiveData<LimiteAlcanzadoUiState>`.
- Acepta `solicitarEmergencia()`, `confirmarEmergencia()`, `cancelarEmergencia()`, `cerrar()` y `abrirAlternativa(packageName)`.
- El ViewModel/backend decide elegibilidad, duración, frecuencia y resultado de emergencia. La UI no concede tiempo ni asume éxito.
- El backend comunica el paquete y estado bloqueado; `AppNavigation` abre esta pantalla normal de la app. La vista no se monta dentro de la ventana `WindowManager` del motor de bloqueo.
- `LimiteAlcanzado` incluye el porcentaje consumido enviado por backend; la UI limita solo el dibujo de la barra y conserva el valor textual incluso si supera 100%.

### Acciones de UI

- Solicitar emergencia abre confirmación simple “¿Seguro?” solo si está disponible.
- Confirmar/cancelar emite la acción correspondiente.
- Mostrar resultado o error devuelto, cerrar y abrir una alternativa.

### Integración aprobada con Modo Focus

La extensión del bloqueo compartido fue acordada con frontend el 2026-10-06. `LimiteAlcanzadoUiState.Data` puede representar causas `ModoFocus`, `LimiteDiario` o ambas, además de la causa prioritaria y su tiempo restante provistos por backend. Si solo aplica Focus, se presenta el tiempo de Focus sin inventar datos de uso/límite; si aplican ambas causas, ambas permanecen vigentes y la prioridad selecciona el motivo/tiempo destacados. Al expirar una causa, backend actualiza el estado y la otra mantiene el bloqueo si sigue activa. El contrato completo de Focus se documenta en [screen-contracts de `003-modo-focus`](../../003-modo-focus/contracts/screen-contracts.md).

## HomeScreen y navegación

- Home reutiliza su lista `HomeAlert` para mostrar avisos de proximidad y límite alcanzado. Cada aviso incluye identificador, paquete, nombre visible y tipo; `HomeViewModel.actualizarAvisos` recibe avisos vigentes de backend y la pantalla solo selecciona una cadena localizada por tipo. No se calculan umbrales ni se usan avisos de ejemplo como datos reales.
- La pestaña inferior `AppDestination.Uso` abre `UsoScreen`.
- La entrada a `LimiteAlcanzadoScreen` y la ruta de retorno se conectan por navegación/ViewModel, no mediante llamadas desde composables a servicios Android.
- Desde Home, el usuario toca Ajustes, toca “Ver más apps” si la app no está en el subconjunto inicial y mueve el deslizador junto a la app. UsoScreen permanece solo de consulta.

### Evento del sistema al alcanzar un límite

`MainActivity` recibe una apertura explícita con `ACTION_LIMIT_REACHED` (`com.launcher.antiadiccion.action.LIMIT_REACHED`) y el extra `EXTRA_LIMIT_PACKAGE_NAME` (`com.launcher.antiadiccion.extra.LIMIT_PACKAGE_NAME`). La actividad navega a `AppDestination.LimiteAlcanzado` como pantalla normal y el ViewModel carga el paquete. El servicio/backend debe iniciar explícitamente `MainActivity` con esa acción y extra; no se añade un intent-filter implícito. Los repositorios backend concretos no forman parte de este alcance y, mientras no estén conectados, la pantalla presenta un error explícito.

## Reglas de integración

1. Acordar el tipo discriminado de límite y rango/posición antes de usar el deslizador real; no usar enteros centinela.
2. Las pruebas con fakes cubren todos los estados, acciones, errores y ausencia de permiso.
3. Strings, targets táctiles, labels de sliders y datos del gráfico cumplen localización y accesibilidad.
4. Este contrato no define medición, persistencia, notificaciones de sistema, concesión de permisos ni bloqueo global.
