# Quickstart de validación — 006

Esta guía se ejecuta al implementar las tareas. El estado real de cada comprobación está en «Evidencia de implementación» al final; las pruebas instrumentadas y la verificación con dispositivo o proyecto Firebase real siguen pendientes.

## Prerrequisitos

JDK 17, Android SDK configurado en local.properties, dispositivo/emulador API 29+ y entorno Node compatible con las dependencias de firebase/package.json. Usar un proyecto de pruebas y emuladores; no cuentas reales de menores. Antes de trabajar con producción identificar proyecto y edición Firestore, configurar email/password, política de contraseña y protección de enumeración; no desplegar reglas de este diseño sin pruebas.

En emulador Android estándar, conectar Auth a 10.0.2.2:9099 y Firestore a 10.0.2.2:8080 mediante adaptadores debug antes del primer acceso SDK. No conectar UI directamente al emulador ni activar esta configuración en release. Pruebas de cliente pueden usar proyecto demo consistente con reglas y emuladores; verificar puertos en firebase/firebase.json.

## Comandos (PowerShell desde raíz)

```powershell
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:connectedDebugAndroidTest
.\gradlew.bat :app:assembleDebug
Push-Location firebase
npm install
npm run test:emulator
Pop-Location
```

Son comandos existentes; las pruebas nuevas se agregarán en implementación. Ejecutar pruebas de integración Android con emuladores Firebase arrancados aparte según la configuración debug. Ningún comando de esta guía despliega producción.

## Escenarios y resultados esperados

| Escenario | Resultado verificable | Trazabilidad |
|---|---|---|
| Registro correo no Gmail, edad 13–17 | sesión activa y perfil/reserva únicos; sin autorización adulta ni pantalla de correo obligatorio | US1, FR-001–005, A1–3/7 |
| Vacíos, DOB futura, cumple 13/18 hoy, 29/02, contraseña distinta o débil | errores de campo; confirmación distinta no invoca repositorio de red | FR-002–004 |
| Dos registros simultáneos con igual username | una reserva; segundo corrige; ningún perfil público a medias | US1, casos borde |
| Interrumpir cada paso del registro | reintento por UID o compensación; ningún éxito sin perfil; sin secretos en disco | US1, NFR-003 |
| Primera apertura / continuar sin cuenta / modo avión | Home y funciones de 001–004 disponibles; Amigos invita a iniciar sesión | US2, FR-015/017/019 |
| Login correcto, reinicio del teléfono, revocación | persistencia de sesión; revocación confirmada limpia cuenta sin cerrar launcher | US3, FR-006–009 |
| Recuperación existente/inexistente y correo inválido | mismo mensaje genérico para correos válidos; inválido local; email de prueba capturado por emulador | US4, FR-010/011 |
| Cerrar sesión y pasar de A a B | sin nombre, grupos, listeners ni respuestas tardías de A en B; datos locales conservados | US5, FR-012/014 |
| Cancelar eliminar | cero mutaciones | US5 |
| Eliminar, cortar red/proceso después de cada etapa, reautenticar | bloquea online; reanuda con app abierta; éxito solo tras limpieza completa, sin datos de ranking/reserva/perfil/Auth | FR-013, SC-007 |
| Crear cuenta desde UID anónimo antiguo | enlace validado con configuración real; grupos propios preservados y alias=username; sin sesión ya no publica | integración 005/006 |
| Intentar leer perfil ajeno, listar usernames, publicar sin sesión o con perfil eliminando | denegado por reglas; usuario activo miembro sí ve ranking autorizado | FR-018, NFR-004/006 |
| Membresía creada en otro teléfono | consulta remota de propietario la descubre y borra; no depender de IDs del teléfono actual | FR-013, A10 |
| Rotación/proceso eliminado/logs | ningún secreto persistido; fuente grande no corta errores | NFR-001–003 |

Para cada pantalla usar matriz de [contratos](./contracts/screen-contracts.md), fakes y prueba de integración. Añadir regresiones a pruebas existentes de 005 al retirar anonymous y alias editable. Las pruebas de reglas deben cubrir escrituras parciales, reserva de otro UID, reconstrucción de perfil eliminando, consulta collectionGroup propia/ajena y contador de grupos.

## Evidencia para aceptación

- Registrar resultados y dispositivo de ejecución; no confundir suites existentes verdes con feature implementada.
- Medir registro <3 minutos y 90% de comprensión/éxito con participantes autorizados según revisión legal; usar datos sintéticos durante desarrollo.
- HomePerformanceTest debe mantener presupuesto de 001 con red lenta o SDK sin configurar; las cuentas no pueden impedir abrir apps.
- Revisar todos los documentos remotos del UID eliminado desde entorno de pruebas, incluida membresía de otro teléfono; no afirmar borrado por solo desaparecer de pantalla.
- Acordar contratos entre frontend/backend y completar frames Figma antes de implementar UI; revisar normativa y retención aplicables antes de publicar.

## Evidencia de implementación (2026-11-02)

**Entorno**: Windows; no hay JDK 17 instalado, se compiló con JDK 21 (`C:\Users\mario\.jdks\ms-21.0.12.1`) y `jvmTarget`/`sourceCompatibility` 17 del proyecto. El directorio `app/build` dentro de OneDrive da `AccessDeniedException`; se compiló redirigiendo `build` fuera de OneDrive con un init script de Gradle propio de la sesión (no está en el repositorio). Node v24 y Firebase Emulator Suite (Auth + Firestore) funcionaron.

**Comandos ejecutados**

```powershell
$env:JAVA_HOME = "C:\Users\mario\.jdks\ms-21.0.12.1"
.\gradlew.bat -I <init-script-que-redirige-build> :app:testDebugUnitTest :app:compileDebugAndroidTestKotlin :app:assembleDebug --offline
Push-Location firebase; npm install --no-package-lock; npx firebase emulators:exec --only auth,firestore --project antiadiccion-test "npm test"; Pop-Location
```

**Resultados**

| Verificación | Resultado |
|---|---|
| Pruebas unitarias (`testDebugUnitTest`) | 118 ejecutadas; 116 pasan. Fallan 2 que **ya fallaban en HEAD** sin estos cambios (`AmigosScreenStateTest.rendersRankingPodiumMetricsAndNoDataLabels` y `AjustesScreenLimitTest.showMoreAppsExpandsTheRemainingAppList`, ambas por `assertIsDisplayed` fuera de pantalla). |
| Compilación de `androidTest` y `assembleDebug` | OK. Las pruebas instrumentadas **no se ejecutaron** (no hay dispositivo/emulador Android). |
| Reglas Firestore con emulador (registro, eliminación, ranking, migración) | Pasan todas. |
| Auth con emulador: enlazar identidad anónima conserva el UID y pasa a proveedor `password`; correo de cualquier proveedor sin verificar; credenciales erróneas | Pasan. |

**No verificado**: protección de enumeración de correos y comportamiento real de envío de recuperación (solo existen en un proyecto Firebase real); reinicio real del teléfono; rendimiento de Home con red lenta; medición de SC-001/002/008 con personas; accesibilidad contra frames (no hay frames); revisión legal.

**Pruebas instrumentadas (escritas, compiladas, no ejecutadas)**: `ui/account/*IntegrationTest`, `*ContractTest`, `GuestLauncherAcceptanceTest`, `account/AccountPrivacyTest` y las de Firebase en `data/account/*FirebaseIntegrationTest`. Para las de Firebase: desde `firebase/` ejecutar `npx firebase emulators:start --only auth,firestore --project demo-antiadiccion`, tener un emulador/dispositivo Android debug sin `google-services.json` y correr `.\gradlew.bat :app:connectedDebugAndroidTest`; la app se conecta a `10.0.2.2` solo en compilaciones debug con la propiedad `antiadiccion.firebase.emulator=true` (`network_security_config_debug.xml` permite HTTP únicamente a ese host). Sin emuladores, esas pruebas se omiten.

**Nota de plataforma**: DataStore en disco no admite varias escrituras seguidas en JVM de Windows (`renameTo` no sobrescribe); por eso `OperationProgressStoreTest` usa un DataStore en memoria para las escrituras repetidas. En Android no aplica.
