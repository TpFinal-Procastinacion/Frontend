# Research: Calendario

**Fecha**: 2026-10-08  
**Alcance**: decisiones de presentación e integración local con Calendar Provider para `004-calendario`.

## Decisiones

### UI y estructura del proyecto

- **Decisión**: implementar `CalendarioScreen` con Kotlin/Jetpack Compose, estado inmutable y `CalendarioViewModel` con LiveData; conservar el módulo y las capas existentes.
- **Rationale**: coincide con las pantallas y contratos de `001`–`003`, permite reutilizar navegación, tema y pruebas fake, y evita una arquitectura o dependencia adicional.
- **Alternativas consideradas**: UI imperativa o una biblioteca de calendario externa (descartadas: el alcance es una semana fija con siete días y el proyecto ya usa Compose).

### Lectura y selección temporal

- **Decisión**: consultar instancias del Calendar Provider para el rango local de la semana visible y derivar la lista del día seleccionado del conjunto cargado; mostrar las fechas/horarios localizados y no fusionar eventos con la misma hora. Usar orden por inicio y, como desempate estable, identificador de evento.
- **Rationale**: cubre semana, selección, día vacío y eventos simultáneos con una sola consulta fuera del hilo UI; el identificador diferencia filas sin depender del título.
- **Alternativas consideradas**: leer o consultar el proveedor desde cada recomposición (descartado por separación de capas y rendimiento); combinar eventos de igual horario (descartado por FR/edge case).

### Persistencia del completado y eventos recurrentes

- **Decisión**: usar Room como fuente de verdad local para completar tareas, con una fila por identidad de evento/serie. Calendar Provider se consulta en modo solo lectura; no se inserta ni actualiza `CalendarContract.ExtendedProperties`, título, descripción ni ningún otro dato del evento.
- **Rationale**: la investigación encontró que Android documenta `ExtendedProperties` como pares nombre/valor para uso de sync adapters, sin columna de propietario; por tanto no proporciona privacidad frente a otras apps con `READ_CALENDAR`. En AOSP una escritura ordinaria marca el evento como dirty y puede provocar su sincronización. Room evita exponer el estado de la app a otras apps y evita modificar/sincronizar el evento.
- **Aclaración de producto**: el usuario eligió la persistencia local como fuente de verdad y confirmó que el completado de una ocurrencia recurrente se aplica a toda la serie. Todas las ocurrencias con la misma identidad de evento usan el mismo registro local.
- **Alternativas consideradas**: extended property como fuente de verdad (descartada por privacidad, marcado dirty y falta de garantías de sincronización/persistencia); extended property como espejo (descartada porque conserva los mismos efectos de escritura/sync); marcador en título/descripción (descartado porque modifica contenido visible); `DataStore` de preferencias (descartado frente a una tabla relacional para estados por evento).
- **Consecuencia**: actualizar FR-031 y SC-CAL-02; el requisito de permisos pasa a ser solo lectura. El registro local se borra al confirmar el borrado de datos locales de la app.

### Permisos y fallos

- **Decisión**: requerir `READ_CALENDAR` para cargar eventos; no solicitar `WRITE_CALENDAR`. Presentar `SinPermiso` si falta lectura, y comprobarla al reanudar y antes de consultar.
- **Rationale**: la app no cambia el proveedor; la persistencia del completado se mantiene bajo control local.
- **Alternativas consideradas**: pedir permisos de lectura y escritura (innecesarios para el comportamiento acordado y contrarios al principio de mínimo privilegio).

### Identidad, datos y pruebas

- **Decisión**: identificar cada evento/serie por su ID del Calendar Provider en la tabla local; conservar horario y completado como datos tipados; probar UI/ViewModel con fake, DAO con base en memoria y lectura Android en integración.
- **Rationale**: permite distinguir eventos duplicados, consulta estado sin acoplar UI al proveedor y verifica que completar no escribe datos del evento.
- **Alternativas consideradas**: usar título/horario como clave (descartado por no ser único); persistir el estado en Calendar Provider (descartado por los riesgos descritos); depender solo de previews (descartado porque no verifica acciones ni contrato).

## Referencias

- [Calendar Provider](https://developer.android.com/guide/topics/providers/calendar-provider): modelo y acceso al proveedor local del calendario.
- [CalendarContract](https://developer.android.com/reference/android/provider/CalendarContract): contratos y columnas del proveedor.
- [CalendarContract.Instances](https://developer.android.com/reference/android/provider/CalendarContract.Instances): instancias expandidas para consultar intervalos del calendario.
- [CalendarContract.ExtendedProperties](https://developer.android.com/reference/android/provider/CalendarContract.ExtendedProperties): la documentación describe pares nombre/valor para uso de sync adapters.
- [Permisos de calendario](https://developer.android.com/guide/topics/providers/calendar-provider#manifest): permiso de lectura requerido; esta feature no requiere escritura.
- [Contratos de pantalla de 001](../001-base-launcher/contracts/screen-contracts.md): nombres de destinos, permisos, LiveData y reglas de navegación.
- [Modelo de datos de 001](../001-base-launcher/data-model.md): capacidades separadas para lectura/escritura y persistencia local.
- [AOSP CalendarProvider2](https://android.googlesource.com/platform/packages/providers/CalendarProvider/+/refs/heads/main/src/com/android/providers/calendar/CalendarProvider2.java): fuente consultada para el tratamiento de inserciones de extended properties por callers no sync-adapter y el marcado dirty del evento.
- [AOSP CalendarDatabaseHelper](https://android.googlesource.com/platform/packages/providers/CalendarProvider/+/refs/heads/main/src/com/android/providers/calendar/CalendarDatabaseHelper.java): esquema de extended properties sin columna de propietario/package.

## Integración de persistencia local

La tabla Room debe participar en el flujo existente de borrado local. El borrado confirmado elimina el estado de completado además de las categorías actuales; la cancelación no modifica esos datos. Las pruebas de integración comprobarán que cerrar/reabrir conserva el completado, que el evento del sistema no se modifica y que el borrado explícito elimina la fila.
