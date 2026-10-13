---
description: "Tareas de implementación frontend para Uso y Límites por App"
---

# Tasks: Uso y Límites por App

**Input**: Documentos de diseño en `/specs/002-uso-y-limites/`

**Prerequisites**: `plan.md`, `spec.md`, `research.md`, `data-model.md`, `contracts/screen-contracts.md`, `quickstart.md`

**Tests**: Incluidos porque la constitución exige preview o prueba de UI para cada UiState y al menos una prueba de integración por pantalla/contrato.

**Scope**: Implementar presentación Android Compose y contratos/fakes frontend. No implementar medición de uso, persistencia de límites, notificaciones de sistema, cálculo de umbrales/tiempo, reinicio diario ni enforcement de bloqueo.

**Format**: Cada tarea usa `- [ ] T### [P?] [US#?] descripción con ruta de archivo`.

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: Resolver los acuerdos de contrato y diseño requeridos antes de tocar las pantallas.

- [X] T001 Acordar con backend el contrato final de límites (modos bloqueada/limitada/sin límite, posición y rango del deslizador, estados de emergencia) y registrar el acuerdo en `specs/002-uso-y-limites/contracts/screen-contracts.md`.
- [X] T002 [P] Proponer y obtener aprobación del diseño de `LimiteAlcanzadoScreen` usando tokens existentes, y registrar la decisión en `specs/002-uso-y-limites/spec.md`.

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Crear el tipo semántico de límite compartido por Uso y Ajustes.

- [X] T003 [P] Crear `LimiteDiario` en `app/src/main/java/com/launcher/antiadiccion/domain/usage/LimiteDiario.kt` con variantes `Bloqueada`, `Limitada(minutos: Int)` —minutos como entero no negativo— y `SinLimite`, sin valores centinela.

**Checkpoint**: T001–T003 deben estar completos antes de comenzar las historias de usuario.

## Phase 3: User Story 1 - Ver mi uso de hoy y su progreso (Priority: P1) 🎯 MVP

**Goal**: Presentar total de hoy, variación respecto a ayer, siete días de uso y progreso por app usando estados que entrega el contrato.

**Independent Test**: Montar `UsoScreen` con fakes de datos bajos, cercanos al límite y excedidos; verificar total/variación, siete valores diarios, progreso y porcentaje provistos, además de `Loading`, `Empty`, `Error` y `MissingPermission`. Esta prueba no mide el uso del dispositivo ni verifica reinicios backend.

### Tests for User Story 1

- [X] T004 [P] [US1] Crear `UsoScreenStateTest` en `app/src/test/java/com/launcher/antiadiccion/ui/usage/UsoScreenStateTest.kt` para los cinco estados, datos de hoy/ayer, siete puntos, progreso, error, permiso y callbacks.

### Implementation for User Story 1

- [X] T005 [P] [US1] Definir los modelos de resumen diario y por app en `app/src/main/java/com/launcher/antiadiccion/domain/usage/UsoResumen.kt` y `UsoUiState` inmutable en `app/src/main/java/com/launcher/antiadiccion/presentation/usage/UsoUiState.kt`; incluir total de hoy, variación, siete puntos ordenados y filas con `LimiteDiario`/porcentaje entregados.
- [X] T006 [US1] Crear `UsoViewModel` y la interfaz de datos reemplazable por fake en `app/src/main/java/com/launcher/antiadiccion/presentation/usage/UsoViewModel.kt` y `app/src/main/java/com/launcher/antiadiccion/data/usage/UsoRepository.kt`; exponer `LiveData<UsoUiState>`, refresco y selección de app sin consultar APIs Android ni calcular estadísticas en UI.
- [X] T007 [US1] Implementar `UsoScreen` y su gráfico/filas en `app/src/main/java/com/launcher/antiadiccion/ui/usage/UsoScreen.kt` y `app/src/main/java/com/launcher/antiadiccion/ui/usage/UsoChart.kt`, consumiendo valores preparados y tokens compartidos.
- [X] T008 [P] [US1] Añadir a `app/src/main/res/values/strings.xml` los textos localizados de UsoScreen, carga, vacío, error, falta de permiso, variación y descripciones accesibles del gráfico.
- [X] T009 [US1] Crear previews con datos fake para cada variante de `UsoUiState` en `app/src/main/java/com/launcher/antiadiccion/ui/usage/UsoScreenPreviews.kt`.
- [X] T010 [US1] Crear `UsoScreenIntegrationTest` en `app/src/androidTest/java/com/launcher/antiadiccion/ui/usage/UsoScreenIntegrationTest.kt` para verificar presentación con fake, refresco, selección y navegación solicitada ante permiso faltante.

**Checkpoint**: La pantalla debe presentar correctamente todos los estados y datos fake sin depender de `003-modo-focus`, calendario ni ranking.

## Phase 4: User Story 2 - Fijar y respetar límites por app (Priority: P1)

**Goal**: Permitir configurar límites desde Ajustes, desplegar el resto de apps, presentar avisos y mostrar la pantalla de límite/emergencia conforme a los estados recibidos.

**Independent Test**: Usar fakes en AjustesScreen y LimiteAlcanzadoScreen; verificar los dos extremos y un valor intermedio del deslizador, “Ver más apps”, preservación de preferencias/borrado, avisos neutrales, confirmación/cancelación de emergencia y presentación explícita de éxito/error. No se comprueba el bloqueo real ni la concesión de minutos backend.

### Tests for User Story 2

- [X] T011 [P] [US2] Crear `AjustesScreenLimitTest` en `app/src/test/java/com/launcher/antiadiccion/ui/settings/AjustesScreenLimitTest.kt` para los extremos y un punto intermedio, expansión, paquete/posición emitidos y preservación de preferencias/borrado.
- [X] T012 [P] [US2] Crear `LimiteAlcanzadoScreenStateTest` en `app/src/test/java/com/launcher/antiadiccion/ui/limit/LimiteAlcanzadoScreenStateTest.kt` para carga, datos, emergencia disponible/no disponible, confirmación, cancelación, error y acciones alternativas.

### Implementation for User Story 2

- [X] T013 [P] [US2] Modelar `LimiteApp` y el estado visual de su control en `app/src/main/java/com/launcher/antiadiccion/domain/usage/LimiteApp.kt`, identificando app por `packageName` no vacío y conservando por separado `Bloqueada`, `Limitada(minutos)` y `SinLimite`.
- [X] T014 [US2] Extender `AjustesUiState` y `AjustesViewModel` en `app/src/main/java/com/launcher/antiadiccion/presentation/settings/AjustesUiState.kt` y `app/src/main/java/com/launcher/antiadiccion/presentation/settings/AjustesViewModel.kt` con apps iniciales/restantes, expansión, posición normalizada y callbacks acordados; confirmar el límite al soltar el control y preservar preferencias/borrado.
- [X] T015 [US2] Añadir filas de límite, Slider accesible, etiquetas semánticas y acción “Ver más apps” a `app/src/main/java/com/launcher/antiadiccion/ui/settings/AjustesScreen.kt`, delegando cambios y expansión a callbacks.
- [X] T016 [US2] Extender la presentación de avisos de umbral neutrales usando los `HomeAlert` existentes en `app/src/main/java/com/launcher/antiadiccion/ui/home/HomeScreen.kt` y `app/src/main/java/com/launcher/antiadiccion/presentation/home/HomeUiState.kt`, sin calcular porcentajes ni decidir cuándo avisar.
- [X] T017 [US2] Crear `LimiteAlcanzadoUiState` y `LimiteAlcanzadoViewModel` en `app/src/main/java/com/launcher/antiadiccion/presentation/limit/LimiteAlcanzadoUiState.kt` y `app/src/main/java/com/launcher/antiadiccion/presentation/limit/LimiteAlcanzadoViewModel.kt` con acciones de solicitar/confirmar/cancelar emergencia, cerrar y abrir alternativa; representar porcentaje/resultado entregados, sin calcular uso ni conceder minutos en frontend.
- [X] T018 [US2] Implementar `LimiteAlcanzadoScreen` en `app/src/main/java/com/launcher/antiadiccion/ui/limit/LimiteAlcanzadoScreen.kt` con mensaje no culpabilizante, app/tiempo/progreso recibidos, alternativas y diálogo “¿Seguro?” que informa los 10 minutos extra definidos por la especificación cuando la emergencia está disponible.
- [X] T019 [P] [US2] Añadir textos localizados de límites, avisos y emergencia en `app/src/main/res/values/strings.xml`, incluyendo estados disponibles/no disponibles, confirmación y error.
- [X] T020 [US2] Crear previews de Ajustes con apps limitadas y de cada variante aplicable de `LimiteAlcanzadoUiState` en `app/src/main/java/com/launcher/antiadiccion/ui/settings/AjustesScreenPreviews.kt` y `app/src/main/java/com/launcher/antiadiccion/ui/limit/LimiteAlcanzadoScreenPreviews.kt`.
- [X] T021 [US2] Crear pruebas de integración con fakes para Ajustes y LimiteAlcanzado en `app/src/androidTest/java/com/launcher/antiadiccion/ui/settings/AjustesLimitIntegrationTest.kt` y `app/src/androidTest/java/com/launcher/antiadiccion/ui/limit/LimiteAlcanzadoIntegrationTest.kt`, verificando callbacks, estados y que un error no se muestre como concesión exitosa.

**Checkpoint**: Ajustes y LimiteAlcanzado deben funcionar con fakes sin implementar persistencia, notificaciones del sistema ni bloqueo global.

## Phase 5: Polish & Cross-Cutting Concerns

**Purpose**: Integrar destinos, validar el acceso rápido y cerrar accesibilidad/localización del flujo completo.

- [X] T022 Integrar `UsoScreen` en el destino `AppDestination.Uso` y conectar estado/refresco/navegación a PermisosScreen en `app/src/main/java/com/launcher/antiadiccion/ui/navigation/AppNavigation.kt`.
- [X] T023 Integrar el evento backend con paquete/estado bloqueado para abrir `LimiteAlcanzadoScreen` como pantalla normal de la app en `app/src/main/java/com/launcher/antiadiccion/ui/navigation/AppNavigation.kt`; mantener los cambios de límites únicamente en Ajustes.
- [X] T024 Crear `HomeLimitNavigationTest` en `app/src/androidTest/java/com/launcher/antiadiccion/ui/navigation/HomeLimitNavigationTest.kt` y comprobar que el recorrido desde Home permite cambiar el límite en tres interacciones o menos.
- [X] T025 [P] Revisar semántica de lectores de pantalla, escalado de fuente, targets táctiles, tema y ausencia de valores visuales hardcodeados en `app/src/main/java/com/launcher/antiadiccion/ui/usage/`, `app/src/main/java/com/launcher/antiadiccion/ui/limit/`, `app/src/main/java/com/launcher/antiadiccion/ui/settings/` y `app/src/main/res/values/strings.xml`; registrar el resultado en `specs/002-uso-y-limites/quickstart.md`.
- [X] T026 Ejecutar los escenarios de `specs/002-uso-y-limites/quickstart.md`, `.\gradlew.bat :app:testDebugUnitTest`, `.\gradlew.bat :app:connectedDebugAndroidTest` y `.\gradlew.bat :app:assembleDebug`; registrar resultados y límites de validación frontend en `specs/002-uso-y-limites/quickstart.md`.

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: sin prerequisitos del feature. T001 y T002 pueden avanzar en paralelo porque actualizan artefactos distintos.
- **Foundational (Phase 2)**: depende de la aprobación de contrato T001; T003 bloquea las historias que usan el tipo semántico compartido.
- **User Stories (Phase 3–4)**: comienzan después de T003. US1 y US2 pueden implementarse en paralelo hasta la integración de navegación; la implementación en `AppNavigation.kt` queda al final para evitar conflictos de edición.
- **Polish (Phase 5)**: T022–T023 requieren las pantallas/estados de ambas historias; T024 requiere T023. T026 es la validación final.

### User Story Dependencies

- **US1 (P1)**: depende del contrato y `LimiteDiario`; no depende de US2. La prueba independiente usa fakes.
- **US2 (P1)**: depende del contrato y `LimiteDiario`; no depende de US1 para sus pantallas o pruebas fake. La integración con la navegación compartida se valida en Polish.

### Parallel Opportunities

- T001 y T002 son independientes.
- Tras T001, T003 puede avanzar en paralelo con el trabajo visual Figma T002.
- En US1, T004 y T005 trabajan en archivos distintos; después de T005, T006 y T007 pueden avanzar en paralelo. T008 puede prepararse en `strings.xml` sin editar pantallas.
- En US2, T011 y T012 pueden avanzar en paralelo con T013 y T017; Ajustes (T014–T015) y pantalla de límite (T017–T018) son flujos separables. Home alerts (T016) usa archivos distintos.
- US1 y US2 pueden ser implementadas por personas distintas una vez completada la fundación; coordinar los cambios al archivo común `strings.xml`.
- T025 es independiente de la validación automatizada T026 una vez integradas las pantallas.

### Parallel Example: User Story 1

Después de T003, pueden desarrollarse en paralelo la prueba `UsoScreenStateTest.kt` (T004) y los modelos `UsoUiState.kt` (T005). Tras T005, `UsoViewModel.kt`/`UsoRepository.kt` (T006) y `UsoScreen.kt`/`UsoChart.kt` (T007) trabajan en archivos separados; integrar cuando ambos estén listos.

### Parallel Example: User Story 2

Después de T003, las pruebas `AjustesScreenLimitTest.kt` (T011) y `LimiteAlcanzadoScreenStateTest.kt` (T012) son independientes. La pantalla Ajustes (T014–T015) y el estado/pantalla de límite (T017–T018) también pueden avanzar en paralelo; coordinar Home alerts (T016) si HomeScreen se modifica en otra rama.

## Implementation Strategy

### MVP First (User Story 1 Only)

1. Completar acuerdos y diseño en Phase 1, y `LimiteDiario` en Phase 2.
2. Implementar US1 con fakes, cinco estados, gráfico de siete días y prueba de integración.
3. Integrar la pestaña Uso y validar `quickstart.md`.
4. Demostrar visibilidad de uso con datos fake; no declarar medidas backend verificadas.

### Incremental Delivery

1. Completar US1 como primer incremento visual.
2. Añadir controles de límites, avisos y pantalla de límite de US2 con fakes.
3. Integrar las dos rutas de navegación y verificar el máximo de tres interacciones.
4. Ejecutar pruebas unitarias, de integración y build; documentar que medición/enforcement requiere integración backend aparte.

## Notes

- `[P]` solo marca tareas en archivos distintos que pueden hacerse en paralelo sin depender de trabajo incompleto.
- Las tareas de prueba preceden a la implementación de su historia y cubren contratos/UI, no reglas backend.
- Todos los controles muestran el estado devuelto; no convierten errores en éxito ni completan cambios de forma silenciosa.
- Los criterios SC-002, SC-007 y SC-008b de medición, rollover y rendimiento del cálculo deben validarse por backend/plataforma; no son evidencia de aceptación del frontend.
