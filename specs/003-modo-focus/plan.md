# Implementation Plan: Modo Focus

**Branch**: `003-modo-focus` | **Date**: 2026-10-06 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/003-modo-focus/spec.md`

## Summary

Diseñar la integración frontend del Modo Focus: configurar apps elegibles, duración manual, horarios recurrentes y prioridad frente a límites; activar manualmente; y presentar el motivo/tiempo restante en la pantalla compartida de bloqueo. La UI Android Compose consumirá `ModoFocusConfigUiState` inmutable y callbacks de `ModoFocusViewModel`; configuración persistida, activación programada, evaluación de sesiones y enforcement permanecen detrás de contratos locales del backend. La resolución acordada aplica ambos bloqueos de forma independiente; cuando coinciden, la prioridad selecciona el motivo y tiempo restante que se muestran, sin borrar ni suspender el otro bloqueo.

La programación recurrente se define por días de semana, hora local de inicio y duración. La pantalla de bloqueo reutiliza `LimiteAlcanzadoScreen`, ampliando su contrato para representar bloqueos por Focus, por límite o por ambos.

## Technical Context

**Language/Version**: Kotlin 2.2.21 y Java 17; Android nativo.
**Primary Dependencies**: Android Gradle Plugin 8.13.2, Gradle Wrapper 8.13, Jetpack Compose/Material 3 con BOM 2025.10.00, AndroidX Lifecycle 2.9.4 y LiveData/ViewModel. No se requiere dependencia nueva.
**Storage**: N/A para UI. La configuración, horarios y sesiones se consultan/modifican mediante contratos locales; esta feature frontend no accede directamente a persistencia.
**Testing**: Pruebas unitarias de modelos/ViewModel con fakes; pruebas Compose o previews por estado; pruebas de integración de configuración, acciones y la pantalla de bloqueo compartida.
**Target Platform**: Android nativo, minSdk 29, módulo `app/`.
**Project Type**: Aplicación móvil Android, frontend Jetpack Compose.
**Performance Goals**: Presentar estado y tiempo restante sin trabajo costoso en composición ni bloqueos del hilo UI; entrega y evaluación temporal pertenecen al backend.
**Constraints**: Respetar la selección de apps y las exclusiones de emergencia/teléfono/ajustes; usar `AppInstalada`, `LimiteApp` y tokens existentes; textos localizados y UI accesible, neutral y privada. Focus no depende de `CalendarioScreen`. Sin red, analítica ni anuncios.
**Scale/Scope**: `ModoFocusConfigScreen`, sus estados/acciones y navegación; integración de `LimiteAlcanzadoScreen` con el motivo y tiempo restantes de Focus; contratos frontend-backend para configuración, sesiones, horarios y bloqueo combinado. No implementar motor de horarios, enforcement, APIs Android de bloqueo ni persistencia local en esta entrega frontend.

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Principio | Evaluación |
|---|---|
| I. La Especificación Manda | **PASS** — configuración, activación, horarios, prioridad y tiempo restante se trazan a FR-020–027 y FR-041c; calendario y límites existentes quedan fuera de su implementación. |
| II. Contrato Frontend-Backend Primero | **PASS, gate de integración** — [contracts/screen-contracts.md](./contracts/screen-contracts.md) formaliza estados, acciones, horarios y bloqueo combinado; ambos desarrolladores deben aprobarlo antes de implementar/integrar. |
| III. Nomenclatura Única | **PASS, gate de diseño** — se propone `ModoFocusConfigScreen` y el contrato `ModoFocusConfigUiState`; el frame de Figma pendiente debe usar el mismo nombre antes de implementar la pantalla. |
| IV. Separación de Responsabilidades | **PASS** — Compose presenta estado/callbacks; reglas, persistencia, catálogo del sistema y evaluación de tiempo quedan fuera de UI. |
| V. Desarrollo Paralelo con Fakes | **PASS** — los estados, acciones, horarios y bloqueos se validan con fakes antes de conectarlos a las implementaciones locales. |
| VI. Sistema de Diseño Único | **PASS** — controles y componentes usan tema/tokens existentes; no se agregan valores visuales locales. |
| VII. Dominio Orientado a Objetos | **PASS** — configuración, horarios, prioridad, causa de bloqueo y sesión usan tipos semánticos e invariantes explícitos. |
| VIII. Patrones con Propósito | **PASS** — se conserva Compose → ViewModel/UiState → contrato; no se agrega una capa sin necesidad. |
| IX. Permisos Sensibles como Especificación | **PASS** — la especificación indica que `SinPermiso` no aplica directamente a la configuración; no se supondrá concedido un permiso si el contrato de backend identifica una dependencia concreta. |
| X. Privacidad y Ética | **PASS** — datos de configuración y uso permanecen locales; mensajes neutrales, sin presión, red, analítica ni publicidad. |
| XI. Rendimiento del Launcher | **PASS** — activación y temporización no se ejecutan en composición ni en el hilo UI; la pantalla consume tiempos preparados. |
| XII. Testing Obligatorio | **PASS** — previews/pruebas cubren estados y pruebas de integración verifican acciones y pantalla compartida. |
| XIII. Usabilidad y Accesibilidad | **PASS** — strings en recursos, semántica y targets accesibles, controles compatibles con escalado y tokens. |
| XIV. Especificar Antes de Implementar | **PASS** — esta fase solo produce documentos; no modifica código funcional. |

**Gate pre-investigación**: PASS. El repositorio establece Kotlin/Compose, LiveData/ViewModel, estructura por capas y contratos descriptivos compatibles.

**Gate post-diseño**: PASS con gates previos a implementación: aprobación frontend/backend del contrato, frame de Figma con nomenclatura coincidente y alineación del contrato compartido de `LimiteAlcanzadoScreen` con `002-uso-y-limites`. La regla acordada mantiene ambos bloqueos y usa la prioridad solo para seleccionar el motivo/tiempo mostrado; al terminar uno, el otro continúa si sigue vigente.

## Project Structure

### Documentation (this feature)

```text
specs/003-modo-focus/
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
app/src/main/java/com/launcher/antiadiccion/
├── domain/focus/             # Configuración, horarios, sesiones y prioridad tipados
├── presentation/focus/       # ModoFocusConfigUiState y ModoFocusViewModel
├── ui/focus/                 # ModoFocusConfigScreen, estados y previews
├── ui/limit/                 # Presentación compartida de bloqueos por límite/Focus
└── ui/navigation/            # Destino y acciones de navegación Focus

app/src/main/res/values/
└── strings.xml               # Textos localizados de Focus y bloqueo

app/src/test/java/com/launcher/antiadiccion/
├── presentation/focus/       # Configuración/acciones del ViewModel con fakes
└── ui/focus/                 # Estados y acciones de ModoFocusConfigScreen

app/src/androidTest/java/com/launcher/antiadiccion/
├── ui/focus/                 # Integración de configuración/navegación con fake
└── ui/limit/                 # Contrato del bloqueo combinado
```

**Structure Decision**: ampliar el único módulo Android `app/` con los paquetes por capa ya establecidos. Se reutilizan `AppInstalada`, `LimiteApp`, el tema y la pantalla de bloqueo de `002`; no se crea un servicio de horarios ni acceso de UI a APIs del sistema.

## Complexity Tracking

No hay excepciones constitucionales que requieran justificación.
