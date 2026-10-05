# Implementation Plan: Launcher Base y Permisos

**Branch**: `001-base-launcher` | **Date**: 2026-10-02 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/001-base-launcher/spec.md`

## Summary

Construir la base Android nativa del launcher: HomeScreen como destino HOME, catálogo actualizado de aplicaciones iniciables, navegación inferior con destinos seguros para pantallas aún no implementadas, gestión explicada de permisos/capacidades, preferencias locales y borrado local confirmado. La presentación usará Kotlin y Jetpack Compose; las pantallas dependerán exclusivamente de contratos inmutables de UiState/ViewModel y de componentes/tokens compartidos. Los datos de uso y preferencias permanecerán en el dispositivo; no se añade backend remoto ni analítica.

## Technical Context

**Language/Version**: Kotlin 2.2.21 y Java 17 para compilar la aplicación Android.  
**Primary Dependencies**: Android Gradle Plugin 8.13.2 con Gradle Wrapper 8.13; Android SDK compile/target 36 y minSdk 29; Jetpack Compose con BOM 2025.10.00 y Material 3, AndroidX Lifecycle 2.9.4 con LiveData/ViewModel, DataStore Preferences 1.1.7, `LauncherApps`/`RoleManager` y APIs de Settings para capacidades del sistema.  
**Storage**: Persistencia local exclusivamente. DataStore para preferencias generales; el borrado se implementará detrás de una interfaz local que abarque también los almacenes de historial, límites y horarios cuando se integren las subdivisiones correspondientes. Sin Firebase en el alcance local de esta feature.  
**Testing**: Pruebas unitarias de dominio/ViewModels; pruebas de UI o previews para cada UiState; pruebas de integración de contratos y flujos Android en emulador/dispositivo. Validación instrumental en API 29+ y versiones actuales (permisos de notificaciones verificados desde API 33).  
**Target Platform**: Android nativo, mínimo Android 10 (API 29).  
**Project Type**: Aplicación móvil Android en módulo `app/`, scaffold Gradle creado en la raíz del repositorio.  
**Performance Goals**: HomeScreen visible en menos de 1 segundo tras Home (SC-001); obtener/actualizar aplicaciones fuera del hilo principal, sin bloqueos perceptibles de UI (SC-008a).  
**Constraints**: No datos personales enviados fuera del dispositivo; no SDKs de analítica ni publicidad. La UI usa exclusivamente tokens del tema y strings de recursos en español. La lista de apps y el lanzamiento no dependen de permisos de uso, calendario o notificaciones. Ninguna pantalla accede directamente a persistencia o APIs del sistema. Apps de teléfono, emergencias y ajustes del sistema nunca se bloquean.  
**Scale/Scope**: Un usuario y un dispositivo; HomeScreen, PermisosScreen, AjustesScreen (preferencias y borrado local), tema/tokens, componentes comunes y destinos de navegación con estados informativos mínimos para las pestañas fuera de alcance.

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Principio | Evaluación del plan |
|---|---|
| I. La Especificación Manda | **PASS** — cada superficie se traza a FR e historias de usuario de `spec.md`; no se incorpora funcionalidad remota ni contenido de otras subdivisiones. |
| II. Contrato Frontend-Backend Primero | **PASS, con gate de integración** — los contratos descriptivos existentes se formalizan en `contracts/screen-contracts.md`; deben acordarse por ambos desarrolladores antes de implementar. El UiState combinado de Ajustes se acuerda con `002` antes de la UI final compartida. |
| III. Nomenclatura Única | **PASS** — mantener exactamente `HomeScreen`, `PermisosScreen`, `AjustesScreen` y sus contratos/nombres de estado conforme a la especificación. |
| IV. Separación de Responsabilidades | **PASS** — UI Compose → ViewModels/UiState → dominio/repositorios → adaptadores Android y almacenamiento local. |
| V. Desarrollo Paralelo con Fakes | **PASS** — contratos consumibles con fakes para cada estado; integración sustituye fakes sin cambiar la UI. |
| VI. Sistema de Diseño Único | **PASS** — centralizar los colores muestreados del export `Figma.png` y los tokens Compose compartidos; las métricas que el raster no especifica se documentan como aproximaciones centralizadas, nunca como estilos locales de pantalla. |
| VII. Dominio Orientado a Objetos | **PASS** — modelar estados y capacidades como tipos explícitos, evitando entidades anémicas cuando contienen reglas. |
| VIII. Patrones con Propósito | **PASS** — usar únicamente abstracciones requeridas para aislar UI, almacenamiento y servicios del sistema. |
| IX. Permisos Sensibles como Especificación | **PASS** — cada capacidad incluye finalidad, estado, función afectada, flujo del sistema y alternativa ante denegación/revocación. |
| X. Privacidad y Ética | **PASS** — procesamiento y persistencia locales, sin llamadas remotas/analítica/publicidad; lenguaje neutral y acción de borrado explícita. |
| XI. Rendimiento del Launcher | **PASS** — mantener carga de paquetes y persistencia fuera del hilo principal; evitar recargar en recomposiciones. |
| XII. Testing Obligatorio | **PASS** — pruebas de reglas, estados de UI y al menos una integración por pantalla/contrato. |
| XIII. Usabilidad y Accesibilidad | **PASS** — strings en recursos, tamaños táctiles y contraste/tipografía escalable con tokens; explicación y alternativa a permisos. |
| XIV. Especificar Antes de Implementar | **PASS** — esta fase solo genera documentos; no se modifica código de aplicación. |

**Gate pre-investigación**: sin violaciones constitucionales identificadas. El export `Figma.png` proporciona la fuente visual; los valores que no se pueden recuperar de una imagen raster se declaran aproximaciones en `research.md`.  
**Gate post-diseño**: **PASS** — los modelos y contratos mantienen límites locales, responsabilidades separadas y estados/acciones tipados; el tema único se implementa en `LauncherTokens.kt`. Se conserva como gate de implementación la aprobación conjunta de contratos compartidos que siguen pendientes.

## Project Structure

### Documentation (this feature)

```text
specs/001-base-launcher/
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
app/
├── src/main/
│   ├── AndroidManifest.xml
│   ├── java/<paquete>/
│   │   ├── domain/          # Entidades y reglas sin dependencias Android
│   │   ├── data/            # Repositorios, DataStore y adaptadores Android
│   │   ├── presentation/    # ViewModels y UiState
│   │   └── ui/
│   │       ├── home/
│   │       ├── permissions/
│   │       ├── settings/
│   │       ├── navigation/
│   │       ├── components/
│   │       └── theme/       # Tokens únicos y tema Compose
│   └── res/values/          # Strings en español y recursos compartidos
└── src/
    ├── test/                # Dominio, ViewModels, fakes y contratos
    └── androidTest/         # Flujos HOME, permisos y navegación del sistema
```

**Structure Decision**: Aplicación Android en un módulo `app/`, separada por capas de dominio, datos, presentación y UI, consistente con la constitución. El namespace/applicationId inicial es `com.launcher.antiadiccion`; cualquier cambio de identidad se acordará antes de publicar la app y no altera contratos funcionales.

## Complexity Tracking

No hay violaciones constitucionales que requieran excepciones o justificación de complejidad.
