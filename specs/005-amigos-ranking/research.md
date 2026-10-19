# Research: Amigos y Ranking

Todas las incógnitas del Technical Context quedan resueltas.

## 1. Identidad sin cuentas
- **Decision**: Firebase Authentication anónima; el `uid` es el identificador de instalación.
- **Rationale**: cumple FR-035 (sin usuario/contraseña ni directorio); permite reglas por `request.auth.uid`.
- **Alternatives**: UUID propio sin Auth (las reglas no pueden autenticar al escritor); Google Sign-In (cuentas, PII, no deseado para menores).
- **Consecuencia**: reinstalar la app genera un uid nuevo; el miembro anterior queda huérfano. Mitigación: TTL de Firestore sobre `expiraEn` (se renueva en cada publicación; 30 días) para limpiar miembros inactivos.

## 2. Modelo de datos en Firestore
- **Decision**: `grupos/{codigo}` + subcolección `grupos/{codigo}/miembros/{uid}` (ver [contracts/firestore-schema-and-rules.md](./contracts/firestore-schema-and-rules.md)). El id del grupo es el código de invitación.
- **Rationale**: coincide con el esquema descrito en la spec; lectura del ranking = un listener sobre una subcolección; el borrado es por documento.
- **Alternatives**: documento único por grupo con mapa de miembros (contención de escritura y reglas por campo complejas); colección plana de usuarios con `grupoIds` (permite consultas más amplias, más superficie de fuga).

## 3. Código/link de invitación
- **Decision**: código de 10 caracteres de un alfabeto sin ambiguos, generado con `SecureRandom`. El link usa el esquema propio `antiadiccion://unirse/<codigo>`. Se une con `get` directo al documento del grupo (las reglas prohíben `list`).
- **Rationale**: no hay directorio; adivinar requiere enumerar. Compartible por texto.
- **Alternatives**: código corto de 6 (enumerable); Firebase Dynamic Links (deprecado/discontinuado).
- **Riesgo residual aceptado**: quien tenga el código puede unirse y ver agregados; se documenta en UI neutral. Tope de 20 miembros.

## 4. Reglas de seguridad
- **Decision**: miembro puede crear/actualizar/borrar solo su documento `miembros/{uid}` con validación de claves exactas y tipos/rangos; leer `miembros` solo si existe `miembros/{request.auth.uid}` en ese grupo; `get` del documento de grupo para usuarios autenticados anónimamente, `list` denegado.
- **Rationale**: cumple la spec y SC-AMI-01 (el esquema cerrado `hasOnly` impide campos extra como detalle por app).
- **Alternatives**: Cloud Functions para unirse (backend extra, fuera de alcance, costos).
- **Límite**: el tope de 20 miembros no se garantiza solo con reglas de forma robusta; el contador `cantidadMiembros` se valida con transacción cliente y regla de `getAfter`. Se acepta como control de mejor esfuerzo.

## 4b. Unirse y salir
- **Decision**: unirse = crear el propio `miembros/{uid}` (la regla exige que el grupo exista). Salir = borrar ese documento. El grupo se crea con el primer miembro.
- **Alternatives**: aprobación del creador (complejidad no pedida).

## 5. Fuentes de las métricas
- **Decision**: puerto `AgregadosRankingSource` con `leerAgregadosDelDia(fecha): AgregadosMiembro` donde cada métrica es nullable ("no disponible"). `UsageRankingSource` consume `UsoRepository` para minutos y admite un proveedor de racha opcional; `CalendarRankingSource` consume `CalendarioRepository` para tareas (`004`). Mientras no haya fuente para una métrica: `null`.
- **Rationale**: spec Edge Cases; desacopla la entrega; la UI no calcula nada (Principio IV).
- **Alternatives**: duplicar cálculos en esta feature (viola "no incluye el cálculo").
- **Semántica**: `tareasCompletadas` = completadas del día; `tiempoUsoMs` = total del día; `rachaDias` = días consecutivos cumpliendo todos los límites hasta hoy.

## 6. Cuándo sincronizar
- **Decision**: publicar el propio agregado al abrir/refrescar AmigosScreen y en `onStart` de la app si hay grupos y conexión; sin servicio ni WorkManager. Lectura con listener de snapshot mientras la pantalla está visible.
- **Rationale**: Principio XI (batería); la frescura es suficiente para un ranking diario.
- **Alternatives**: WorkManager periódico (costo de batería, justificado solo si se exige frescura).

## 7. Conexión vs error
- **Decision**: `ConnectivityMonitor` (`ConnectivityManager`, permiso `ACCESS_NETWORK_STATE`). Sin red validada → `SinConexion`; con red pero fallo Firebase → `Error`. Sin grupos o sin amigos → `Vacio`. No se muestran datos cacheados caducados como actuales: la persistencia offline de Firestore se **desactiva** para lecturas de ranking (se mantiene solo la cola de escritura de borrado).
- **Rationale**: spec Acceptance 1.2 ("en vez de datos desactualizados").

## 8. Orden, empates y podio
- **Decision**: dominio `Clasificacion` ordena por métrica: menor tiempo asc, tareas desc, racha desc; métricas `null` van al final y se marcan "no disponible"; empates comparten posición (competición "1224") con desempate visual estable por alias. Podio = posiciones 1–3 (pueden ser más de 3 con empates, se muestran los primeros 3 por orden estable). Con <3 miembros el podio muestra los existentes.
- **Rationale**: determinismo testeable; sin lógica en UI.

## 9. Recompensa del día
- **Decision**: pendiente de diseño (spec). Se modela `RecompensaDia?` en el estado con texto localizado neutral derivado del líder de la métrica seleccionada (placeholder), reemplazable sin cambiar el contrato si se mantiene el tipo. Marcar como NEEDS DESIGN, no bloquea.

## 10. Borrado en nube
- **Decision**: `RankingCloudLocalDataEraser` se registra en `LocalDataDeletionCoordinator`. Pasos: (1) marca bandera local `borradoNubePendiente` + lista de grupos en DataStore (se preserva hasta completar), (2) borra `miembros/{uid}` en cada grupo, (3) borra el usuario anónimo de Auth y limpia estado local. Si falla/no hay red, el borrado local continúa, la UI informa y se reintenta en el próximo arranque con red mientras la bandera exista. La bandera solo contiene ids de grupo (no datos de uso).
- **Rationale**: FR-038b / SC-AMI-02; el borrado no debe quedar a medias silenciosamente.
- **Alternatives**: Cloud Function de limpieza (fuera de alcance); solo TTL (no cumple <1 min).
- **Nota**: si `delete` de Auth falla por sesión reciente, no es bloqueante: el uid queda sin datos.

## 11. Alias y menores
- **Decision**: alias 2–20 caracteres, texto elegido por el usuario, con aviso de no usar nombre real/dato personal; validación local (longitud/caracteres), sin directorio. Sin foto.
- **Alternatives**: alias autogenerado (más seguro, menos personal) — registrar como opción si el equipo lo prefiere.

## 12. Tono y mecánicas
- Ranking enfocado en hábitos propios: sin notificaciones de "te superaron", sin castigos ni pérdida de racha dramatizada; textos de acompañamiento (Principio X).

## 13. Pruebas de reglas
- **Decision**: Firebase Emulator Suite (Firestore+Auth) con `@firebase/rules-unit-testing` para reglas, integración de dos usuarios y borrado. La prueba instrumentada Android de navegación usa un repositorio fake; la app de desarrollo se conecta al proyecto configurado por `app/google-services.json`.
