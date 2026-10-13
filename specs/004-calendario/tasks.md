---
description: "Implementation tasks for Calendario"
---

# Tasks: Calendario

**Input**: Design documents from `/specs/004-calendario/`

**Prerequisites**: [plan.md](./plan.md), [spec.md](./spec.md), [research.md](./research.md), [data-model.md](./data-model.md), [contracts/screen-contracts.md](./contracts/screen-contracts.md)

**Tests**: Included because the specification provides an independent test and acceptance scenarios, the plan requires tests for each UI state, and Constitution Principle XII requires UI-state and screen-contract tests.

**Organization**: Tasks are grouped by the feature's single user story to keep it independently implementable and testable.

## Format

Every task follows `- [ ] T### [P?] [US1?] Description with file path`. `[P]` means the task can run in parallel without editing the same files as another task in its parallel group. `[US1]` maps to User Story 1.

## Phase 1: Setup

**Purpose**: Add the local persistence dependency required by this feature.

- [X] T001 Configure a single Room runtime/KTX/compiler version, Room testing dependency, and KSP plugin compatible with Kotlin 2.2.21 in `build.gradle.kts` and `app/build.gradle.kts`.

## Phase 2: Foundational

**Purpose**: Enable only the platform access that blocks the calendar story.

- [X] T002 Declare `READ_CALENDAR` in `app/src/main/AndroidManifest.xml` and enable `CapabilityId.ReadCalendar` in `app/src/main/java/com/launcher/antiadiccion/domain/permissions/CapabilityCatalog.kt`; preserve the existing runtime grant flow in `app/src/main/java/com/launcher/antiadiccion/data/permissions/AndroidCapabilityRepository.kt` and do not enable/request `WRITE_CALENDAR`.

**Checkpoint**: Room code generation and calendar read permission are ready before User Story 1 work starts.

## Phase 3: User Story 1 - Organizar mi día con el calendario del teléfono (Priority: P2)

**Goal**: Browse this week's calendar events, select a day, and mark an event series complete using app-local Room storage without modifying Calendar Provider.

**Independent Test**: With a fake calendar repository containing events on multiple days, two events at the same time, and one empty day, open CalendarioScreen from HomeScreen, verify today's highlight and event times, select another day and the empty day, then mark a task complete. Verify the completion appears in less than one second, survives reopening the local database/app, applies to all occurrences in the same event series, and leaves the provider event unchanged. Denying/revoking `READ_CALENDAR` must show `SinPermiso`; confirming local-data deletion removes completion rows.

### Tests for User Story 1

> Write these tests first and verify they fail for the missing feature before implementing the corresponding production behavior.

- [X] T003 [P] [US1] Add Room DAO tests in `app/src/test/java/com/launcher/antiadiccion/data/calendar/CalendarCompletionDaoTest.kt` for the `(calendarId, eventId)` primary key, series-wide completion, transactional toggling, completed-series count, persistence after closing/reopening the database, and delete-all behavior.
- [X] T004 [P] [US1] Add read-only Calendar Provider mapping tests in `app/src/test/java/com/launcher/antiadiccion/data/calendar/AndroidCalendarioRepositoryTest.kt` for weekly instance queries, local dates/all-day events, stable ordering by start time then `(calendarId, eventId)`, duplicate-time rows, Room-state merging, and query/provider failures; verify the adapter does not update or delete provider rows.
- [X] T005 [P] [US1] Add `CalendarioViewModel` tests in `app/src/test/java/com/launcher/antiadiccion/presentation/calendar/CalendarioViewModelTest.kt` for loading/data/empty/error/missing-permission states, day selection within the visible week, toggling the composite task identity, explicit persistence failures, refresh, and permission revocation.
- [X] T006 [P] [US1] Add Compose state and interaction tests in `app/src/test/java/com/launcher/antiadiccion/ui/calendar/CalendarioScreenStateTest.kt` for every `CalendarioUiState`, today's highlight, selected-day tasks, empty/error/no-permission recovery, accessible completion action, and separate same-time events.
- [X] T007 [P] [US1] Add local-data eraser tests in `app/src/test/java/com/launcher/antiadiccion/data/settings/CalendarCompletionLocalDataEraserTest.kt` proving the calendar completion category is erased on confirmation, preserved on cancellation, and reports a storage failure rather than success.
- [X] T008 [P] [US1] Add the screen contract integration test in `app/src/androidTest/java/com/launcher/antiadiccion/ui/calendar/CalendarioIntegrationTest.kt` for Home-to-Calendar navigation, selecting a day and toggling completion with a fake, `SinPermiso` when read access is revoked, no `WRITE_CALENDAR` request, and verification that the real/fake provider event content is not modified.

### Implementation for User Story 1

- [X] T009 [P] [US1] Define `IdentidadTareaCalendario` and `TareaCalendario` in `app/src/main/java/com/launcher/antiadiccion/domain/calendar/TareaCalendario.kt`; include `calendarId`, `eventId`, title, start/end instants, all-day and completion fields. Preserve the data-model constraints verbatim: `eventId` “debe ser válido”; `endTime` “no anterior a startTime”; if `title` is empty, “usar el fallback localizado definido por UI”; and the displayed instant must use the local time zone.
- [X] T010 [P] [US1] Create the `CalendarTaskCompletion` Room entity, database, and DAO in `app/src/main/java/com/launcher/antiadiccion/data/calendar/CalendarCompletionDatabase.kt` with primary key `(calendarId, eventId)`, atomic completion toggle, status lookup, completed-series aggregate count for `005-amigos-ranking` (count only, no task details), and delete-all operation.
- [X] T011 [US1] Define the `CalendarioRepository` contract in `app/src/main/java/com/launcher/antiadiccion/data/calendar/CalendarioRepository.kt` and implement it in `app/src/main/java/com/launcher/antiadiccion/data/calendar/AndroidCalendarioRepository.kt`; query `CalendarContract.Instances` for the locale-local week, merge Room completion by composite identity, preserve all-day and duplicate-time events, sort deterministically, expose only the aggregate completion count externally, perform work off the UI thread, and never write to Calendar Provider.
- [X] T012 [US1] Implement immutable `CalendarioUiState` and `CalendarioViewModel` in `app/src/main/java/com/launcher/antiadiccion/presentation/calendar/CalendarioUiState.kt` and `app/src/main/java/com/launcher/antiadiccion/presentation/calendar/CalendarioViewModel.kt`; expose LiveData, implement `seleccionarDia`, `alternarHecha(IdentidadTareaCalendario)` and `refrescar`, reject selections outside the visible week, recheck `READ_CALENDAR` before queries and on refresh, and surface repository failures as `Error` without reporting an unpersisted completion as success.
- [X] T013 [US1] Implement `CalendarioScreen` and state previews in `app/src/main/java/com/launcher/antiadiccion/ui/calendar/CalendarioScreen.kt` and `app/src/main/java/com/launcher/antiadiccion/ui/calendar/CalendarioScreenPreviews.kt`, plus localized strings in `app/src/main/res/values/strings.xml`; render the seven-day week with today highlighted, selected-day task times and completion, empty/error/no-permission states, and accessible actions using existing theme tokens and no hardcoded visual values.
- [X] T014 [US1] Replace the calendar placeholder and wire the screen in `app/src/main/java/com/launcher/antiadiccion/ui/navigation/AppNavigation.kt` and `app/src/main/java/com/launcher/antiadiccion/MainActivity.kt`; provide the repository/ViewModel, preserve the existing Home entry point, and refresh calendar data when its destination is selected and when the app resumes.
- [X] T015 [US1] Add `CalendarCompletions` to `LocalDataCategory` in `app/src/main/java/com/launcher/antiadiccion/domain/settings/LocalDataEraser.kt`, implement `CalendarCompletionLocalDataEraser` in `app/src/main/java/com/launcher/antiadiccion/data/settings/CalendarCompletionLocalDataEraser.kt`, and register it in `app/src/main/java/com/launcher/antiadiccion/MainActivity.kt`; delete Room completion rows on confirmed local-data erasure and propagate storage failure through `ErasureResult.Failure`.

**Checkpoint**: User Story 1 is independently usable and all required states, local persistence, permission handling, deletion, and provider read-only behavior are verified.

## Phase 4: Polish & Cross-Cutting Concerns

**Purpose**: Run the automated suite and the end-to-end checks defined for this feature.

- [ ] T016 Run `.\gradlew.bat :app:testDebugUnitTest`, `.\gradlew.bat :app:assembleDebug`, and `.\gradlew.bat :app:connectedDebugAndroidTest`, then execute the device/emulator persistence, provider-unchanged, permission-revocation, sub-one-second UI update, recurring-series, and confirmed-deletion scenarios in `specs/004-calendario/quickstart.md`.

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: no dependencies; T001 enables Room code generation and test support.
- **Foundational (Phase 2)**: follows Setup; T002 enables only the calendar read permission needed by the story.
- **User Story 1 (Phase 3)**: begins after T001 and T002; tests T003–T008 are written and observed failing before implementation T009–T015.
- **Polish (Phase 4)**: T016 depends on all implementation and story tests being complete.

### User Story Dependencies

- **User Story 1 (P2)**: depends only on Setup and Foundational tasks. It has no dependency on `002-uso-y-limites`, `003-modo-focus`, or `005-amigos-ranking`; it exposes only the completed-series aggregate for the latter.

### Task Dependency Graph

```text
T001 → T002 → {T003, T004, T005, T006, T007, T008}
{T003, T004, T005, T006, T007, T008} → {T009, T010}
{T009, T010} → T011 → T012 → T013 → T014 → T015 → T016
```

T015 also requires T010 because the local-data eraser deletes rows through the Room DAO.

### Parallel Opportunities

- T003–T008 are separate test files and can be prepared in parallel after Setup and Foundational are complete.
- T009 (domain identity/model) and T010 (Room entity/database/DAO) touch separate files and can be implemented in parallel after the tests are in place.
- T014 and T015 both touch `MainActivity.kt`; keep them sequential to avoid a same-file conflict.

## Parallel Example: User Story 1

```text
# After T001–T002, prepare the independent story tests together:
T003 CalendarCompletionDaoTest.kt
T004 AndroidCalendarioRepositoryTest.kt
T005 CalendarioViewModelTest.kt
T006 CalendarioScreenStateTest.kt
T007 CalendarCompletionLocalDataEraserTest.kt
T008 CalendarioIntegrationTest.kt

# After the tests are in place, these model/storage tasks can run together:
T009 TareaCalendario.kt
T010 CalendarCompletionDatabase.kt
```

## Implementation Strategy

### MVP First

User Story 1 is the only story in this feature and is the MVP increment, despite its P2 priority relative to other product features:

1. Complete Setup and Foundational tasks.
2. Write the independent tests and confirm they fail for missing behavior.
3. Implement Room identity/storage and the read-only Calendar Provider repository.
4. Add the ViewModel/UI and wire the existing navigation and permission flow.
5. Integrate confirmed data erasure, then validate the whole user journey against [quickstart.md](./quickstart.md).

### Incremental Delivery

1. Deliver read-only week/day browsing with all screen states.
2. Add series-wide local completion and verify persistence without changing provider events.
3. Integrate permission revocation and local-data erasure.
4. Validate navigation, accessibility, performance threshold, and aggregate-count boundary.
