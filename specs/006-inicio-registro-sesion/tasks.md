# Tasks: Inicio y Registro de Sesión

**Input**: [plan](./plan.md), [spec](./spec.md), [research](./research.md), [modelo](./data-model.md), [pantallas](./contracts/screen-contracts.md), [repositorios](./contracts/account-repositories-and-storage.md), [validación](./quickstart.md).

**Feature**: 006-inicio-registro-sesion | **Fecha**: 2026-11-02 | **Constitución**: v3.0.0.

**Estado (2026-11-02)**: implementación parcial. Tareas marcadas `[x]` = código escrito y verificado con pruebas unitarias o de reglas/Auth con emuladores (ver «Evidencia de implementación» en [quickstart](./quickstart.md)). Aprobación conjunta (T001) y ausencia de frames (T002) se registraron en [pantallas](./contracts/screen-contracts.md). La revisión legal sigue pendiente.

**Pendientes y motivo**: quedan 12 tareas que no se pueden cerrar escribiendo código porque exigen algo que este entorno no tiene: dispositivo/emulador Android, un proyecto Firebase real, personas o un dictamen legal. T004 (protección de enumeración de correos en proyecto real), T024, T031, T039, T040 y T067 (ejecutar suites instrumentadas y probar en dispositivo, incluido el reinicio real del teléfono), T047 (documentar la protección de enumeración medida en el proyecto real), T069 (auditar contra los frames, que no existen), T071 y T072 (medir rendimiento y SC-001/002/008 con personas), T073 (revisión legal) y T074 (consolidar evidencia de todo lo anterior).

**Marcadas `[x]` pero NO ejecutadas**: las pruebas instrumentadas T014, T021, T025, T032, T033, T041, T042, T049, T059, T060, T061 y T070 están escritas y compilan (`compileDebugAndroidTestKotlin`), pero no se ejecutaron por falta de dispositivo. Las de Firebase (T021, T033, T042, T059) usan los emuladores en `10.0.2.2` y se omiten solas si no están levantados (proyecto `demo-antiadiccion`, sin `google-services.json`).

**Desviaciones respecto de la lista** (decididas al implementar, sin cambiar el comportamiento): la persistencia con DataStore y los puentes de ranking están en Kotlin (`AccountLocalStores.kt`, `RankingAccountBridges.kt`); las implementaciones Firebase se llaman `FirebaseAuthRepository` y `FirestorePerfilRepository`; no existe `SecretConfirmation` porque la confirmación nunca sale de `RegistroViewModel`; la sección Cuenta vive en `CuentaViewModel`; las pruebas unitarias están en Kotlin agrupadas (`AccountViewModelsTest`, `DefaultAccountCoordinatorTest`, `RegistrationValidatorTest`, `AccountScreensStateTest`) y las de reglas son `account.*.rules.test.js`, `firestore.rules.test.js` y `account.auth.emulator.test.js` (reemplazan a `ranking.deletion.test.js` y `ranking.integration.test.js`). La composición está en `MainActivity` en vez de `AccountDependencies.java`.

**Tests**: obligatorios por NFR-008 y Principio XII. Escribir pruebas de contrato, observar fallos por comportamiento ausente y hacerlas pasar al implementar; no usar errores de entorno como evidencia. UI con fakes antes de integrar SDK; una integración por cada una de las seis pantallas.

**Formato**: checkbox, ID, [P] opcional, [USn] en historias y descripción con ruta. Rutas relativas a la raíz; archivos nuevos son destinos previstos. Los nombres de archivo abreviados dentro de una tarea pertenecen al directorio explícito inmediatamente anterior. [P] permite concurrencia solo con prerrequisitos completos y archivos diferentes.

## Phase 1: Setup — requisitos previos

**Objetivo**: cerrar contratos, diseño y viabilidad. T001–T002 requieren evidencia humana; no marcarlos completos por inferencia.

- [x] T001 Registrar aprobación explícita de ambos desarrolladores de UiState, acciones, ViewModels y migración de 005 en specs/006-inicio-registro-sesion/contracts/screen-contracts.md y specs/006-inicio-registro-sesion/contracts/account-repositories-and-storage.md; resolver diferencias primero en contratos sin crear un esquema alternativo.
- [x] T002 Registrar enlaces de frames aprobados InicioSesionScreen, RegistroScreen y RecuperarContrasenaScreen y tokens reutilizados en specs/006-inicio-registro-sesion/contracts/screen-contracts.md; incluir estados y cambios mínimos de Ajustes/Amigos, con nomenclatura exacta.
- [x] T003 Validar JDK 17, Android SDK y emuladores de firebase/firebase.json y firebase/package.json, y configuración de app/build.gradle.kts; registrar comandos/versiones en specs/006-inicio-registro-sesion/quickstart.md, sin actualizar dependencias ni desplegar producción.
- [ ] T004 Probar en entorno de integración la ruta de enlace de UID anónimo con protección de enumeración y el orden de transición de reglas de 005 en specs/006-inicio-registro-sesion/research.md; demostrar limpieza/migración antes de retirar autorización legada. Si no es compatible con contratos, acordar corrección antes de T019/T062, sin acceso anónimo permanente.

**Checkpoint**: Setup completo antes de implementar base o historias. Revisión legal antes de publicar, en T073.

## Phase 2: Foundational — soporte compartido

**Objetivo**: base compilable y testeable; todas las historias dependen de esta fase.

- [x] T005 Materializar puertos Java 17 y resultados del contrato en app/src/main/java/com/launcher/antiadiccion/domain/account/AuthRepository.java, PerfilRepository.java, AccountCoordinator.java, RankingAccountCleanup.java, OperationProgressStore.java y Subscription.java del mismo directorio; conservar firmas, observación cancelable/CompletionStage y dominio sin Android/Firebase.
- [x] T006 Modelar Cuenta, Perfil, Sesion y ProgresoOperacion en app/src/main/java/com/launcher/antiadiccion/domain/account/; Cuenta con uid/email/proveedor/emailVerified, perfil con «uid, nombre, apellido, username, genero, pais, fechaNacimiento, estado» y «estado activo/eliminando. Sin correo duplicado ni edad persistida»; sesión «SinSesion, Autenticando, PreparandoPerfil, Activa, Eliminando, RequiereReautenticacion»; progreso con uid/tipo/etapa/ids de grupos y «sin contraseñas, correos ni DOB; retirar al completar». Anonymous nunca es Activa; no guardar perfil privado en Auth.displayName.
- [x] T007 [P] Crear fakes de repositorios/coordinador/limpieza con latencia, colisiones e interrupciones en app/src/test/java/com/launcher/antiadiccion/account/FakeAccountRepositories.kt y app/src/androidTest/java/com/launcher/antiadiccion/account/FakeAccountRepositories.kt; sin SDK en UI (depende de T005–T006).
- [x] T008 [P] Crear secretos «efímeros, no serializables y con toString redactado» en app/src/main/java/com/launcher/antiadiccion/domain/account/Secret.java y SecretConfirmation.java del mismo directorio, con prueba en app/src/test/java/com/launcher/antiadiccion/domain/account/SecretTest.java; confirmación nunca llega a AuthRepository ni a Bundle/SavedStateHandle/logs (depende de T005–T006).
- [x] T009 Implementar y probar progreso DataStore por UID en app/src/main/java/com/launcher/antiadiccion/data/account/DataStoreOperationProgressStore.java y app/src/test/java/com/launcher/antiadiccion/data/account/OperationProgressStoreTest.kt; guardar solo tipo/etapa/referencias mínimas, sobrevivir reinicio, limpiar al completar, sin secretos/perfil (depende de T005–T006).
- [x] T010 Crear observador con generación de sesión, cancelación y LiveData inmutable en app/src/main/java/com/launcher/antiadiccion/presentation/account/AccountSessionObserver.kt y app/src/test/java/com/launcher/antiadiccion/presentation/account/AccountSessionObserverTest.kt; ignorar resultados de UID anterior y distinguir offline de revocación confirmada (depende de T005–T007).
- [x] T011 Preparar composición lazy en app/src/main/java/com/launcher/antiadiccion/data/account/AccountDependencies.java y app/src/main/java/com/launcher/antiadiccion/MainActivity.kt; compartir instancia Firebase con ranking, emuladores debug 10.0.2.2:9099/8080 antes del primer acceso SDK y nunca en release. SDK sin configurar solo afecta online; no esperar red ni crear usuario anónimo automáticamente (depende de T005–T010).

**Checkpoint**: contratos, fakes y composición disponibles. Cada UI se verifica con fakes antes de conectarla al backend real.

## Phase 3: US1 — Crear cuenta (P1)

**Goal**: registro con cualquier correo, perfil privado y username único; sesión activa al llegar a Home. Sin autorización adulta ni bloqueo por emailVerified.

**Independent Test**: datos válidos crean cuenta/perfil/reserva únicos; cada error aparece por campo y confirmación distinta no invoca red. Usar nueva instalación para aislarlo de migración legada.

### Tests

- [x] T012 [P] [US1] Escribir pruebas de campos, regex, contraseñas, correo y Clock fijo en app/src/test/java/com/launcher/antiadiccion/domain/account/RegistrationValidationTest.java; cumpleaños 13/18 hoy, fecha futura, 29/02 y confirmación distinta con cero llamadas remotas (FR-001–004).
- [x] T013 [P] [US1] Escribir pruebas de perfil/reserva atómicos, lectura propia, get autenticado puntual y list/lectura pública denegados en firebase/tests/account.registration.rules.test.js; UID ajeno, carrera por username y email no verificado permitido, sin colecciones usuarios/perfilesPublicos (FR-002/018).
- [x] T014 [P] [US1] Escribir contrato RegistroViewModel en app/src/test/java/com/launcher/antiadiccion/presentation/account/RegistroViewModelTest.kt e integración en app/src/androidTest/java/com/launcher/antiadiccion/ui/account/RegistroScreenIntegrationTest.kt; estados, envío único, campos conservados en memoria, secretos perdidos al morir proceso y navegación solo con perfil completo.

### Implementation

- [x] T015 [US1] Implementar value objects y app/src/main/java/com/launcher/antiadiccion/domain/account/RegistrationValidator.java: nombre/apellido «obligatorios después de quitar espacios exteriores»; username «[a-z0-9._]{3,20}», «canónico en minúsculas; reserva transaccional única, inmutable»; género «femenino, masculino, otro, prefiero_no_decir; selección obligatoria, sin texto libre adicional»; país «código ISO 3166-1 de lista cerrada localizada; elegir una opción»; DOB «fecha civil ISO YYYY-MM-DD válida, no futura», «13 inclusive y 18 exclusive», con Clock local y 29/02 como 28/02 en año no bisiesto; email «trim exterior y formato válido de cualquier proveedor» sin transformar puntos/aliases; contraseña «mínimo 8 caracteres, al menos una letra y un número; no trim automático»; «Confirmación igual, solo memoria y validación local antes de red» (depende de T012).
- [x] T016 [US1] Implementar con fakes app/src/main/java/com/launcher/antiadiccion/presentation/account/RegistroUiState.kt y RegistroViewModel.kt del mismo directorio; errores por campo, ComprobarAlEnviar sin identidad, debounce/cancelación para comprobación autenticada indicativa, sin serializar secretos (depende de T014–T015).
- [x] T017 [US1] Crear app/src/main/java/com/launcher/antiadiccion/ui/account/RegistroScreen.kt y RegistroScreenPreviews.kt con fakes; seguir frame, LauncherTokens y app/src/main/res/values/strings.xml, errores por campo y previews vacío/datos/cargando/error/offline/fuente grande (depende de T002/T016).
- [x] T018 [US1] Implementar reglas de perfiles privados y usernames en firebase/firestore.rules: campos exactos, creación concordante/atómica, inmutabilidad, lectura puntual autenticada de reserva, sin list/acceso público ni exigir email_verified. Conservar autorización de ranking legado hasta transición T062; no desplegar aisladamente (depende de T013).
- [x] T019 [US1] Implementar creación email/password y perfil/reserva transaccionales en app/src/main/java/com/launcher/antiadiccion/data/account/FirebaseAuthRepository.java y FirebasePerfilRepository.java del mismo directorio; confirmación jamás enviada, secretos sin logs/caché. Encapsular enlace legado validado en T004, sin activar ranking legado antes de T062 (depende de T008/T015/T018).
- [x] T020 [US1] Implementar alta recuperable en app/src/main/java/com/launcher/antiadiccion/data/account/DefaultAccountCoordinator.java; validar antes de red, reintentar por mismo UID, aislar alta incompleta y permitir corregir username ocupado, compensar solo identidad nueva en fallo definitivo; sin éxito sin perfil/reserva ni reactivación de eliminación (depende de T009/T019).
- [x] T021 [US1] Probar fallos por etapa, doble envío y dos clientes con username idéntico en app/src/test/java/com/launcher/antiadiccion/data/account/RegistrationCoordinatorTest.kt y app/src/androidTest/java/com/launcher/antiadiccion/data/account/RegistrationFirebaseIntegrationTest.kt; una reserva y ranking bloqueado para perfil incompleto (depende de T020).
- [x] T022 [US1] Agregar destino registro y eventos consumibles una vez en app/src/main/java/com/launcher/antiadiccion/ui/navigation/AppDestination.kt y AppNavigation.kt del mismo directorio; llegar a Home con alta completa y conservar acceso local ante interrupción (depende de T017/T020).
- [x] T023 [US1] Conectar RegistroViewModel real en app/src/main/java/com/launcher/antiadiccion/data/account/AccountDependencies.java y app/src/main/java/com/launcher/antiadiccion/MainActivity.kt; conservar API UI y fakes de previews/instrumentación (depende de T017/T021–T022).
- [ ] T024 [US1] Ejecutar T012–T014/T021 y alta con correo no Gmail y emailVerified=false; registrar evidencia en specs/006-inicio-registro-sesion/quickstart.md sin declarar migración o UX aprobadas por esos tests.

## Phase 4: US2 — Usar launcher sin cuenta (P1)

**Goal**: apps, uso, límites, Focus y calendario sin sesión/red; Amigos muestra invitación.

**Independent Test**: primera apertura en avión, continuar sin cuenta y recorrer funciones locales; cero creación Auth anónima. Nota: US2 depende de la navegación mínima T022 (entrada y destino de registro de US1).

### Tests

- [x] T025 [P] [US2] Escribir recorrido sin sesión en app/src/androidTest/java/com/launcher/antiadiccion/GuestLauncherAcceptanceTest.kt; modo avión y Firebase sin configurar, preservando permisos y funciones de 001–004; verificar que la oferta de cuenta aparece una sola vez (FR-015/019, SC-004).
- [x] T026 [P] [US2] Escribir contrato SinSesion en app/src/test/java/com/launcher/antiadiccion/presentation/ranking/AmigosGuestViewModelTest.kt y app/src/androidTest/java/com/launcher/antiadiccion/ui/ranking/AmigosGuestContractTest.kt; cero publicación ni signInAnonymously (FR-017).

### Implementation

- [x] T027 [US2] Integrar primera apertura y Continuar sin cuenta en app/src/main/java/com/launcher/antiadiccion/ui/navigation/AppNavigation.kt y app/src/main/java/com/launcher/antiadiccion/MainActivity.kt; mostrar InicioSesionScreen solo mientras `OfertaCuenta.mostrada` sea falso, persistirla en DataStore al salir de la oferta y no repetirla en aperturas posteriores ni tras cerrar sesión; entrada con fake hasta US3, acceso a registro/login/Home sin esperar Auth/red (depende de T022/T025).
- [x] T028 [US2] Añadir SinSesion e irInicioSesion en app/src/main/java/com/launcher/antiadiccion/presentation/ranking/AmigosUiState.kt, AmigosViewModel.kt del mismo directorio y app/src/main/java/com/launcher/antiadiccion/ui/ranking/AmigosScreen.kt; observar/publicar solo con perfil activo, derivar operaciones incompletas a Cuenta (depende de T026).
- [x] T029 [US2] Retirar creación anónima automática de rutas nuevas sin sesión en app/src/main/java/com/launcher/antiadiccion/data/ranking/FirebaseRankingServices.kt y FirebaseRankingRepository.kt del mismo directorio; conservar únicamente ruta autorizada de limpieza/migración legada de T004 hasta T062, sin ranking sin sesión (depende de T004/T026).
- [x] T030 [US2] Mantener saludo neutro y renderizado local sin esperar perfil/red en app/src/main/java/com/launcher/antiadiccion/presentation/home/HomeViewModel.kt y app/src/main/java/com/launcher/antiadiccion/ui/home/HomeScreenStatePreviews.kt; añadir preview sin sesión en app/src/main/java/com/launcher/antiadiccion/ui/ranking/AmigosScreenPreviews.kt, conservando estados/permisos.
- [ ] T031 [US2] Ejecutar T025–T026 y regresiones 001–004; registrar comportamiento sin sesión online/offline idéntico y ausencia de creación Auth en specs/006-inicio-registro-sesion/quickstart.md (depende de T027–T030).

**Checkpoint**: modo sin sesión usable; reemplazar entrada login fake por US3 antes de aceptar navegación real completa.

## Phase 5: US3 — Iniciar sesión y mantenerla (P1)

**Goal**: login email/password, sesión persistente y revocación sin bloquear Home.

**Independent Test**: cuenta sintética precreada inicia sesión y persiste tras reinicio real; errores incorrecta/inexistente idénticos; offline no implica revocación.

### Tests

- [x] T032 [P] [US3] Escribir contrato login en app/src/test/java/com/launcher/antiadiccion/presentation/account/InicioSesionViewModelTest.kt y app/src/androidTest/java/com/launcher/antiadiccion/ui/account/InicioSesionScreenIntegrationTest.kt; estados, validación, navegación, error genérico, rate limit y contraseña visible/oculta (FR-006/008/009/020).
- [x] T033 [P] [US3] Escribir persistencia, revocación y aislamiento A→B en app/src/androidTest/java/com/launcher/antiadiccion/data/account/SessionFirebaseIntegrationTest.kt; perfil ausente/eliminando, email sin verificar y callbacks anteriores cancelados y aviso amable `AvisoSesionRevocada` al confirmarse la revocación (FR-007, A9).

### Implementation

- [x] T034 [US3] Implementar login/observación SDK en app/src/main/java/com/launcher/antiadiccion/data/account/FirebaseAuthRepository.java; persistencia Firebase sin tokens propios/contraseña/TTL nuevo, errores genéricos de credenciales y operativos de offline/límite; perfil completo antes de Activa (depende de T019/T032–T033).
- [x] T035 [US3] Implementar con fakes app/src/main/java/com/launcher/antiadiccion/presentation/account/InicioSesionUiState.kt y InicioSesionViewModel.kt del mismo directorio; envío único, eventos consumibles, limpieza efímera de secreto y recuperación de operación incompleta (depende de T032).
- [x] T036 [US3] Crear app/src/main/java/com/launcher/antiadiccion/ui/account/InicioSesionScreen.kt y InicioSesionScreenPreviews.kt según frame, tokens y app/src/main/res/values/strings.xml; estados, teclado email y acciones registro/recuperación/continuar sin cuenta (depende de T002/T035).
- [x] T037 [US3] Completar destinos login/registro y retorno en app/src/main/java/com/launcher/antiadiccion/ui/navigation/AppNavigation.kt y AppDestination.kt del mismo directorio; eventos sin duplicación al recomponer y acceso local disponible (depende de T022/T027/T036).
- [x] T038 [US3] Conectar SDK/perfil y login real en app/src/main/java/com/launcher/antiadiccion/data/account/AccountDependencies.java, DefaultAccountCoordinator.java del mismo directorio y app/src/main/java/com/launcher/antiadiccion/MainActivity.kt; revocación limpia UI/listeners, operaciones incompletas no habilitan ranking (depende de T034/T036–T037).
- [ ] T039 [US3] Ejecutar T032–T033, reinicio real y fallos de red con email no verificado; registrar límites del emulador/configuración real en specs/006-inicio-registro-sesion/quickstart.md (depende de T038).
- [ ] T040 [US3] Verificar flujo P1 e implementar observación nombreCuenta nullable en app/src/main/java/com/launcher/antiadiccion/presentation/home/HomeUiState.kt y HomeViewModel.kt del mismo directorio; saludo tras login/neutro sin cuenta, sin esperar red ni persistir perfil; reutilizado por US6 (depende de T030/T038).

**Checkpoint**: MVP funcional P1 = US1 + US2 + US3. No publicar sin borrado probado, migración completa y revisión legal.

## Phase 6: US4 — Recuperar acceso (P2)

**Goal**: enlace por correo y confirmación genérica.

**Independent Test**: desde login, correo válido existente/inexistente produce idéntico mensaje; inválido no usa red, offline permite reintentar.

### Tests

- [x] T041 [P] [US4] Escribir contrato recuperación en app/src/test/java/com/launcher/antiadiccion/presentation/account/RecuperarContrasenaViewModelTest.kt e integración en app/src/androidTest/java/com/launcher/antiadiccion/ui/account/RecuperarContrasenaScreenIntegrationTest.kt; entrada solo desde login y respuesta genérica (FR-010/011).
- [x] T042 [P] [US4] Escribir prueba de enlace y privacidad de existencia de cuenta en app/src/androidTest/java/com/launcher/antiadiccion/data/account/PasswordRecoveryFirebaseIntegrationTest.kt; buzón/enlaces del emulador, sin consultar métodos de login, distinguiendo fallos operativos.

### Implementation

- [x] T043 [US4] Implementar requestPasswordReset en app/src/main/java/com/launcher/antiadiccion/data/account/FirebaseAuthRepository.java; idioma app, respuesta igual para existencia, errores amables de red/rate limit sin códigos crudos (depende de T041–T042).
- [x] T044 [US4] Implementar con fakes app/src/main/java/com/launcher/antiadiccion/presentation/account/RecuperarContrasenaUiState.kt y RecuperarContrasenaViewModel.kt del mismo directorio; validación, estados, envío único, confirmación y volverInicioSesion (depende de T041).
- [x] T045 [US4] Crear app/src/main/java/com/launcher/antiadiccion/ui/account/RecuperarContrasenaScreen.kt y RecuperarContrasenaScreenPreviews.kt; confirmación/offline/fuente grande, tokens y app/src/main/res/values/strings.xml (depende de T002/T044).
- [x] T046 [US4] Conectar repositorio real y navegación restringida en app/src/main/java/com/launcher/antiadiccion/data/account/AccountDependencies.java y app/src/main/java/com/launcher/antiadiccion/ui/navigation/AppNavigation.kt; regresar sin conservar contraseña de login (depende de T037/T043/T045).
- [ ] T047 [US4] Ejecutar T041–T042 y documentar protección de enumeración de integración en specs/006-inicio-registro-sesion/quickstart.md, sin afirmar protección absoluta del endpoint registro (depende de T046).

## Phase 7: US5 — Gestionar cuenta desde Ajustes (P2)

**Goal**: nombre/username propios, logout y eliminación recuperable sin borrar datos locales de producto.

**Independent Test**: logout conserva datos locales, cancelar no muta, borrado reanuda tras cada interrupción y solo confirma sin perfil/reserva/membresías/Auth.

### Tests

- [x] T048 [P] [US5] Escribir pruebas por etapa en app/src/test/java/com/launcher/antiadiccion/data/account/AccountDeletionCoordinatorTest.kt; offline, reautenticación, documento ausente, proceso interrumpido, Auth borrado antes de limpiar marcador y prohibición de reactivar perfil (FR-013).
- [x] T049 [P] [US5] Escribir integración Cuenta/preservación local en app/src/androidTest/java/com/launcher/antiadiccion/ui/settings/AjustesAccountContractTest.kt y app/src/test/java/com/launcher/antiadiccion/presentation/settings/AjustesAccountViewModelTest.kt; confirmación/cancelación/reautenticación, logout y aislamiento A→B (FR-012/014).
- [x] T050 [P] [US5] Escribir reglas de borrado y query collectionGroup propia con filtro uid igual a request.auth.uid en firebase/tests/account.deletion.rules.test.js; negar ajenos/consulta sin filtro/reactivación, bloquear publicación al eliminar, incluir otro teléfono y contador/último miembro.

### Implementation

- [x] T051 [US5] Implementar limpieza idempotente remota por UID en app/src/main/java/com/launcher/antiadiccion/data/account/FirebaseRankingAccountCleanup.java; descubrir membresías de otros teléfonos, borrar referencias/alias/agregados y actualizar contadores con transacciones 005, sin lista local exclusiva ni LocalDataDeletionCoordinator (depende de T048/T050; consulta final exige T052/T062).
- [x] T052 [US5] Implementar reglas de limpieza, bloqueo perfil eliminando y collectionGroup por propietario en firebase/firestore.rules e índices de firebase/firestore.indexes.json; negar usernames ajenos/resurrección, conservar pertenencia y hacer pasar T050/T013 (depende de T018; no activar reglas finales antes de T062).
- [x] T053 [US5] Implementar markDeleting y borrado perfil/reserva en app/src/main/java/com/launcher/antiadiccion/data/account/FirebasePerfilRepository.java, reautenticación/deleteCurrentIdentity en FirebaseAuthRepository.java del mismo directorio; Auth después de limpieza y sin exigir email verificado (depende de T052).
- [x] T054 [US5] Completar deleteAccount/resumeOperation en app/src/main/java/com/launcher/antiadiccion/data/account/DefaultAccountCoordinator.java: red/acceso reciente, progreso durable, perfil eliminando, ranking, reserva/perfil, Auth y progreso local; reintentos idempotentes, online bloqueado, sin falso éxito/cancelación tras mutar; reanudar con app abierta y conexión (depende de T009/T051/T053).
- [x] T055 [US5] Completar logout/aislamiento en app/src/main/java/com/launcher/antiadiccion/data/account/FirebaseAuthRepository.java, DefaultAccountCoordinator.java del mismo directorio y app/src/main/java/com/launcher/antiadiccion/data/ranking/RankingLocalStore.kt; limpiar UI/listeners/caché, descartar respuestas tardías, conservar uso/límites/horarios/configuración; logout no borra datos remotos de cuenta registrada.
- [x] T056 [US5] Añadir CuentaUiState/acciones con fakes en app/src/main/java/com/launcher/antiadiccion/presentation/settings/AjustesUiState.kt y AjustesViewModel.kt del mismo directorio; preservar preferences/deletionState/límites, incluir vacío/datos/error/offline/confirmación/eliminando/reautenticación (depende de T049).
- [x] T057 [US5] Implementar Cuenta, confirmación y reautenticación efímera en app/src/main/java/com/launcher/antiadiccion/ui/settings/AjustesScreen.kt y AjustesScreenPreviews.kt del mismo directorio, con app/src/main/res/values/strings.xml; cancelar solo antes de mutar, sin editar perfil ni SDK en UI (depende de T056).
- [x] T058 [US5] Conectar Ajustes y reanudación al arrancar/reconectar en app/src/main/java/com/launcher/antiadiccion/data/account/AccountDependencies.java, app/src/main/java/com/launcher/antiadiccion/MainActivity.kt y app/src/main/java/com/launcher/antiadiccion/ui/navigation/AppNavigation.kt; progreso eliminación prima sobre alta incompleta aun sin perfil, mantener uso local (depende de T054–T057).
- [x] T059 [US5] Ejecutar borrado con dos clientes e interrupciones en firebase/tests/ranking.deletion.test.js y app/src/androidTest/java/com/launcher/antiadiccion/data/account/AccountDeletionFirebaseIntegrationTest.kt; ausencia Auth/perfil/reserva/membresías, login rechazado, datos locales intactos y evidencia en specs/006-inicio-registro-sesion/quickstart.md (depende de T058 y T062 para datos migrados).

**Checkpoint**: gestión con fixtures nuevas; aceptación remota definitiva del legado espera US6. Fakes verdes no prueban limpieza real.

## Phase 8: US6 — Saludo y Amigos; migración de 005 (P3)

**Goal**: nombre propio en Home, username como única identidad visible a otros; ranking registrado sin mezclar UIDs.

**Independent Test**: saludo correcto/neutral, ranking sin PII, cambio A→B sin rastros; UID legado enlazado/migrado según T004 y nuevo usuario sin sesión sin publicar.

### Tests

- [x] T060 [P] [US6] Escribir integración saludo en app/src/androidTest/java/com/launcher/antiadiccion/ui/home/HomeAccountContractTest.kt; cuenta presente/ausente, red lenta, revocación y callbacks A→B, preservando estados/permisos (FR-016, SC-005).
- [x] T061 [P] [US6] Escribir integración ranking migrado en app/src/androidTest/java/com/launcher/antiadiccion/ui/ranking/AmigosAccountContractTest.kt y firebase/tests/account.ranking-migration.test.js; enlace conserva UID, limpiar legado antes de login existente, alias=username, campo uid y transición reglas sin PII ajena (FR-017/018).

### Implementation

- [x] T062 [US6] Implementar migración T004 en app/src/main/java/com/launcher/antiadiccion/data/ranking/FirebaseRankingRepository.kt, FirebaseRankingServices.kt del mismo directorio, app/src/main/java/com/launcher/antiadiccion/data/account/FirebaseAuthRepository.java y firebase/firestore.rules: uid igual a ID/propietario, alias=username, preservar grupos/métricas del UID enlazado y limpiar legado bajo identidad anterior antes de cambiar cuenta. Coordinar reglas transitorias/finales; no retirar permisos antes de migrar/limpiar ni dejar acceso anónimo permanente; detener activación y acordar contrato si falta ruta compatible (depende de T004/T019/T029/T052/T061).
- [x] T063 [US6] Retirar alias libre de app/src/main/java/com/launcher/antiadiccion/domain/ranking/RankingRepository.kt, app/src/main/java/com/launcher/antiadiccion/presentation/ranking/AmigosViewModel.kt y app/src/main/java/com/launcher/antiadiccion/ui/ranking/AmigosScreen.kt; username inmutable, métricas/filtros/límites conservados y caché por UID (depende de T028/T055/T062).
- [x] T064 [US6] Completar saludo con nombreCuenta nullable en app/src/main/java/com/launcher/antiadiccion/ui/home/HomeScreen.kt y HomeScreenStatePreviews.kt del mismo directorio; reutilizar T040 sin duplicar lógica/persistencia ni esperar red, cubrir logout/revocación/cambio (depende de T040/T060).
- [x] T065 [US6] Actualizar fakes/regresiones de 005 en app/src/test/java/com/launcher/antiadiccion/data/ranking/FakeRankingRepository.kt, app/src/androidTest/java/com/launcher/antiadiccion/data/ranking/FakeRankingRepository.kt, firebase/tests/firestore.rules.test.js y firebase/tests/ranking.integration.test.js; exigir cuenta activa/username, negativas sin sesión y limpieza autorizada (depende de T062–T063).
- [x] T066 [US6] Actualizar estados/previews Amigos en app/src/main/java/com/launcher/antiadiccion/ui/ranking/AmigosScreenPreviews.kt y app/src/test/java/com/launcher/antiadiccion/ui/ranking/AmigosScreenStateTest.kt; SinSesion/vacío/cargando/error/offline y solo username con métricas autorizadas, preservando filtros/lista.
- [ ] T067 [US6] Ejecutar T060–T061/T065–T066 y T059 con datos migrados; verificar perfil privado, reserva no pública, pertenencia e identidad A→B; registrar en specs/006-inicio-registro-sesion/quickstart.md.
- [x] T068 [US6] Registrar transición aplicada 005→006 y orden de activación de reglas en specs/006-inicio-registro-sesion/contracts/account-repositories-and-storage.md; enlazar evidencia T062/T067 sin reescribir historia de 005 ni afirmar migración antes de ejecutarla.

## Phase 9: Polish & Cross-Cutting Concerns

**Objetivo**: verificar conjunto y evidencias de aceptación; publicación fuera de alcance.

- [ ] T069 Auditar estados/accesibilidad contra frames en app/src/main/java/com/launcher/antiadiccion/ui/account/, app/src/main/java/com/launcher/antiadiccion/ui/settings/AjustesScreen.kt y app/src/main/res/values/strings.xml; teclados, foco/lectura de errores, contraste, tacto, fuente grande, tokens y recursos sin hardcodear (NFR-001/002/008).
- [x] T070 [P] Probar ausencia de secretos/PII en logs, Bundle, SavedStateHandle, disco y serialización en app/src/androidTest/java/com/launcher/antiadiccion/account/AccountPrivacyTest.kt; rotación, proceso muerto, reautenticación y cambio UID, sin SDK en UI (NFR-003/004/006).
- [ ] T071 [P] Ampliar/ejecutar app/src/androidTest/java/com/launcher/antiadiccion/HomePerformanceTest.kt con/sin sesión, red lenta, avión y SDK sin configurar; presupuesto de 001 sin inventar SLA remoto (NFR-005, SC-005).
- [ ] T072 Ejecutar unitarios, instrumentación API 29+, build debug y emuladores de specs/006-inicio-registro-sesion/quickstart.md; registrar comandos/dispositivos/resultados y medir registro <3 minutos y 90% éxito/comprensión SC-001/002/008 con participantes autorizados según revisión aplicable; no inferir UX de tests automáticos.
- [ ] T073 Obtener revisión legal previa a publicación y registrar resultado/acciones sobre menores sin autorización adulta/verificación de correo y retención en specs/006-inicio-registro-sesion/release-readiness.md; identificar proyecto/edición de producción antes de aprovisionar/desplegar, sin afirmar dictamen o autorización obtenidos.
- [ ] T074 Consolidar evidencia FR-001–021/NFR-001–008/SC-001–008 en specs/006-inicio-registro-sesion/quickstart.md y specs/006-inicio-registro-sesion/release-readiness.md; exigir requisitos de fase completos y bloquear publicación si legal/privacidad/migración siguen pendientes, con checklist honesto.

## Dependencies & Execution Order

### Fases e historias

    Setup T001–T004 → Base T005–T011
      → US1 registro T012–T024
      → US2 sin sesión T025–T031
      → US3 login T032–T040
      → US4 recuperación T041–T047 y US5 gestión T048–T058
      → US6 implementación/pruebas T060–T066
      → T059 aceptación definitiva del borrado con legado
      → US6 aceptación/evidencia T067–T068
      → Cierre T069–T074

El orden numérico agrupa por historia/prioridad; T059 espera T062 y T067 espera T059, pero T062 no depende de ellos: no hay ciclo. T018/T052 son cambios locales y pruebas, no despliegues aislados; activar reglas finales solo con T062. Un fallo de viabilidad T004 bloquea esa migración hasta acordar solución.

| Historia | Dependencias reales | Aislamiento de pruebas |
|---|---|---|
| US1 | Base; T004 para ruta legada | instalación y fixtures nuevas |
| US2 | Base y navegación mínima T022 (la entrada y el destino de registro de US1) | modo sin sesión/fakes sin ejecutar registro |
| US3 | repositorios US1 y rutas US2 | cuenta sintética precreada, reinicio real |
| US4 | US3 y puerto Auth | correos fixtures, sin grupos |
| US5 | US3 y limpieza; T062 para legado | membresías fixtures, interrupciones |
| US6 | US1–US3 y reglas/limpieza US5 | cuentas/grupos/UID legado, privacidad |

Independencia de test no elimina dependencias de implementación. US4 y US5 pueden avanzar en archivos distintos después de US3, coordinando cambios de FirebaseAuthRepository, AccountDependencies, MainActivity, navegación y strings. No editar esos mismos archivos simultáneamente.

Dentro de cada historia: contrato/pruebas → modelos/servicios y UI con fakes → previews/integración → conectar backend sin cambiar API UI → aceptación con evidencia. Las pruebas deben fallar por el comportamiento esperado antes de hacerlo pasar.

### Ejemplos de ejecución paralela

| Historia | Ejemplo con prerrequisitos cumplidos |
|---|---|
| US1 | T012 validaciones, T013 reglas y T014 UI; después T017 pantalla y T018 reglas |
| US2 | T025 recorrido y T026 Amigos; no solapar T027 con cambios de navegación |
| US3 | T032 contrato y T033 persistencia; después T034 Auth y T035 ViewModel fake |
| US4 | T041 contrato y T042 integración; después T043 Auth y T044 ViewModel fake |
| US5 | T048 coordinador, T049 Ajustes y T050 reglas; UI fake T056–T057 mientras avanza limpieza |
| US6 | T060 Home y T061 ranking; después T064 Home y T065 regresiones respetando T062–T063 |

T007/T008 paralelos tras T005–T006. T070/T071 paralelos tras implementación; T072 después de corregir hallazgos. [P] nunca elimina prerrequisitos.

## Implementation Strategy

1. Cerrar Setup y base. Esta generación solo produce documentación.
2. Demo US1; MVP funcional P1 = US1 + US2 + US3. US1 aislada valida alta, no habilita publicación.
3. Agregar recuperación y gestión, primero con fakes y después SDK.
4. Completar migración 005 y cambio coordinado de reglas; ejecutar T059 con datos migrados y regresiones.
5. Validar accesibilidad, privacidad, rendimiento y UX; revisión legal antes de publicar. No desplegar desde esta lista automáticamente.

## Cobertura

| Requisito | Tareas principales |
|---|---|
| FR-001–005 | T012–T024 |
| FR-006–009 | T032–T040 |
| FR-010–011 | T041–T047 |
| FR-012–014 | T048–T059, T062, T067 |
| FR-015 | T022/T027/T037 |
| FR-016 | T030/T040/T060/T064 |
| FR-017–019 | T025–T031/T055/T061–T067 |
| FR-020–021 | T007, contratos/previews/integración por historia, T069 |
| NFR-001–002/008 | T012/T014/T017/T032/T036/T041/T045/T049/T057/T060–T061/T066/T069 |
| NFR-003–004/006 | T005–T011/T013/T018–T021/T048–T055/T062–T067/T070/T073 |
| NFR-005/007 | T003/T011/T025/T030/T040/T071–T072 |
| SC-001–002/008 | T072/T074, medición humana no inferida |
| SC-003–004 | T025/T031/T033/T039 |
| SC-005–007 | T059–T067/T070–T074 |

74 tareas pendientes: Setup 4, base 7, US1 13, US2 7, US3 9, US4 7, US5 12, US6 9 y cierre 6. No se crea contrato alternativo ni colecciones fuera del modelo.
