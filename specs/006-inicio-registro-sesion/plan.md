# Implementation Plan: Inicio y Registro de Sesión

**Branch**: `006-inicio-registro-sesion` (identificador de feature; checkout actual: `main`) | **Date**: 2026-11-02 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/006-inicio-registro-sesion/spec.md`

## Summary

Agregar registro, inicio y cierre de sesión, recuperación y eliminación de cuenta en Android. La cuenta es opcional para todas las funciones locales. Firebase Authentication gestiona credenciales y sesión; Firestore contiene perfil privado, reserva única de username y ranking. La UI Compose consume ViewModels con LiveData y estados inmutables; dominio y puertos nuevos se definen en Java 17, interoperables con la presentación Kotlin existente.

Se acepta cualquier correo válido; fecha de nacimiento autodeclarada y edad de 13 a 17 años al registrarse; sin autorización adulta ni verificación de correo obligatorias. La eliminación es una operación recuperable por etapas, aprobada por el usuario el 2026-11-02; no se promete atomicidad entre Auth y Firestore.

El ranking existente usa identidad anónima y alias libre. Esta feature debe retirar esa autorización para usuarios sin sesión y pasar a la cuenta registrada y username, manteniendo sus métricas y grupos cuando sea posible. No basta con agregar las tres pantallas.

## Technical Context

**Language/Version**: Java 17 para dominio, contratos y nueva infraestructura; Kotlin 2.2.21 para Compose/ViewModels e integración existente. No migrar todo el código Kotlin anterior.

**Primary Dependencies**: versiones ya declaradas: Compose BOM 2025.10.00, Material 3, Lifecycle 2.9.4, Firebase BOM 34.0.0 (Auth/Firestore), coroutines 1.10.2, DataStore 1.1.7. No actualizar dependencias en esta fase.

**Storage**: Firebase Auth para credenciales y sesión; Firestore para perfil privado, usernames y ranking; DataStore solo para progreso operativo mínimo sin secretos. Los datos locales de uso, límites, Focus y calendario siguen en sus almacenes actuales. Perfil privado sin caché persistente nueva; Firestore existente ya deshabilita persistencia en FirebaseRankingServices.

**Testing**: JUnit 4.13.2, Robolectric 4.14.1, Compose UI, Android instrumentation y emuladores Auth/Firestore con Node test runner existentes. Pruebas de contrato y de reglas; pruebas de fallos por cada etapa de registro y borrado.

**Target Platform**: Android 10+ (minSdk 29); compileSdk/targetSdk 36 existentes.

**Project Type**: app móvil Android nativa, módulo `app/`.

**Performance Goals**: no esperar red al abrir HomeScreen; conservar presupuesto de apertura de 001 y medir con HomePerformanceTest. SC-001: registro <3 minutos; SC-002/008: 90% de éxito/comprensión. No ejecutar disponibilidad de username por cada tecla; debounce y resultado indicativo, confirmación transaccional definitiva.

**Constraints**: cero contraseñas en disco, SavedStateHandle, Bundle, logs o informes; confirmación nunca sale del dispositivo. Solo username visible entre usuarios. Sin servidor adicional, Cloud Functions, analítica ni publicidad. Borrado reanudado por la app al reconectar; no se garantiza progreso con la app cerrada.

**Scale/Scope**: tres pantallas nuevas y tres existentes modificadas. Reutilizar límites de grupos y métricas de 005; no existe estimación aprobada de usuarios concurrentes ni SLA remoto, no inventarlos.

## Constitution Check

*GATE antes de investigación y después del diseño; constitución v3.0.0.*

| Principios | Resultado y evidencia |
|---|---|
| I, XIV: trazabilidad y solo documentos | PASS: FR-001–021, NFR-001–008, US1–6; sin implementar código. |
| II, III: contratos y nombres únicos | PASS de diseño: contratos tipados en contracts; InicioSesionScreen, RegistroScreen y RecuperarContrasenaScreen conservan nombre. Frames Figma pendientes antes de implementar UI. |
| IV, VII, VIII: capas y dominio | PASS: reglas en value objects Java; repositorios separados de auth/perfil; coordinador para operaciones entre servicios. |
| V, XII: fakes y pruebas | PASS de planificación: matriz de estados, contratos e interrupciones en quickstart; implementación de pruebas en fase posterior. |
| VI, XIII: diseño y accesibilidad | PASS de diseño: LauncherTokens, strings, foco de errores, fuente grande y tacto accesible; verificar contra frames al diseñarlos. |
| IX, XI: permisos y rendimiento | PASS: no nuevos permisos sensibles; auth no bloquea Home. |
| X, XV: privacidad y cuenta | PASS de diseño: perfil privado, sin cuenta para uso local, sesión no anónima para Amigos; correo sin verificar permitido. |
| Governance | Enmienda solicitada aplicada; revisión de contratos entre roles antes de implementación. No se presume revisión legal realizada. |

Revisión posterior: sin excepción nueva a Firebase Auth/Firestore. La decisión sobre borrado por etapas está reflejada en FR-013 y casos borde. La revisión legal previa a publicación y los frames de las pantallas nuevas son dependencias de sus fases respectivas, no decisiones técnicas pendientes del plan.

## Project Structure

### Documentation (this feature)

```text
specs/006-inicio-registro-sesion/
├── spec.md
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── tasks.md
├── release-readiness.md      # lo crean T073/T074
├── checklists/requirements.md
└── contracts/
    ├── screen-contracts.md
    └── account-repositories-and-storage.md
```

`tasks.md` lo genera `/speckit-tasks`; `release-readiness.md` se crea durante el cierre (T073/T074).

### Source Code (repository root)

```text
app/src/main/java/com/launcher/antiadiccion/
├── domain/account/          # NUEVO: value objects, puertos Java y resultados
├── data/account/            # NUEVO: adaptadores Firebase y coordinador recuperable
├── presentation/account/   # NUEVO: ViewModels + UiState
├── ui/account/             # NUEVO: tres pantallas + previews
├── presentation/home/      # saludo derivado de sesión
├── presentation/settings/  # sección Cuenta, independiente del borrado local
├── presentation/ranking/   # estado SinSesion y username
├── data/ranking/            # retirar ensureAnonymousUser de rutas sin sesión
├── ui/navigation/          # destinos y navegación de cuenta
└── ui/theme/LauncherTokens.kt
app/src/main/res/values/strings.xml
app/src/test/                # validaciones, coordinadores, ViewModels y fakes
app/src/androidTest/         # contratos por pantalla y escenarios completos
firebase/
├── firestore.rules          # planificar autorización de cuenta + perfiles privados
└── tests/                   # nuevas pruebas y regresiones de ranking
```

**Structure Decision**: ampliar el único módulo Android. No usar `launcher_antidiccion_react/` como destino: el producto especificado es Android nativo. Mantener API Java sin Android en dominio; adaptar callbacks/observables al LiveData de presentación.

## Phase 0: Research

Decisiones, evidencias oficiales y alternativas en [research.md](./research.md). Límites importantes: no hay transacción compartida entre Auth/Firestore; protección de enumeración puede limitar el enlace de usuarios anónimos. No se exige elegir una base de producción para este plan: diseño sobre emuladores y configuración Firebase existente; identificar edición/proyecto antes de aprovisionar o desplegar.

## Phase 1: Design and Contracts

1. Dominio y validaciones del [modelo](./data-model.md); inyectar Clock para edad por fecha civil y pruebas de cumpleaños.
2. Fakes y contratos de las seis pantallas; aprobación frontend/backend antes de implementarlos.
3. Repositorios Auth/Perfil y coordinador de registro; recuperación de perfil incompleto sin publicar usuario en ranking.
4. Navegación y pantallas; conservar abrir apps y demás funciones locales cuando no hay sesión o red.
5. Migración de ranking: sustituir identidad anónima y alias por cuenta y username; reglas, caché y listeners aislados por UID.
6. Eliminación recuperable y pruebas de interrupción; reautenticación solo cuando necesaria, nunca persistir secreto.
7. Validación en emuladores y pruebas de UX/accesibilidad según [quickstart.md](./quickstart.md).

## Complexity Tracking

Sin violaciones constitucionales nuevas. El coordinador de operaciones se justifica por la falta de atomicidad entre dos servicios. No agregar ejecución remota confiable sin otra decisión de alcance; la reanudación de esta versión depende de abrir la app y disponer de conexión.
