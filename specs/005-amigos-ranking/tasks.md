---
description: "Implementation tasks for Amigos y Ranking"
---

# Tasks: Amigos y Ranking

**Input**: Design documents from `/specs/005-amigos-ranking/`

**Prerequisites**: `plan.md`, `spec.md`, `research.md`, `data-model.md`, `contracts/`, `quickstart.md`

**Governance**: La excepción al Principio X y los contratos de pantalla y Firestore fueron aprobados conjuntamente por ambos desarrolladores según confirmó el usuario el 2026-10-14.

**Testing**: Se incluyen pruebas porque la constitución exige pruebas unitarias de reglas de dominio, una vista previa o prueba UI por estado y una prueba de integración por pantalla; el plan añade pruebas de reglas Firestore con emulador.

## Format: `- [ ] [TaskID] [P?] [Story?] Description with file path`

- **[P]**: Puede ejecutarse en paralelo sin depender de tareas incompletas y modifica archivos distintos.
- **[Story]**: Historia de usuario a la que pertenece la tarea (`US1` o `US2`).
- Todas las tareas tienen una ruta concreta; las tareas de fases de historia están etiquetadas.

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: Añadir la configuración mínima de Firebase y del emulador sin introducir servicios de analítica o publicidad.

- [X] T001 Configurar el plugin Google Services en `build.gradle.kts`, `app/build.gradle.kts` y los SDK Firebase Auth/Firestore mediante Firebase BOM; no añadir Analytics, Ads ni Crashlytics.
- [X] T002 [P] Declarar `android.permission.INTERNET` y `android.permission.ACCESS_NETWORK_STATE` en `app/src/main/AndroidManifest.xml`.
- [X] T003 [P] Crear `firebase/firebase.json`, `firebase/firestore.rules` inicial y `firebase/package.json` con Firebase Emulator Suite y `@firebase/rules-unit-testing` para ejecutar pruebas locales Auth/Firestore.

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Establecer tipos, almacenamiento local y dependencias compartidas antes de completar cualquiera de las historias.

- [X] T004 [P] Crear `MetricaRanking`, `CodigoGrupo`, `Alias`, `AgregadosMiembro`, `PerfilAmigo`, `EntradaRanking`, `GrupoAmigos`, `Clasificacion` y `RecompensaDia` en `app/src/main/java/com/launcher/antiadiccion/domain/ranking/`; mantener exactamente tres métricas; validar `CodigoGrupo` con 10 caracteres del alfabeto `ABCDEFGHJKMNPQRSTUVWXYZ23456789`; validar alias de 2–20 caracteres sin saltos de línea; validar agregados nulos o `>= 0`, grupos de 1–20 miembros y máximo 5 grupos por usuario.
- [X] T005 Definir los puertos `RankingRepository`, `AgregadosRankingSource` y resultados explícitos de operaciones en `app/src/main/java/com/launcher/antiadiccion/domain/ranking/RankingRepository.kt`; incluir observación del ranking, publicar agregados, crear/unirse/salir de grupo y borrado remoto sin exponer tipos Firebase al dominio.
- [X] T006 [P] Implementar `RankingLocalStore` con DataStore en `app/src/main/java/com/launcher/antiadiccion/data/ranking/RankingLocalStore.kt`; guardar alias, `gruposUnidos` y `borradoNubePendiente`; el flag y los códigos deben sobrevivir al borrado local hasta completar el borrado remoto y nunca deben incluir datos de uso por app.
- [X] T007 [P] Crear `FirebaseRankingServices` para inicializar y reutilizar Firebase Auth anónima, autenticando solo si no hay usuario persistido, y Firestore, más `ConnectivityMonitor` basado en conectividad validada, en `app/src/main/java/com/launcher/antiadiccion/data/ranking/`; conservar los errores de autenticación/conexión explícitos y realizar operaciones fuera del hilo principal.
- [X] T008 [P] Registrar la aprobación conjunta del contrato `AmigosScreen` y del esquema/reglas Firestore, con fecha y responsables frontend/backend, en `specs/005-amigos-ranking/contracts/screen-contracts.md` y `specs/005-amigos-ranking/contracts/firestore-schema-and-rules.md`; no comenzar conexión real frontend/backend hasta completar el registro.

## Phase 3: User Story 1 - Comparar mi progreso con amigos (Priority: P3)

**Goal**: Mostrar ranking social con podio, recompensa pendiente de diseño y filtro por las tres métricas; permitir invitarse y unirse por código/link.

**Independent Test**: Inyectar `FakeRankingRepository` y comprobar los estados cargando, con datos, vacío, error y sin conexión; verificar las tres métricas, orden/posiciones, invitación y unión sin requerir acceso real a Firebase. Con el emulador, dos usuarios autenticados anónimamente se unen por código y solo miembros leen los agregados permitidos.

### Domain and security

- [X] T009 [P] [US1] Implementar orden, valor y posiciones de `Clasificacion` en `app/src/main/java/com/launcher/antiadiccion/domain/ranking/Clasificacion.kt`: menor tiempo ascendente, tareas y racha descendentes, nulos al final, alias como desempate estable y empates con posición compartida.
- [X] T010 [US1] Crear pruebas unitarias en `app/src/test/java/com/launcher/antiadiccion/domain/ranking/ClasificacionTest.kt` y `RankingValuesTest.kt` para orden de las tres métricas, empates, valores nulos y todas las restricciones textuales de T004.
- [X] T011 [US1] Implementar `firebase/firestore.rules` con autenticación obligatoria, `get` por código sin `list`, acceso de lectura solo a miembros y escritura/borrado del propio `uid`; aceptar únicamente `alias`, `tiempoUsoMs`, `tareasCompletadas`, `rachaDias`, `fecha`, `actualizadoEn` y `expiraEn`, con alias 2–20 y agregados enteros nulos o no negativos; validar las actualizaciones del contador con `getAfter` y cambio exclusivo del contador.
- [X] T012 [P] [US1] Añadir pruebas de reglas en `firebase/tests/firestore.rules.test.js` que rechacen escritura de otro uid, lectura por no miembros, listado de grupos, campos adicionales (incluido `usoPorApp`), valores negativos, alias inválidos y operaciones sin sesión; probar que un miembro puede borrar su documento.

### Ranking data and presentation

- [X] T013 [US1] Implementar `FirebaseRankingRepository` en `app/src/main/java/com/launcher/antiadiccion/data/ranking/FirebaseRankingRepository.kt` para crear grupos con códigos únicos, unirse/salir, observar miembros, guardar solo los campos del contrato y rechazar snapshots de caché como datos frescos; aplicar transacciones para el contador y los límites de 5 grupos por usuario y 20 miembros por grupo (control de mejor esfuerzo según contrato).
- [X] T014 [P] [US1] Implementar la sincronización de agregados de uso y racha en `app/src/main/java/com/launcher/antiadiccion/data/ranking/RankingAggregateSources.kt`, consumiendo interfaces existentes de `002` y devolviendo `null` para cada métrica sin fuente disponible, sin volver a calcular el dominio de uso.
- [X] T015 [P] [US1] Implementar la fuente de tareas `app/src/main/java/com/launcher/antiadiccion/data/ranking/RankingAggregateSources.kt` consumiendo el repositorio/calendario de `004`; publicar conteos diarios completados o `null` si la fuente todavía no está disponible.
- [X] T016 [P] [US1] Crear `FakeRankingRepository` y `FakeAgregadosRankingSource` en `app/src/test/java/com/launcher/antiadiccion/data/ranking/` para alimentar escenarios con y sin datos de las tres métricas sin inicializar Firebase.
- [X] T017 [US1] Implementar `AmigosUiState` y `AmigosViewModel` en `app/src/main/java/com/launcher/antiadiccion/presentation/ranking/`; cubrir Cargando, ConDatos, Vacio, Error y SinConexion, y acciones `refrescar`, `seleccionarMetrica`, `generarInvitacion`, `unirseConCodigo`, `cambiarAlias` y `salirDelGrupo`.
- [X] T018 [US1] Crear pruebas del ViewModel en `app/src/test/java/com/launcher/antiadiccion/presentation/ranking/AmigosViewModelTest.kt` con fakes para los cinco estados, filtros, invitación, código inválido, límite de grupos y actualización de estado solo tras éxito del repositorio.
- [X] T019 [US1] Implementar `AmigosScreen` y componentes de podio, recompensa, filtro y fila de clasificación en `app/src/main/java/com/launcher/antiadiccion/ui/ranking/AmigosScreen.kt`; renderizar las cinco variantes, alias/posiciones/valor o \"no disponible\", uso de recursos de strings y tokens del tema; dejar la recompensa como contenido localizable pendiente de diseño.
- [X] T020 [US1] Crear previews o pruebas Compose para cada variante de AmigosScreen en `app/src/test/java/com/launcher/antiadiccion/ui/ranking/AmigosScreenStateTest.kt`, comprobando podio, tres filtros, estado vacío, error recuperable y estado sin conexión.
- [X] T021 [US1] Añadir recursos localizados para etiquetas de métricas, estados, valores no disponibles, alias, invitaciones y mensaje neutral de privacidad en `app/src/main/res/values/strings.xml`; asegurar semántica accesible para puesto, alias y valor de cada persona.
- [X] T022 [US1] Conectar `AmigosViewModel` y `AmigosScreen` a la pestaña/destino existente en `app/src/main/java/com/launcher/antiadiccion/ui/navigation/AppNavigation.kt` y `app/src/main/java/com/launcher/antiadiccion/MainActivity.kt`; refrescar al abrir la pestaña y al reanudar si hay red y grupos.
- [X] T023 [US1] Implementar recepción del código de invitación mediante `antiadiccion://unirse/{codigo}` en `app/src/main/AndroidManifest.xml` y `app/src/main/java/com/launcher/antiadiccion/MainActivity.kt`, incluyendo validación y entrada al flujo de unirse sin agregar directorio público.
- [X] T024 [US1] Añadir prueba instrumentada de navegación/contrato en `app/src/androidTest/java/com/launcher/antiadiccion/ui/home/HomeNavigationContractTest.kt` para abrir Amigos desde la pestaña, renderizar estados con fake y ejecutar cambio de métrica/unión.
- [X] T025 [US1] Añadir verificación de integración de Auth/Firestore en `firebase/tests/ranking.integration.test.js` con dos usuarios: crear/unirse por código, leer ranking como miembro, verificar todos los campos permitidos y confirmar que un no miembro no puede leer documentos de miembros.

**Checkpoint**: US1 se valida con fakes, UI accesible y Firebase Emulator Suite; las tres opciones siguen visibles aunque alguna fuente de métricas aún devuelva `null`.

## Phase 4: User Story 2 - Borrar mis datos también en la nube (Priority: P3)

**Goal**: Al confirmar el borrado local, eliminar los documentos propios del usuario de todos sus grupos y asegurar que los fallos de red queden pendientes y visibles.

**Independent Test**: Ejecutar el borrado con un fake de nube para usuario con varios grupos; confirmar que se intenta eliminar cada documento de miembro, que un fallo preserva `borradoNubePendiente`, y que el reintento exitoso lo limpia. Con emulador, otro miembro deja de ver al usuario borrado.

- [X] T026 [US2] Implementar `RankingCloudLocalDataEraser` en `app/src/main/java/com/launcher/antiadiccion/data/settings/RankingCloudLocalDataEraser.kt`; persistir primero la marca pendiente y los códigos de grupo, borrar el documento propio en cada grupo, borrar Auth después de los documentos y limpiar datos locales solo al completar; ante error devolver fallo explícito y conservar información mínima necesaria para reintentar.
- [X] T027 [US2] Integrar la categoría del borrado remoto en `app/src/main/java/com/launcher/antiadiccion/domain/settings/LocalDataEraser.kt`, registrar el nuevo eraser en `app/src/main/java/com/launcher/antiadiccion/MainActivity.kt` y mantener la garantía de que `LocalDataDeletionCoordinator` tiene exactamente un eraser por categoría.
- [X] T028 [US2] Implementar reintento del borrado pendiente al iniciar/reanudar con conexión en `app/src/main/java/com/launcher/antiadiccion/MainActivity.kt`; no reautenticar ni recrear documentos del usuario después de confirmar la eliminación.
- [X] T029 [US2] Exponer el fallo/pendiente de borrado remoto y su reintento mediante `AjustesUiState`/`AjustesViewModel` en `app/src/main/java/com/launcher/antiadiccion/presentation/settings/`, conservando la confirmación de borrado local y evitando presentar como éxito la eliminación remota fallida.
- [X] T030 [US2] Añadir mensaje localizado y acción accesible de reintento para borrado remoto pendiente en `app/src/main/res/values/strings.xml` y `app/src/main/java/com/launcher/antiadiccion/ui/settings/AjustesScreen.kt`.
- [X] T031 [US2] Crear pruebas de borrado y fallo parcial en `app/src/test/java/com/launcher/antiadiccion/data/settings/RankingCloudLocalDataEraserTest.kt` para varios grupos, desconexión, fallo al borrar Auth y reintento sin pérdida de grupos; comprobar el borrado idempotente de un documento inexistente en `firebase/tests/ranking.deletion.test.js`.
- [X] T032 [US2] Añadir prueba de integración del coordinador en `app/src/test/java/com/launcher/antiadiccion/data/settings/LocalDataDeletionCoordinatorTest.kt` que compruebe registro completo de categorías, borrado local aunque nube falle y notificación de la categoría fallida.
- [X] T033 [P] [US2] Añadir prueba de aceptación en `firebase/tests/ranking.deletion.test.js` donde el usuario A borra sus documentos de miembro en varios grupos y el usuario B deja de leerlo; verificar el objetivo SC-AMI-02 de ausencia visible en menos de 1 minuto.

**Checkpoint**: el borrado local nunca se presenta como borrado remoto completado cuando la nube falla; el reintento elimina la presencia del usuario de todos los grupos.

## Phase 5: Polish & Cross-Cutting Concerns

**Purpose**: Completar configuración/documentación y validar privacidad, seguridad y escenarios end-to-end.

- [X] T034 Revisar `specs/005-amigos-ranking/plan.md`, `specs/005-amigos-ranking/data-model.md` y los contratos para que reflejen las implementaciones aprobadas, campos Firestore permitidos y tratamiento de métricas `null`, sin introducir datos nuevos de perfil.
- [X] T035 Actualizar los pasos ejecutables de emulador, dos usuarios, modo avión y borrado en `specs/005-amigos-ranking/quickstart.md`; documentar que `google-services.json` es configuración local y no se versiona, y activar/documentar TTL de 30 días para `expiraEn` en la colección `miembros`.
- [X] T036 Ejecutar pruebas unitarias Android y build con `.\gradlew.bat testDebugUnitTest assembleDebug`, además de `firebase emulators:exec --only auth,firestore "npm test"` desde `firebase/`; resolver fallos relacionados con esta feature y verificar que ningún documento admite detalle de uso por app. Verificación final: Gradle (unitarias, assemble y compilación instrumentada) y 9 pruebas Emulator Suite pasan; `usoPorApp` se rechaza por reglas. La ejecución instrumentada en el AVD no pudo instalar el APK (`Package Manager` devuelve `Broken pipe`), aunque la suite instrumentada compila.

## Dependencies & Execution Order

### User story completion order

```text
Setup T001-T003
  -> Foundational T004-T008
     -> US1 T009-T025
        -> US2 T026-T033 (requiere RankingRepository, store y esquema Firestore de US1)
           -> Polish T034-T036
```

- T001 y T002 pueden comenzar en paralelo; T003 también es independiente.
- T004, T005 y T006 definen tipos/contratos compartidos y deben preceder las implementaciones de datos/presentación.
- T008 es gate: registrar el acuerdo frontend/backend antes de implementar las integraciones reales.
- Dentro de US1, T009/T010, T011/T012 y T016 pueden ejecutarse en paralelo cuando T004 esté listo; T013 depende de T005/T007/T011; T014/T015 dependen de T005; T017 depende de T005/T009/T013-T016; T019 depende de T017/T021; T022-T025 dependen de la UI y repositorio listos.
- US2 comparte fundamentos, y puede desarrollarse después de completar el repositorio/datos de US1 (T013); no depende de los detalles de la UI social, salvo la ruta ya existente de ajustes.

### Parallel execution examples

```text
Setup: T001 + T002 + T003
Foundational: T004 + T006 + T007 + T008 (T005 usa los tipos al definirse)
US1 security/domain: T009 + T011 + T012 + T016
US1 screen: T014 + T015 + T021 (una vez definidos los puertos y nombres)
US2: T031 + T033 pueden prepararse en paralelo después de acordar el contrato de borrado
```

## Implementation Strategy

1. Completar setup y fundamentos; no iniciar Firebase real hasta registrar los acuerdos de contrato exigidos por Principio II.
2. Entregar US1 con fakes y tests como primer incremento verificable; conectar reglas/emulador y Firebase cuando el acuerdo esté registrado.
3. Integrar US2 después de la capa Firestore de US1, sin esperar a pulir toda la pantalla.
4. Completar documentación y ejecutar la validación final; no incluir el feature hasta pasar las reglas de privacidad/seguridad y el objetivo SC-AMI-02.
