# Contrato de pantalla: CalendarioScreen

Contrato de producto frontend/backend para implementar y probar `CalendarioScreen`. Las instancias y el completado se obtienen mediante un repositorio; Compose solo representa estado inmutable y emite acciones.

## `CalendarioUiState`

| Variante | Datos / comportamiento |
|---|---|
| `Cargando` | Semana y día seleccionado mientras se consultan los datos. |
| `ConDatos` | Semana visible, fecha de hoy, fecha seleccionada, indicadores diarios necesarios para dibujar la semana y lista de tareas no vacía con horario y estado de completado. |
| `Vacio` | Semana y fecha seleccionada disponibles; no hay tareas ese día. |
| `Error` | Error al leer Calendar Provider o al actualizar Room; mensaje localizado y posibilidad de reintentar. No oculta un fallo como éxito. |
| `SinPermiso` | Falta READ_CALENDAR; identifica el permiso y ofrece navegación a `PermisosScreen`. No se requiere WRITE_CALENDAR. |

Los tipos son inmutables. Los eventos con el mismo horario no se fusionan. En empates se conserva un orden determinista. Los horarios se formatean en la zona horaria local; los eventos de día completo se presentan como tales.

## `CalendarioViewModel`

- Expone `CalendarioUiState` observable mediante LiveData.
- Acepta `seleccionarDia(fecha)`, limitado a los siete días de la semana visible.
- Acepta `alternarHecha(identidad: IdentidadTareaCalendario)` para alternar el completado persistido localmente para el evento/serie.
- Acepta `refrescar()` al reintentar y al reanudar la app.
- Comprueba READ_CALENDAR antes de consultar. No requiere ni solicita permiso de escritura del calendario.

## Responsabilidades del repositorio

- Consultar las instancias que intersectan el rango de la semana; proveer los eventos necesarios para el día seleccionado.
- Mapear los datos requeridos a `TareaCalendario`, conservando el ID de evento y su horario.
- Leer eventos y escribir completados solo en la base local Room; no modificar título, descripción ni ningún dato de Calendar Provider.
- Reportar fallos y resultados explícitamente. La UI recibe el nuevo estado solo después de que Room confirme la transacción.
- El registro local se identifica por `(calendarId, eventId)` y pertenece al evento/serie: completar una ocurrencia afecta a las demás ocurrencias de esa serie.
- Exponer a `005-amigos-ranking` únicamente un conteo agregado de series completadas, nunca el detalle de las tareas.
- Integrarse con el borrado de datos locales confirmado para eliminar los completados.

## Permisos

Solo se requiere permiso de lectura de calendario. Si falta, el ViewModel expone `SinPermiso`; la UI navega a la pantalla de permisos existente. Al volver de Ajustes se recalcula el permiso y se recargan los datos.

## Navegación y pruebas

- Entrada pública: `HomeScreen` → `CalendarioScreen` mediante la acción de calendario ya conectada a `AppDestination.Calendario`.
- El fake del repositorio debe emitir carga, datos, vacío, error, falta de permiso, selección de día y fallo/éxito de toggle.
- La prueba de integración confirma navegación, actualiza completado en Room, lo recupera tras reiniciar la app y verifica que el evento Calendar Provider permanece intacto.
- La prueba del borrado local confirma que los datos de completado se eliminan al confirmar y se preservan al cancelar.
