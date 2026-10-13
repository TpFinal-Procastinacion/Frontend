# Implementation Plan: Calendario

**Branch**: `004-calendario` | **Date**: 2026-10-08 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/004-calendario/spec.md`

## Summary

Entregar `CalendarioScreen` para consultar eventos del calendario del dispositivo en una semana, seleccionar un día y marcar tareas como hechas. La presentación Compose consumirá un `CalendarioUiState` inmutable expuesto por `CalendarioViewModel`; un repositorio aislado leerá Calendar Provider y persistirá el completado en una tabla local de Room, sin escribir metadatos en los eventos. El estado se comparte entre ocurrencias de un mismo evento recurrente, de acuerdo con la aclaración del usuario.

El alcance incluye navegación desde Home, permiso de solo lectura del calendario, consulta del proveedor, persistencia local, integración con el borrado de datos locales y los estados de pantalla. No incluye crear/editar eventos, escribir en Calendar Provider, modificar datos del evento, ni enviar detalles de calendario fuera del dispositivo.

## Technical Context

**Language/Version**: Kotlin 2.2.21 y Java 17; Android nativo.
**Primary Dependencies**: Android Gradle Plugin 8.13.2, Gradle Wrapper 8.13, Jetpack Compose/Material 3 con BOM 2025.10.00, AndroidX Lifecycle 2.9.4 con LiveData/ViewModel y Room para la tabla local de completados. Calendar Provider se consulta mediante APIs del SDK Android.
**Storage**: Room local, con la identidad del evento/serie como clave; Calendar Provider es fuente de solo lectura de eventos. Registrar `CalendarCompletions` en `LocalDataCategory` y un eraser para que el borrado local confirmado también elimine completados.
**Testing**: pruebas unitarias de dominio/ViewModel mediante repositorios fake; pruebas Compose para todos los estados y acciones; pruebas del DAO Room y de integración con Calendar Provider. La persistencia se valida tras reiniciar la app y el evento se compara antes/después para confirmar que no fue modificado.
**Target Platform**: Android nativo, API 29+ (minSdk existente), en el módulo `app/`.
**Project Type**: Aplicación móvil Android, UI Compose.
**Performance Goals**: reflejar en UI un cambio de completado en menos de 1 segundo; consultas al proveedor y transacciones Room no deben bloquear el hilo de UI.
**Constraints**: solicitar y comprobar solo el permiso de lectura de calendario; volver a comprobarlo al reanudar y antes de consultar; no escribir en Calendar Provider; usar los tokens visuales y strings localizados existentes; mantener los datos en el dispositivo; eliminar los datos de completado en el borrado local confirmado; preservar el texto neutral y la accesibilidad. Los fallos de proveedor o almacenamiento deben exponerse como error recuperable, nunca como éxito silencioso.
**Scale/Scope**: una semana visible, día seleccionado, eventos que correspondan a ese día, una acción de alternar completado, integración en el destino `Calendario` ya existente y en la acción de navegación de Home.

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Principio | Evaluación |
|---|---|
| I. La Especificación Manda | **PASS** — pantalla, selección, lectura, completado y estados se trazan a historias y FR de `spec.md`; no se añaden operaciones de edición/creación. |
| II. Contrato Frontend-Backend Primero | **PASS, gate de integración** — [contracts/screen-contracts.md](./contracts/screen-contracts.md) define estado, acciones y ViewModel; debe acordarse antes de conectar la implementación real. |
| III. Nomenclatura Única | **PASS** — conservar `CalendarioScreen`, `CalendarioUiState` y `CalendarioViewModel`. |
| IV. Separación de Responsabilidades | **PASS** — Compose solo presenta el estado y emite acciones; ViewModel coordina el contrato y el repositorio encapsula Calendar Provider. |
| V. Desarrollo Paralelo con Fakes | **PASS** — los estados, selección de día y actualización se validan con fake antes de integrar el proveedor. |
| VI. Sistema de Diseño Único | **PASS** — la semana, filas, estados y controles usan tema/tokens y componentes comunes; ningún estilo visual se define localmente en la pantalla. |
| VII. Dominio Orientado a Objetos | **PASS** — representar tarea, identidad, rango temporal y completado con tipos explícitos; evitar estado de completado ambiguo. |
| VIII. Patrones con Propósito | **PASS** — un repositorio aísla Calendar Provider y Room; Room resuelve la relación estructurada evento/completado y permite pruebas aisladas. |
| IX. Permisos Sensibles como Especificación | **PASS** — solo se requiere lectura; `SinPermiso` y la navegación a `PermisosScreen` se activan cuando falta READ_CALENDAR. La pantalla no solicita WRITE_CALENDAR. |
| X. Privacidad y Ética | **PASS** — los completados quedan en almacenamiento local de la app, sin exponerlos mediante metadatos del calendario ni transmitir detalles fuera del dispositivo. |
| XI. Rendimiento del Launcher | **PASS** — consultas y operaciones Room fuera del hilo de UI; no consultar el proveedor desde composición ni en cada redibujado. |
| XII. Testing Obligatorio | **PASS** — previews o pruebas de UI para cada estado, pruebas de acciones con fake, persistencia local y evento intacto en integración. |
| XIII. Usabilidad y Accesibilidad | **PASS** — strings en recursos, días y horarios localizados, controles con semántica/targets adecuados y soporte de tipografía del sistema. |
| XIV. Especificar Antes de Implementar | **PASS** — esta fase produce documentos de diseño; no modifica código funcional. |

**Gate pre-investigación**: PASS. El proyecto cuenta con módulo Android, Compose, ViewModel/LiveData, navegación a Calendario y catálogo de capacidades de permisos.
**Gate post-diseño**: PASS sujeto a aprobación conjunta del contrato de pantalla y a la integración del borrado de completados con el borrado local de `001-base-launcher`. No se solicita permiso de escritura ni se depende de propiedades extendidas: AOSP las documenta para sync adapters, carecen de aislamiento por app y una escritura puede marcar eventos como modificados para sincronización.

## Project Structure

### Documentation (this feature)

```text
specs/004-calendario/
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── contracts/
│   └── screen-contracts.md
└── tasks.md                 # Fase posterior (/speckit-tasks)
```

### Source Code (repository root)

```text
app/src/main/
├── AndroidManifest.xml                  # permiso de lectura de calendario
├── java/com/launcher/antiadiccion/
│   ├── data/
│   │   ├── calendar/                    # AndroidCalendarRepository, Room database/DAO/entities
│   │   └── settings/                    # nueva categoría y CalendarCompletionLocalDataEraser
│   ├── domain/calendar/                 # TareaCalendario e identidad de evento
│   ├── presentation/calendar/           # CalendarioUiState y CalendarioViewModel
│   └── ui/
│       ├── calendar/                    # CalendarioScreen y previews
│       ├── navigation/                  # conectar el destino existente
│       └── permissions/                 # habilitar READ_CALENDAR ya catalogado
└── res/values/strings.xml               # textos localizados
app/src/test/java/com/launcher/antiadiccion/
├── data/calendar/                       # fake del proveedor/repositorio
├── presentation/calendar/                # estados y acciones
└── ui/calendar/                          # estados Compose
app/src/androidTest/java/com/launcher/antiadiccion/
└── ui/calendar/                          # integración de navegación y contrato
```

**Structure Decision**: extender el único módulo Android `app/` siguiendo sus capas y paquetes existentes. La ruta `Calendario` y el punto de entrada Home ya existen; se conectan a la nueva pantalla sin crear otro módulo ni cambiar la navegación común.

## Complexity Tracking

No hay excepciones constitucionales que requieran justificación.
