# Implementation Plan: Uso y Límites por App

**Branch**: `002-uso-y-limites` | **Date**: 2026-10-05 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/002-uso-y-limites/spec.md`

## Summary

Entregar la interfaz Android para consultar el uso, presentar avisos amables y configurar límites por app. Se añadirán `UsoScreen` y `LimiteAlcanzadoScreen`, y se extenderán `AjustesScreen` y las tarjetas de avisos de `HomeScreen`. La UI Kotlin/Compose consumirá `UiState` inmutables y callbacks de ViewModels, y se desarrollará/validará con fakes.

El alcance de este plan es **frontend**: no implementa medición de uso, persistencia de límites, notificaciones del sistema, cálculo de umbrales, reinicio diario ni enforcement/bloqueo de otras apps. El backend ejecuta el motor/overlay y envía a la UI el paquete/estado bloqueado; `LimiteAlcanzadoScreen` se presenta como pantalla normal de la app, no dentro de la ventana overlay. El frontend presenta el estado y emite acciones según el contrato acordado.

## Technical Context

**Language/Version**: Kotlin 2.2.21 y Java 17; Android nativo.
**Primary Dependencies**: Android Gradle Plugin 8.13.2, Gradle Wrapper 8.13, Jetpack Compose/Material 3 con BOM 2025.10.00, AndroidX Lifecycle 2.9.4 y LiveData/ViewModel. No se requiere una dependencia nueva para gráficas: representar la serie provista por el estado usando Compose.
**Storage**: N/A para la UI. Datos y límites llegan por el contrato local del backend; esta feature no añade acceso UI a almacenes ni APIs Android.
**Testing**: pruebas unitarias de ViewModel/contratos con fakes; pruebas Compose por estado, previews y flujos de interacción. Validación de compilación Android.
**Target Platform**: Android nativo, minSdk 29, en el módulo `app/`.
**Project Type**: Aplicación móvil Android, frontend Compose.
**Performance Goals**: representar el UiState sin cálculos costosos en composición ni bloquear el hilo UI; series y porcentajes llegan listos para presentar.
**Constraints**: respetar los nombres de pantalla y contratos acordados; usar tokens del tema y strings localizados; UI accesible y no culpabilizante; ningún dato personal sale del dispositivo. Medición, persistencia, alertas del sistema, permisos efectivos y bloqueo pertenecen al backend/feature base según corresponda.
**Scale/Scope**: pantallas `UsoScreen` y `LimiteAlcanzadoScreen`; extensión de límites/“Ver más apps” en `AjustesScreen`; presentación de avisos de uso en `HomeScreen`; integración con navegación inferior y `PermisosScreen` existente.

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Principio | Evaluación |
|---|---|
| I. La Especificación Manda | **PASS** — cada superficie corresponde a historias, FR y contratos de `spec.md`; no se añade lógica de producto al alcance UI. |
| II. Contrato Frontend-Backend Primero | **PASS, gate de integración** — se formalizan UiState, acciones y ViewModels en [contracts/screen-contracts.md](./contracts/screen-contracts.md); ambas partes deben aprobar el tipo de límite de app antes de integrar. |
| III. Nomenclatura Única | **PASS** — conservar `UsoScreen`, `LimiteAlcanzadoScreen`, `AjustesScreen` y sus nombres de contrato; no introducir sinónimos de pantalla. |
| IV. Separación de Responsabilidades | **PASS** — Compose presenta estado y emite eventos; no consulta repositorios, sistema operativo ni reglas de negocio. |
| V. Desarrollo Paralelo con Fakes | **PASS** — cada estado y acción de UI se valida con datos fake; la integración sustituye el origen sin cambiar las pantallas. |
| VI. Sistema de Diseño Único | **PASS** — consumir tema y `LauncherTokens`; no agregar valores visuales locales. La propuesta visual de `LimiteAlcanzadoScreen` con esos tokens fue aprobada el 2026-10-05. |
| VII. Dominio Orientado a Objetos | **PASS** — la UI distingue los modos del límite sin valores centinela; no define ni duplica sus reglas de dominio. |
| VIII. Patrones con Propósito | **PASS** — mantener Compose → UiState/ViewModel → contrato; no agregar capas de dominio o servicios para este alcance frontend. |
| IX. Permisos Sensibles como Especificación | **PASS** — `UsoScreen` representa `SinPermiso` y ofrece navegación a `PermisosScreen`; no simula concesión ni estado del permiso. |
| X. Privacidad y Ética | **PASS** — sin red, analítica, anuncios, reproches ni patrones de presión; avisos y pantalla de límite mantienen tono neutral. |
| XI. Rendimiento del Launcher | **PASS** — composición solo presenta valores ya preparados; la lectura/cálculo de datos queda fuera de UI. |
| XII. Testing Obligatorio | **PASS** — cada estado tendrá preview o prueba de UI y los contratos tendrán pruebas con fakes. |
| XIII. Usabilidad y Accesibilidad | **PASS** — strings en recursos, semántica descriptiva, targets adecuados y contenido que respeta tipografía escalable/contraste del tema. |
| XIV. Especificar Antes de Implementar | **PASS** — esta fase crea documentos; no modifica código funcional. |

**Gate pre-investigación**: PASS. El repositorio ya contiene el módulo Android y los patrones de Compose/UiState.
**Gate post-diseño**: PASS, sujeto a aprobación conjunta del contrato de límite y de las acciones compartidas de `AjustesScreen`. SC-002, SC-007 y SC-008b miden comportamiento backend/plataforma y no se declaran verificados por las pantallas.

## Project Structure

### Documentation (this feature)

```text
specs/002-uso-y-limites/
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── contracts/
│   └── screen-contracts.md
└── tasks.md
```

### Source Code (repository root)

```text
app/src/main/
├── java/com/launcher/antiadiccion/
│   ├── domain/usage/                 # Tipos de presentación de uso/límite acordados
│   ├── presentation/usage/           # UsoUiState y UsoViewModel
│   ├── presentation/limit/           # LimiteAlcanzadoUiState y ViewModel
│   ├── ui/usage/                     # UsoScreen y gráfica/filas
│   ├── ui/limit/                     # LimiteAlcanzadoScreen y confirmación
│   ├── ui/settings/                  # Extensión de AjustesScreen existente
│   ├── ui/home/                      # Presentación de avisos existente
│   └── ui/navigation/                # Destino Uso y apertura de pantalla de límite
└── res/values/strings.xml            # Textos localizados
app/src/test/java/com/launcher/antiadiccion/
├── presentation/                     # ViewModels con fakes
└── ui/                               # Pruebas Compose por estado/acción
```

**Structure Decision**: extender el módulo único Android `app/` y sus paquetes existentes por capas. La separación propuesta refleja solo contratos/presentación; no crea repositorios de medición ni lógica de backend.

## Complexity Tracking

No hay excepciones constitucionales que requieran justificación.
