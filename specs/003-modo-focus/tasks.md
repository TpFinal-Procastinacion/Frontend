---
description: "Tareas de implementación frontend para Modo Focus"
---

# Tasks: Modo Focus

**Input**: Documentos de diseño en `/specs/003-modo-focus/`

**Prerequisites**: `plan.md`, `spec.md`, `research.md`, `data-model.md`, `contracts/screen-contracts.md`, `quickstart.md`

**Tests**: Incluidos porque la constitución exige pruebas/preview por cada estado aplicable de `UiState` y al menos una integración por pantalla/contrato.

**Scope**: Implementar configuración, activación manual, navegación y presentación Compose con contratos/fakes locales; extender la pantalla compartida de bloqueo de `002`. No implementar persistencia real, evaluación del horario, temporizadores del sistema ni enforcement de apps.

**Format**: Cada tarea usa `- [ ] T### [P?] [US#?] descripción con ruta de archivo`.

## Phase 1: Setup (Shared Agreements)

**Purpose**: Completar los acuerdos contractuales y visuales que bloquean la implementación.

- [X] T001 [P] Acordar con backend las opciones de duración, horario semanal en hora local, sesión efectiva, prioridad y campos de bloqueo combinado; registrar la aprobación en `specs/003-modo-focus/contracts/screen-contracts.md` y sincronizar la extensión compartida en `specs/002-uso-y-limites/contracts/screen-contracts.md`.
- [X] T002 [P] Diseñar y aprobar el frame de `ModoFocusConfigScreen` con tokens existentes y registrar el nombre coincidente del frame/pantalla en `specs/003-modo-focus/spec.md`.

**Checkpoint**: T001 y T002 deben completarse antes de implementar interfaces o pantallas; la capa de datos seguirá siendo fake hasta integrar backend.

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Definir tipos de dominio y la frontera de datos necesarios para la historia.

- [X] T003 Crear `DuracionFocus` en `app/src/main/java/com/launcher/antiadiccion/domain/focus/DuracionFocus.kt`, `HorarioFocus` en `app/src/main/java/com/launcher/antiadiccion/domain/focus/HorarioFocus.kt`, `PrioridadFocus` en `app/src/main/java/com/launcher/antiadiccion/domain/focus/PrioridadFocus.kt`, `ModoFocusConfig` en `app/src/main/java/com/launcher/antiadiccion/domain/focus/ModoFocusConfig.kt`, `SesionModoFocus` en `app/src/main/java/com/launcher/antiadiccion/domain/focus/SesionModoFocus.kt` y `CausaBloqueoApp` en `app/src/main/java/com/launcher/antiadiccion/domain/focus/CausaBloqueoApp.kt`; cumplir las restricciones del modelo: `packageName` es “Clave estable no vacía”, las apps seleccionadas son “Referencias únicas a apps elegibles”, `daysOfWeek` contiene “Al menos un día de la semana”, `durationMinutes` es “Mayor que cero”, `manualDurationMinutes` “Debe ser una de las opciones disponibles.”, las duraciones disponibles son “Opciones positivas” y “no vacía cuando Focus puede activarse manualmente”, `schedules` tiene “IDs únicos”, `endsAt` es un “Instante posterior al inicio”, `remainingSeconds` es un “Valor no negativo” y `CausasBloqueoApp` no es vacío.
- [X] T004 Definir `ModoFocusRepository` y sus resultados tipados de carga/guardado/activación manual en `app/src/main/java/com/launcher/antiadiccion/data/focus/ModoFocusRepository.kt`, sin persistencia ni APIs Android en el contrato.

**Checkpoint**: Los tipos y la interfaz deben poder consumirse desde fakes; el catálogo de apps elegibles mantiene `packageName` como identidad y excluye teléfono, emergencias y ajustes del sistema.

## Phase 3: User Story 1 - Activar Modo Focus (Priority: P2)

**Goal**: Configurar apps, duración manual, horarios recurrentes y prioridad; activar con duración o programación, y mostrar el motivo/tiempo restante de forma coherente con el bloqueo diario.

**Independent Test**: Con un repositorio fake y reloj controlado, elegir apps elegibles, configurar una duración corta, activar manualmente y verificar `ModoFocusConfigScreen` y la pantalla de bloqueo compartida. Crear un horario por días/hora local/duración y simular su sesión y expiración sin esperar al reloj del sistema. Cuando coincidan Focus y límite diario, verificar que la prioridad cambia el motivo/tiempo destacados, que ambos bloqueos continúan vigentes y que la causa restante sigue bloqueando al expirar la otra. Confirmar que apps de teléfono, emergencias y ajustes no se ofrecen para selección. No se declara probado el scheduler o enforcement real del backend.

### Tests for User Story 1

- [X] T005 [P] [US1] Crear `ModoFocusModelsTest` en `app/src/test/java/com/launcher/antiadiccion/domain/focus/ModoFocusModelsTest.kt` y `ModoFocusViewModelTest` en `app/src/test/java/com/launcher/antiadiccion/presentation/focus/ModoFocusViewModelTest.kt` para invariantes, carga, selección, duración, CRUD de horarios, prioridad, activación manual y errores sin éxito falso.
- [X] T006 [P] [US1] Crear `ModoFocusConfigScreenStateTest` en `app/src/test/java/com/launcher/antiadiccion/ui/focus/ModoFocusConfigScreenStateTest.kt` para `Loading`, `Data` y `Error`, apps elegibles, duración, horarios, prioridad, callbacks, accesibilidad y ausencia de controles de permisos no aplicables.
- [X] T007 [P] [US1] Extender `LimiteAlcanzadoScreenStateTest` en `app/src/test/java/com/launcher/antiadiccion/ui/limit/LimiteAlcanzadoScreenStateTest.kt` para causa solo Focus, solo límite y causas combinadas; comprobar que la prioridad selecciona el motivo/tiempo mostrado y no elimina el bloqueo restante.
- [X] T008 [P] [US1] Crear `ModoFocusConfigIntegrationTest` en `app/src/androidTest/java/com/launcher/antiadiccion/ui/focus/ModoFocusConfigIntegrationTest.kt` y ampliar `LimiteAlcanzadoIntegrationTest` en `app/src/androidTest/java/com/launcher/antiadiccion/ui/limit/LimiteAlcanzadoIntegrationTest.kt` para navegación desde Ajustes, acciones con fake y presentación del bloqueo combinado.

### Implementation for User Story 1

- [X] T009 [US1] Implementar `ModoFocusViewModel` y `ModoFocusConfigUiState` en `app/src/main/java/com/launcher/antiadiccion/presentation/focus/ModoFocusViewModel.kt` y `app/src/main/java/com/launcher/antiadiccion/presentation/focus/ModoFocusConfigUiState.kt`; exponer `LiveData`, refresco y acciones de selección, duración, horarios, prioridad y activación; propagar errores del repositorio.
- [X] T010 [US1] Implementar `ModoFocusConfigScreen` en `app/src/main/java/com/launcher/antiadiccion/ui/focus/ModoFocusConfigScreen.kt` con lista de apps seleccionables, opciones de duración recibidas, gestión de horarios, prioridad y activación manual; consumir exclusivamente `UiState`/callbacks, strings localizados y tokens, sin resolver horarios ni reglas de bloqueo en composición.
- [X] T011 [US1] Añadir el destino Focus no inferior y conectarlo desde `AjustesScreen` en `app/src/main/java/com/launcher/antiadiccion/ui/navigation/AppDestination.kt`, `app/src/main/java/com/launcher/antiadiccion/ui/navigation/AppNavigation.kt` y `app/src/main/java/com/launcher/antiadiccion/ui/settings/AjustesScreen.kt`; navegar a `ModoFocusConfigScreen` mediante callbacks/ViewModel.
- [X] T012 [US1] Extender el estado y la carga del bloqueo compartido en `app/src/main/java/com/launcher/antiadiccion/presentation/limit/LimiteAlcanzadoUiState.kt`, `app/src/main/java/com/launcher/antiadiccion/presentation/limit/LimiteAlcanzadoViewModel.kt` y `app/src/main/java/com/launcher/antiadiccion/data/usage/LimiteAlcanzadoRepository.kt` para recibir causas, prioridad mostrada y tiempo restante desde el contrato, preservando los casos existentes de límite.
- [X] T013 [US1] Extender `LimiteAlcanzadoScreen` en `app/src/main/java/com/launcher/antiadiccion/ui/limit/LimiteAlcanzadoScreen.kt` para presentar bloqueo solo Focus o combinado y su tiempo restante recibido; mantener la presentación existente de solo límite y no calcular ni aplicar bloqueos en UI.
- [X] T014 [P] [US1] Añadir textos, etiquetas accesibles, errores, duración, días, horarios y motivos de bloqueo en `app/src/main/res/values/strings.xml`; no introducir texto visible hardcodeado en las pantallas.
- [X] T015 [US1] Crear previews con fake para `Loading`, `Data` y `Error` de `ModoFocusConfigUiState` en `app/src/main/java/com/launcher/antiadiccion/ui/focus/ModoFocusConfigScreenPreviews.kt` y variantes Focus/límite/combinado de `LimiteAlcanzadoUiState` en `app/src/main/java/com/launcher/antiadiccion/ui/limit/LimiteAlcanzadoScreenPreviews.kt`.

**Checkpoint**: La historia debe ser demostrable con repositorios y reloj fake; la UI no depende del scheduler, almacenamiento ni enforcement reales.

## Phase 4: Polish & Cross-Cutting Concerns

**Purpose**: Validar la integración frontend y el alcance declarado.

- [X] T016 Ejecutar las pruebas Focus y compilación descritas en `specs/003-modo-focus/quickstart.md` (`.\gradlew.bat :app:testDebugUnitTest --tests "*ModoFocus*"`, pruebas instrumentadas de Focus/bloqueo y `.\gradlew.bat :app:assembleDebug`); resolver fallos del alcance antes de declarar la historia completa.

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: T001 y T002 son independientes y pueden avanzar en paralelo; ambas bloquean las pantallas. T001 es requisito antes de implementar contratos/modelos compartidos.
- **Foundational (Phase 2)**: T003 depende del acuerdo T001; T004 depende de T003 y T001. Ambas tareas bloquean User Story 1.
- **User Story 1 (Phase 3)**: depende de T001–T004. Las pruebas T005–T008 pueden avanzar en paralelo tras la fundación; las tareas de implementación dependen de sus pruebas/contratos correspondientes.
- **Polish (Phase 4)**: T016 requiere integración terminada en T009–T015.

### User Story Dependencies

- **User Story 1 (P2)**: única historia de esta especificación; depende de los acuerdos y la fundación, no de `004-calendario` ni `005-amigos-ranking`. Requiere `001-base-launcher` para catálogo, tema y navegación y `002-uso-y-limites` para el contrato de límite/pantalla compartida.

### Parallel Opportunities

- T001 y T002 trabajan en contratos y diseño/Figma, respectivamente.
- Tras T003, T004 trabaja en la interfaz fakeable de datos.
- T005, T006, T007 y T008 cubren archivos de pruebas distintos y pueden prepararse en paralelo después de completar T001–T004.
- Tras las pruebas, T009 (ViewModel), T010 (pantalla Focus), T012 (estado/repositorio de bloqueo) y T014 (strings) pueden avanzar en paralelo; coordinar T014 con cualquier otra edición de `strings.xml`.
- T011 requiere la pantalla T010; T013 requiere el estado T012; T015 requiere T010/T013; T016 requiere todo el incremento.

### Parallel Example: User Story 1

```text
# Después de T001–T004:
T005 (tests de dominio/ViewModel) || T006 (tests de pantalla Focus)
T007 (tests de bloqueo compartido) || T008 (tests instrumentados)

# Tras completar las pruebas:
T009 (ViewModel) || T010 (pantalla Focus) || T012 (contrato/repositorio de bloqueo) || T014 (strings)
T011 después de T010; T013 después de T012; T015 después de T010 y T013; T016 al final.
```

## Implementation Strategy

### MVP

Esta especificación contiene una sola historia (P2), por lo que el incremento mínimo es completar US1 con fake: configurar y activar Focus, navegar desde Ajustes y mostrar el bloqueo compartido con el tiempo correcto. No dividir ni declarar como MVP aislado solo la pantalla de configuración, porque no validaría la prueba independiente de la historia.

### Incremental Delivery

1. Cerrar aprobación del contrato y del frame; fijar los tipos y la interfaz reemplazable por fake.
2. Implementar y probar configuración/activación manual con el reloj fake.
3. Añadir edición de horarios y entrada desde Ajustes.
4. Integrar la presentación de causa/tiempo en el bloqueo compartido y verificar el escenario de ambos bloqueos.
5. Validar build, pruebas UI e instrumentadas; dejar la precisión real del scheduler y enforcement para las pruebas backend/plataforma.

## Notes

- Todas las tareas siguen el formato checklist `- [ ] T### [P?] [US1?] ...` y especifican al menos una ruta de archivo.
- `[P]` solo marca tareas en archivos distintos y sin dependencia de implementación pendiente.
- Los tests verifican el contrato frontend con fakes; no prueban por sí solos la precisión de ±1 minuto (SC-002b) ni el enforcement Android.
- Los cambios a `LimiteAlcanzadoScreen` deben preservar comportamiento y pruebas de `002-uso-y-limites`.
