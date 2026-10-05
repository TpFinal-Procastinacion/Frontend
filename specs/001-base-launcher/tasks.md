---
description: "Tareas de implementación para Launcher Base y Permisos"
---

# Tasks: Launcher Base y Permisos

**Input**: Design documents from `/specs/001-base-launcher/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/screen-contracts.md, quickstart.md

**Organization**: Tasks are grouped by user story to enable independent implementation and validation.

**Test policy**: Se incluyen pruebas/Previews porque la constitución exige cubrir cada UiState y verificar cada pantalla con al menos una prueba de integración.

## Conventions

- Cada tarea tiene checkbox, ID secuencial, marcador `[P]` solo si puede ejecutarse en paralelo, y etiqueta de historia solo en fases de usuario.
- El namespace inicial para las rutas Kotlin es `com.launcher.antiadiccion`; confirmarlo contra la identidad Android del equipo en T001 antes de crear archivos.
- Toda UI debe usar strings en español desde recursos y tokens compartidos; no definir colores, tipografía, espaciados, radios ni elevaciones localmente en las pantallas.
- El acuerdo de contratos frontend/backend es un gate previo a implementar el contrato correspondiente. La UI final de Ajustes también requiere acordar el estado combinado con `002-uso-y-limites`.

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: Crear el scaffold Android que todavía no existe en el repositorio.

- [x] T001 Inicializar la estructura Gradle Android en `settings.gradle.kts`, `build.gradle.kts`, `gradle.properties` y Gradle Wrapper; establecer namespace/applicationId del equipo (usar `com.launcher.antiadiccion` si no existe uno acordado) y documentar su valor en `app/build.gradle.kts`.
- [x] T002 [P] Configurar el módulo Android Compose y dependencias compatibles con minSdk 29 en `app/build.gradle.kts`, habilitando Compose, Material 3, Lifecycle/ViewModel con LiveData, DataStore y los targets de pruebas.
- [x] T003 Crear estructura por capas y recursos iniciales en `app/src/main/java/com/launcher/antiadiccion/` y `app/src/main/res/values/strings.xml`, manteniendo la separación domain/data/presentation/ui del plan.

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Acordar contratos y dejar lista la infraestructura común antes de desarrollar las historias.

**⚠️ CRITICAL**: Las fases US1–US3 dependen de completar los gates de contratos, scaffold y tema.

- [x] T004 Acordar entre frontend y backend los contratos de UiState, acciones y ViewModels de HomeScreen y PermisosScreen, incluyendo la fuente local del nombre de saludo y la regla para marcar apps sociales; registrar cualquier cambio aprobado en `specs/001-base-launcher/contracts/screen-contracts.md` antes de implementar sus pantallas.
- [x] T005 Usar el export `Figma.png` como referencia visual aprobada y definir una única fuente de tokens de Compose en `app/src/main/java/com/launcher/antiadiccion/ui/theme/LauncherTokens.kt`; documentar en `specs/001-base-launcher/research.md` los colores muestreados y las métricas aproximadas que el PNG no especifica.
- [x] T006 [P] Crear el modelo común de destinos y navegación inferior en `app/src/main/java/com/launcher/antiadiccion/ui/navigation/AppDestination.kt`, incluyendo Home, Uso, Amigos, Ajustes y Calendario.
- [x] T007 [P] Definir la interfaz del catálogo local de aplicaciones y los datos para fakes en `app/src/main/java/com/launcher/antiadiccion/data/apps/AppCatalogRepository.kt`.
- [x] T008 Implementar componentes Compose compartidos basados únicamente en `LauncherTokens` en `app/src/main/java/com/launcher/antiadiccion/ui/components/`, incluyendo tarjeta y navegación inferior reutilizables para las historias que los consumen.
- [x] T009 Crear los recursos base localizados de estados comunes, errores y destinos no disponibles en `app/src/main/res/values/strings.xml`, sin textos visibles hardcodeados en pantallas.

**Checkpoint**: el proyecto compila, los contratos de pantalla P1 están acordados, y los tokens exportados de Figma están definidos antes de aplicar estilos.

---

## Phase 3: User Story 1 - Usar el launcher como pantalla de inicio (Priority: P1) 🎯 MVP

**Goal**: Fijar la app como launcher HOME, mostrar HomeScreen y permitir listar/abrir apps y navegar por los destinos definidos.

**Independent Test**: Instalar la app en Android 10+, seleccionarla como launcher predeterminado, verificar que Home aparece al presionar Home en menos de 1 segundo, abrir apps instaladas y comprobar actualización de catálogo al instalar/desinstalar; recorrer calendario y las cuatro pestañas sin crash ni destinos inexplicados.

### Pruebas y contratos de User Story 1

- [x] T010 [P] [US1] Crear Previews o pruebas UI para Cargando, ConDatos, Vacío, Error y SinPermiso de HomeScreen en `app/src/main/java/com/launcher/antiadiccion/ui/home/HomeScreenStatePreviews.kt`.
- [x] T011 [P] [US1] Crear prueba de integración del contrato HomeScreen, botón Calendario y navegación inferior en `app/src/androidTest/java/com/launcher/antiadiccion/ui/home/HomeNavigationContractTest.kt`.

### Implementación de User Story 1

- [x] T012 [US1] Implementar `AppInstalada` con packageName no vacío, displayName, descriptor de icono, isSocial y launchable en `app/src/main/java/com/launcher/antiadiccion/domain/apps/AppInstalada.kt`.
- [x] T013 [US1] Implementar el catálogo real mediante `LauncherApps.getActivityList()` y `LauncherApps.startMainActivity()` en `app/src/main/java/com/launcher/antiadiccion/data/apps/AndroidAppCatalogRepository.kt`, resolviendo las actividades y los iconos fuera del hilo principal.
- [x] T014 [US1] Declarar la actividad HOME exportada, filtros ACTION_MAIN/CATEGORY_HOME/CATEGORY_DEFAULT y visibilidad acotada de actividades iniciables según targetSdk en `app/src/main/AndroidManifest.xml`.
- [x] T015 [US1] Implementar la consulta/solicitud consentida de ROLE_HOME y actualizar el estado al regresar del flujo de sistema en `app/src/main/java/com/launcher/antiadiccion/data/apps/DefaultLauncherManager.kt`.
- [x] T016 [US1] Registrar `LauncherApps.Callback` para cambios de paquetes y refrescar el catálogo al reanudar Home en `app/src/main/java/com/launcher/antiadiccion/data/apps/AndroidAppCatalogRepository.kt`, evitando recomputarlo durante recomposiciones.
- [x] T017 [US1] Implementar `HomeUiState` y `HomeViewModel` con LiveData, acciones abrirApp, interactuarConAviso, navegarCalendario, navegar y actualizarApps en `app/src/main/java/com/launcher/antiadiccion/presentation/home/HomeViewModel.kt`.
- [x] T018 [US1] Implementar HomeScreen con saludo, slot de avisos, accesos sociales, lista Apps, estados del contrato y apertura de apps sin depender de permisos ajenos en `app/src/main/java/com/launcher/antiadiccion/ui/home/HomeScreen.kt`.
- [x] T019 [US1] Implementar barra inferior con destinos Home/Uso/Amigos/Ajustes, botón superior de Calendario y placeholders localizados para destinos aún no entregados en `app/src/main/java/com/launcher/antiadiccion/ui/navigation/AppNavigation.kt`.
- [x] T020 [US1] Proveer fakes de catálogo para datos, vacío, carga y error en `app/src/test/java/com/launcher/antiadiccion/data/apps/FakeAppCatalogRepository.kt`, utilizables por previews/pruebas sin cambiar la UI.
- [x] T021 [US1] Medir en dispositivo el tiempo de presentación tras Home y la carga/actualización del catálogo, y registrar resultados frente a SC-001/SC-008a en `specs/001-base-launcher/quickstart.md`.

**Checkpoint**: US1 funciona por sí sola y no requiere que las pantallas de Uso, Amigos o Calendario tengan contenido real.

---

## Phase 4: User Story 2 - Entender y conceder permisos sin que la app se rompa (Priority: P1)

**Goal**: Explicar cada capacidad antes de solicitarla y deshabilitar solo la función que dependa de un permiso ausente o revocado.

**Independent Test**: Denegar/revocar cada capacidad individualmente, comprobar explicación y flujo de sistema correspondiente, revisar el estado al regresar, y confirmar que Home sigue abriendo apps con cualquiera de esos permisos ausentes.

### Pruebas y contratos de User Story 2

- [x] T022 [P] [US2] Crear Previews o pruebas UI para Cargando, ConDatos y Error de PermisosScreen en `app/src/main/java/com/launcher/antiadiccion/ui/permissions/PermisosScreenPreviews.kt`.
- [x] T023 [P] [US2] Crear prueba de integración del contrato de capacidades, explicación previa, retorno desde Settings y fallback ante denegación en `app/src/androidTest/java/com/launcher/antiadiccion/ui/permissions/PermissionsContractTest.kt`.

### Implementación de User Story 2

- [x] T024 [P] [US2] Implementar tipos `CapabilityId`, `CapabilityKind`, `CapabilityStatus`, `FeatureId` y `EstadoPermiso` según `data-model.md` en `app/src/main/java/com/launcher/antiadiccion/domain/permissions/EstadoPermiso.kt`.
- [x] T025 [US2] Crear el catálogo de capacidades con explicación, función dependiente y disponibilidad/no-disponibilidad de versión en `app/src/main/java/com/launcher/antiadiccion/domain/permissions/CapabilityCatalog.kt`, cubriendo Usage Access, overlay, calendario lectura/escritura, notificaciones, INTERNET y rol HOME.
- [x] T026 [US2] Implementar consulta y flujos de capacidades en `app/src/main/java/com/launcher/antiadiccion/data/permissions/AndroidCapabilityRepository.kt`: Usage Access y overlay a Settings, permisos runtime según API, ROLE_HOME mediante RoleManager, INTERNET como permiso normal informativo.
- [x] T027 [US2] Añadir al manifest solo permisos requeridos por esta entrega y componentes exportados correctamente en `app/src/main/AndroidManifest.xml`, sin convertir accesos especiales en falsos permisos runtime.
- [x] T028 [US2] Implementar `PermisosUiState` y `PermisosViewModel` con LiveData, solicitud precedida por explicación, apertura de Settings y refresco al reanudarse en `app/src/main/java/com/launcher/antiadiccion/presentation/permissions/PermisosViewModel.kt`.
- [x] T029 [US2] Implementar PermisosScreen con explicación, estado y acción por capacidad, aviso de función no disponible y comportamiento seguro ante denegación en `app/src/main/java/com/launcher/antiadiccion/ui/permissions/PermisosScreen.kt`.
- [x] T030 [US2] Añadir strings en español para explicaciones, estados, acciones y errores de permisos en `app/src/main/res/values/strings.xml`.
- [x] T031 [US2] Implementar fakes de permisos concedidos, denegados, revocados, no disponibles y error en `app/src/test/java/com/launcher/antiadiccion/data/permissions/FakeCapabilityRepository.kt` y comprobar el contrato de Home sin permiso en `app/src/androidTest/java/com/launcher/antiadiccion/ui/permissions/PermissionsContractTest.kt`.

**Checkpoint**: la falta de cualquier permiso no impide abrir apps, y cada pantalla/acción dependiente informa su estado sin interrumpir el resto de la app.

---

## Phase 5: User Story 3 - Ajustar preferencias generales y borrar mis datos locales (Priority: P2)

**Goal**: Persistir notificaciones, recordatorios y tema; borrar solo datos locales tras confirmación explícita.

**Independent Test**: Cambiar cada preferencia y relanzar la app para verificar persistencia; cancelar borrado y verificar que no se muta nada; confirmar borrado y verificar limpieza de historial, límites, horarios y configuración local, incluyendo error visible si falla una limpieza.

### Contrato y pruebas de User Story 3

- [x] T032 [US3] Acordar con `002-uso-y-limites` el `AjustesUiState` combinado antes de implementar la UI final y registrar el contrato aprobado en `specs/001-base-launcher/contracts/screen-contracts.md`.
- [x] T033 [P] [US3] Crear Previews o pruebas UI para Cargando, ConDatos y Error de AjustesScreen, incluyendo confirmación/cancelación de borrado, en `app/src/main/java/com/launcher/antiadiccion/ui/settings/AjustesScreenPreviews.kt`.
- [x] T034 [P] [US3] Crear pruebas de integración de persistencia, cancelación y borrado local confirmado en `app/src/androidTest/java/com/launcher/antiadiccion/ui/settings/SettingsContractTest.kt`.

### Implementación de User Story 3

- [x] T035 [US3] Implementar `PreferenciasUsuario` y enum `ThemeMode` con opciones light/dark en `app/src/main/java/com/launcher/antiadiccion/domain/settings/PreferenciasUsuario.kt`, manteniendo la preferencia separada del permiso de notificaciones.
- [x] T036 [US3] Implementar persistencia DataStore y repositorio observable de preferencias en `app/src/main/java/com/launcher/antiadiccion/data/settings/DataStorePreferencesRepository.kt`.
- [x] T037 [US3] Implementar contrato de borrado local por categorías Historial, Límites, Horarios y Configuración en `app/src/main/java/com/launcher/antiadiccion/domain/settings/LocalDataEraser.kt`; permitir conectar almacenes presentes/futuros sin añadir borrado remoto.
- [x] T038 [US3] Implementar orquestación de borrado confirmado, cancelación no destructiva y propagación explícita de errores en `app/src/main/java/com/launcher/antiadiccion/data/settings/LocalDataDeletionCoordinator.kt`.
- [x] T039 [US3] Implementar `AjustesUiState` y `AjustesViewModel` con LiveData, acciones cambiarPreferencia/solicitarBorrado/confirmarBorrado/cancelarBorrado en `app/src/main/java/com/launcher/antiadiccion/presentation/settings/AjustesViewModel.kt`.
- [x] T040 [US3] Implementar AjustesScreen para los interruptores de notificaciones, recordatorios y tema, diálogo de confirmación y estados de progreso/éxito/error en `app/src/main/java/com/launcher/antiadiccion/ui/settings/AjustesScreen.kt`, usando únicamente tokens y contrato combinado aprobado.
- [x] T041 [US3] Añadir strings localizados de preferencias, confirmación de borrado y resultados en `app/src/main/res/values/strings.xml`.
- [x] T042 [US3] Implementar fakes de preferencias y borrado para probar persistencia, cancelación, éxito y fallo sin almacenamiento real en `app/src/test/java/com/launcher/antiadiccion/data/settings/FakeSettingsRepositories.kt`; validar escenarios en `app/src/androidTest/java/com/launcher/antiadiccion/ui/settings/SettingsContractTest.kt`.

**Checkpoint**: preferencias sobreviven al reinicio simulado y el borrado solo ocurre tras confirmación y cubre las cuatro categorías locales especificadas.

---

## Phase 6: Polish & Cross-Cutting Concerns

**Purpose**: Validar los requisitos transversales sin ampliar el alcance funcional.

- [x] T043 [P] Verificar que las pantallas y componentes de esta feature consumen solo los tokens compartidos y que los valores visuales hardcodeados son cero en `app/src/main/java/com/launcher/antiadiccion/ui/`.
- [x] T044 [P] Revisar textos en recursos, escala de fuente, contraste y targets táctiles para HomeScreen, PermisosScreen y AjustesScreen en `app/src/main/res/values/strings.xml` y `app/src/main/java/com/launcher/antiadiccion/ui/`.
- [x] T045 Ejecutar las validaciones unitarias e instrumentales del quickstart con dispositivo API 29+ y API 33+ cuando aplique, y registrar comandos/resultados en `specs/001-base-launcher/quickstart.md`.
- [ ] T046 Validar SC-001, SC-005, SC-006, SC-008a y SC-TOK-01 en `app/src/androidTest/java/com/launcher/antiadiccion/` y documentar cualquier limitación reproducible en `specs/001-base-launcher/quickstart.md`. Pendiente: SC-001 no pasa de forma estable; último retorno a HOME: 1609 ms frente a <1000 ms.

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: independiente; T002/T003 dependen de que T001 establezca el scaffold y el namespace.
- **Foundational (Phase 2)**: depende del scaffold. T004 y T005 son gates que deben completarse antes de codificar los contratos P1 o aplicar estilos.
- **US1 y US2 (P1)**: dependen de Setup y Foundation. No dependen una de otra y pueden avanzar en paralelo una vez acordados sus contratos.
- **US3 (P2)**: depende de Setup/Foundation y del acuerdo del contrato compartido con `002` (T032); es independiente del comportamiento de US1/US2 una vez resueltos esos requisitos.
- **Polish**: depende de las tres historias que se pretendan entregar.

### User Story Dependencies

- **US1 (P1)**: Foundation completa; no requiere contenido real de Uso, Amigos o Calendario.
- **US2 (P1)**: Foundation completa; debe preservar lanzamiento de apps de US1 cuando falte cualquier permiso.
- **US3 (P2)**: Foundation completa y contrato de Ajustes combinado acordado con `002`; el borrado Firebase de `005` está fuera de alcance de estas tareas.

### Parallel Opportunities

- **Setup**: T002 y T003 pueden prepararse en paralelo tras T001 cuando el scaffold y namespace estén definidos.
- **Foundation**: T006 y T007 trabajan en rutas separadas; T008 requiere tokens disponibles desde T005 para su acabado visual.
- **US1**: T010 y T011 son tareas de pruebas independientes. Tras completarlas, T013 (catálogo) y T015 (rol HOME) pueden ejecutarse en paralelo en rutas distintas; T017 depende del catálogo y T018 depende del ViewModel. Evitar paralelizar cambios en `AndroidManifest.xml` (T014/T027) porque editan el mismo archivo.
- **US2**: T022 y T023 son independientes; el catálogo de capacidades (T025) puede avanzar en paralelo con infraestructura Android (T026) después de T024, siempre coordinando el tipo compartido.
- **US3**: T033 y T034 son pruebas independientes una vez acordado T032; después T035 y T037 pueden avanzar en paralelo, T036 depende de T035 y T038 depende de T037.
- **Entre historias**: US1 y US2 pueden ejecutarse por equipos distintos tras Foundation; US3 puede empezar su modelo/persistencia tras agreement de Ajustes, integrándose con UI más tarde.

### Parallel Execution Examples

```text
US1 (tras Foundation y contrato acordado):
- T010 HomeScreen previews/estados
- T011 integración navegación/Home

US3 (tras acuerdo T032):
- T033 previews/estados de Ajustes
- T034 integración de preferencias/borrado
- T036 repositorio DataStore
- T037 interfaz de borrado local

US2 (tras Foundation y contrato acordado):
- T022 previews/estados de permisos
- T023 integración de permisos
```

### Implementation Strategy

1. Crear scaffold y completar gates de contrato/tokens.
2. Entregar US1 como MVP: launcher HOME, HomeScreen, catálogo/apertura, actualización y navegación.
3. Añadir US2 de forma paralela o incremental, validando primero permisos denegados y continuidad de Home.
4. Añadir US3 después de acordar el UiState compartido con `002`; validar cancelación y borrado local por fake antes del almacenamiento real.
5. Ejecutar pruebas instrumentales en API 29+ y la revisión transversal de rendimiento, privacidad, accesibilidad y tokens.
