# Implementation Plan: Amigos y Ranking

**Branch**: `005-amigos-ranking` | **Date**: 2026-10-14 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/005-amigos-ranking/spec.md`

> Nota: el repositorio está en `main`; el feature se resolvió por el directorio `specs/005-amigos-ranking` indicado por el usuario (el script `setup-plan.sh` no puede inferirlo desde la rama).

## Summary

Entregar `AmigosScreen` (podio, recompensa del día, filtro de 3 métricas, clasificación) respaldada por Cloud Firestore con Firebase Authentication anónima. Los amigos se agregan mediante código/link de grupo, sin cuentas ni directorio público. Solo se sincronizan 3 agregados por usuario (tiempo total del día, tareas completadas, racha) más un alias. La pantalla consume un `AmigosUiState` inmutable expuesto por `AmigosViewModel`; un `RankingRepository` aísla Firebase, y dos puertos de solo lectura (`AgregadosRankingSource`) obtienen los agregados de `002`/`004`. "Borrar mis datos" se extiende con un eraser que elimina los documentos de miembro del usuario en la nube.

No incluye: cálculo de las métricas, detalle de uso por app en la nube, chat, perfiles públicos ni búsqueda de usuarios.

## Technical Context

**Language/Version**: Kotlin 2.2.21 y Java 17; Android nativo (módulo `app/`, ya existente).
**Primary Dependencies**: Compose/Material 3 (BOM 2025.10.00), Lifecycle 2.9.4 (LiveData/ViewModel), DataStore Preferences 1.1.7, coroutines 1.10.2. **Nuevas**: Firebase BOM 34.0.0 con `firebase-auth` y `firebase-firestore`, plugin `com.google.gms.google-services` aplicado solo cuando existe `app/google-services.json`. Sin Analytics, Crashlytics, Ads ni otros SDKs.
**Storage**: Firestore (nube, solo agregados) + DataStore local (alias, ids de grupos unidos, bandera de borrado remoto pendiente). Detalle por app permanece solo en el dispositivo.
**Testing**: unitarias de dominio (orden/empates/podio por métrica, validación de código) y ViewModel con `RankingRepository` fake; pruebas Compose por cada variante de `AmigosUiState`; reglas de seguridad con Firebase Emulator Suite (Firestore + Auth); prueba de integración de contrato de pantalla y del borrado en nube contra el emulador.
**Target Platform**: Android API 29+.
**Project Type**: App móvil Android, UI Compose.
**Performance Goals**: abrir AmigosScreen sin bloquear el hilo principal; ranking visible desde el último snapshot en <1 s y refresco en <3 s con red normal; usuario ausente del ranking de amigos <1 min tras el borrado (SC-AMI-02).
**Constraints**: solo 3 agregados + alias en la nube (SC-AMI-01); sin servicio en segundo plano ni WorkManager periódico: los agregados se publican al abrir/refrescar AmigosScreen y al volver la app a primer plano; strings y tokens de tema existentes; tono neutral, sin mecánicas compulsivas.
**Scale/Scope**: grupos pequeños (tope cliente y reglas: 20 miembros), un usuario puede pertenecer a varios grupos (tope 5), una pantalla, una pestaña ya existente.

## Constitution Check

| Principio | Evaluación |
|---|---|
| I. La Especificación Manda | **PASS** — FR-033/033a/034/035/036/038b/042 y SC-AMI-01/02 mapean a los componentes del plan. |
| II. Contrato Primero | **PASS** — los contratos de pantalla y Firestore fueron aprobados conjuntamente por frontend y backend el 2026-10-14; constancia en [contracts/screen-contracts.md](./contracts/screen-contracts.md) y [contracts/firestore-schema-and-rules.md](./contracts/firestore-schema-and-rules.md). |
| III. Nomenclatura Única | **PASS** — `AmigosScreen` → `AmigosViewModel` → `AmigosUiState`. |
| IV. Separación de Responsabilidades | **PASS** — UI solo ve ViewModel/UiState; Firebase queda detrás de `RankingRepository`; las reglas de orden/podio viven en dominio sin dependencias Android ni Firebase. |
| V. Desarrollo Paralelo con Fakes | **PASS** — `FakeRankingRepository` cubre los 5 estados; fuentes de agregados fake devuelven "no disponible". |
| VI. Sistema de Diseño Único | **PASS** — podio, filas y filtro con tokens/componentes comunes. |
| VII. Dominio OO | **PASS** — `MetricaRanking` (enum), `CodigoGrupo`, `Alias` (value objects), `Clasificacion` con comportamiento de ordenar/posicionar. |
| VIII. Patrones con Propósito | **PASS** — repositorio (aísla Firebase) y puertos de fuentes (desacoplan `002`/`004`); nada más. |
| IX. Permisos Sensibles | **PASS** — INTERNET es permiso normal de instalación sin flujo de concesión; `SinConexion` cubre su ausencia funcional (spec FR-042). Ver nota de revisión en Complexity Tracking. |
| X. Privacidad y Ética (NON-NEGOTIABLE) | **PASS CONDICIONAL — excepción documentada** (ver Complexity Tracking). |
| XI. Rendimiento | **PASS** — Firestore/Auth fuera del hilo principal; sin servicios en segundo plano; sin recomputar en recomposición (clasificación derivada en ViewModel). |
| XII. Testing | **PASS** — ver Testing; previews por variante. |
| XIII. Accesibilidad | **PASS** — strings en recursos, podio con descripciones semánticas (posición + alias + valor), targets táctiles adecuados. |
| XIV. Especificar Antes de Implementar | **PASS** — esta fase solo produce documentos. |

**Gate pre-investigación**: PASS. La aprobación conjunta de la excepción al Principio X y de los contratos de pantalla/Firestore fue confirmada por el usuario el 2026-10-14. **Gate post-diseño**: PASS.

## Project Structure

### Documentation (this feature)

```text
specs/005-amigos-ranking/
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── contracts/
│   ├── screen-contracts.md
│   └── firestore-schema-and-rules.md
└── tasks.md                 # Fase posterior (/speckit-tasks)
```

### Source Code (repository root)

```text
app/
├── build.gradle.kts / google-services.json   # plugin y SDKs Firebase (json fuera de VCS si aplica)
└── src/main/
    ├── AndroidManifest.xml                   # INTERNET, ACCESS_NETWORK_STATE
    ├── java/com/launcher/antiadiccion/
    │   ├── domain/ranking/                   # MetricaRanking, CodigoGrupo, Alias, EntradaRanking, Clasificacion, GrupoAmigos, PerfilAmigo
    │   ├── data/ranking/                     # FirebaseRankingRepository, adaptadores de agregados, ConnectivityMonitor, RankingLocalStore
    │   ├── domain/ranking/                   # RankingRepository, tipos de dominio y Clasificacion
    │   ├── data/settings/                    # RankingCloudLocalDataEraser (se registra en LocalDataDeletionCoordinator)
    │   ├── presentation/ranking/             # AmigosUiState, AmigosViewModel
    │   └── ui/ranking/                       # AmigosScreen, previews, podio/fila/filtro
    └── res/values/strings.xml
firebase/                                      # firestore.rules, firestore.indexes.json (TTL), firebase.json (emulador)
app/src/test | androidTest                     # dominio, ViewModel, Compose, reglas con emulador
```

**Structure Decision**: extender el módulo único `app/` bajo el paquete `ranking` (alineado a `calendar`, `usage`, `focus`). La pestaña "Amigos" ya existe en la navegación de `001`; solo se conecta el destino. Las reglas de Firebase se versionan en `firebase/` para probarlas con el emulador.

## Complexity Tracking

| Desviación | Por qué es necesaria | Alternativa más simple rechazada |
|---|---|---|
| **Principio X y Restricciones Técnicas**: datos enviados a un servidor externo (Firebase) en una app de menores | El ranking entre amigos exige un almacén compartido; la spec `005` lo especifica explícitamente (FR-034/035/036). Mitigaciones: auth anónima sin PII, solo 3 agregados + alias libre sin datos reales, ningún detalle por app, ids de grupo no adivinables, reglas de lectura solo para miembros, borrado en nube integrado (FR-038b), sin SDKs de analítica/ads. | Ranking solo local: no cumple la historia de usuario. |
| Excepción a "Persistencia local únicamente" | Idem. El usuario confirmó el 2026-10-14 que ambos desarrolladores aprobaron la excepción. La conformidad de los contratos de pantalla y Firestore también quedó registrada el 2026-10-14. | Ranking solo local no cumple la historia de usuario. |
| Nota IX: el manifest declara INTERNET/ACCESS_NETWORK_STATE | Son permisos normales (sin diálogo). `PermisosScreen` (001) debería mostrarlos solo informativamente; no se agrega flujo nuevo. | Flujo de concesión: no existe para permisos normales. |
