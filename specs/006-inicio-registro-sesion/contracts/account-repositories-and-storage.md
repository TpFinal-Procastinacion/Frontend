# Account Repositories and Storage Contracts

API descriptiva Java 17; no implementación. Dominio sin Firebase/Android. ViewModels adaptan observaciones al LiveData. Usar resultados tipados y callbacks cancelables o CompletionStage según la implementación Java, sin bloquear hilo principal.

## Puertos

| Puerto | Operaciones y semántica |
|---|---|
| AuthRepository | `observeSession(SessionObserver): Subscription`; `createAccount(email, Secret): CompletionStage<AuthResult>`; `signIn(email, Secret): CompletionStage<AuthResult>`; `requestPasswordReset(email): CompletionStage<RecoveryResult>`; `signOut(): CompletionStage<OperationResult>`; `reauthenticate(Secret): CompletionStage<OperationResult>`; `deleteCurrentIdentity(): CompletionStage<OperationResult>`; `linkLegacyIdentity(email, Secret): CompletionStage<AuthResult>`. |
| PerfilRepository | `observeOwnProfile(uid, ProfileObserver): Subscription`; `checkUsername(username): CompletionStage<AvailabilityResult>`; `createProfileAndReserve(uid, ProfileDraft): CompletionStage<ProfileResult>`; `markDeleting(uid): CompletionStage<OperationResult>`; `deleteOwnProfileAndReservation(uid): CompletionStage<OperationResult>`. |
| AccountCoordinator | `register(RegistrationDraft, Secret, SecretConfirmation): CompletionStage<AccountResult>`; `observeAccount(AccountObserver): Subscription`; `deleteAccount(): CompletionStage<DeletionResult>`; `resumeOperation(): CompletionStage<AccountResult>`. Orquesta repositorios, limpieza ranking y progreso sin exponer SDK. |
| RankingAccountCleanup | `deleteAllMemberships(uid): CompletionStage<OperationResult>`; consulta remota por propietario, limpieza idempotente y actualización de grupos. No limita búsqueda a IDs guardados en teléfono. |
| OperationProgressStore | `read(uid)`, `save(uid, tipo, etapa, referencias)`, `clear(uid)`; sin secretos ni perfil. La implementación local se mantiene privada a infraestructura. |

`Subscription.cancel()` cancela observación; todas las respuestas comprueban UID/generación. `Secret` y confirmación son efímeros, no serializables y con toString redactado; confirmación solo coordinador/validación local, nunca AuthRepository.

Resultados: `Success`, `FieldInvalid`, `UsernameUnavailable`, `InvalidCredentials`, `Offline`, `RateLimited`, `RequiresRecentLogin`, `ProfileIncomplete`, `DeletionInProgress`, `Unexpected` sin detalles de cuentas en UI. Availability: desconocida, indicativa disponible, no disponible, comprobar al enviar. `RecoveryResult` no diferencia existencia de cuenta.

## Persistencia y reglas a implementar

- `perfiles/{uid}`: campos exactos del modelo; get solo dueño, list denegado; creación por dueño con perfil/reserva atómicos y vinculados, tipos/longitudes y enumeraciones validados; username/fechaNacimiento inmutables en esta versión. Transición activo→eliminando irreversible. Perfil eliminando no permite escribir datos de ranking. No exigir email_verified.
- `usernames/{username}`: reserva exacta con `uid`; creación transaccional solo para UID autenticado propietario y perfil concordante; no sobrescribir reservas; sin list. Lectura puntual autenticada para disponibilidad. Eliminar solo por propietario durante limpieza; sin nombre, correo ni DOB.
- `grupos/{codigo}/miembros/{uid}`: conservar métricas de 005; alias igual a username de perfil activo al crear/publicar. Añadir campo técnico `uid` igual al ID y request.auth.uid para búsqueda remota de membresías propias mediante collectionGroup; migrar documentos de identidad antigua autorizada antes de uso de cuenta nueva. Es índice de propiedad, no nuevo dato solicitado al usuario.
- Para collectionGroup `miembros`, permitir consulta propia con filtro `uid == request.auth.uid`, incluso en eliminación, sin permitir listar membresías de terceros fuera de un grupo compartido. Añadir índice que exija el emulador y probar consulta/denegación. Las reglas no filtran resultados: una consulta sin restricción de UID debe fallar.
- La lectura del ranking de grupo exige cuenta activa y pertenencia; borrar la propia membresía se permite al propietario en eliminación, conservando invariantes de contador y borrado de último grupo. No reemplazar controles de pertenencia por un simple request.auth != null.
- Validar nuevas escrituras contra perfil activo y proveedor email/password; no habilitar ranking a anónimos ni usuarios sin perfil. No cambiar estado a activo tras marcar eliminando. Todas las rutas no enumeradas siguen denegadas.

## Secuencias y fallos

**Registro**: validar local → crear/enlazar Auth → transacción perfil+reserva → publicar sesión activa. Doble clic tiene una operación; reintentos no crean otro UID. Conflicto de username permite corregir sin exponer cuenta incompleta a Amigos. Auth creado sin perfil se recupera al siguiente acceso; fallo definitivo requiere compensación/reintento, no un éxito falso.

**Borrado**: confirmación → red/reautenticación reciente → guardar progreso → marcar perfil eliminando → consultar y borrar todas las membresías propias (con reintentos e invariantes de grupo) → eliminar reserva/perfil → eliminar Auth → limpiar progreso, listeners y UI. Guardar cada etapa antes de continuar y tolerar repeticiones; si una etapa falla, conservar progreso, bloquear funciones online de cuenta y ofrecer reanudar. Contraseña de reautenticación nunca se conserva entre intentos.

**Migración**: tratar un UID anónimo como legado, no como cuenta activa. En registro nuevo, probar enlace soportado por configuración de enumeración y mantener UID si funciona; migrar alias a username y campo uid antes de autorizar publicaciones. En login a cuenta existente no fusionar UIDs; limpiar datos anónimos bajo identidad anterior antes del cambio y conservar datos locales de producto. Si no hay red o no se puede limpiar, detener cambio online con recuperación explícita; el launcher local sigue funcionando. Datos remotos de una cuenta registrada anterior permanecen de su dueño, sus IDs locales nunca se reutilizan en otra cuenta.

## Compatibilidad

Esta feature modifica la integración de 005: autenticación, alias, campo técnico uid, reglas y pruebas existentes. Sus documentos anteriores describen la versión anónima; este contrato define la evolución para 006, sin reescribir historia ni afirmar que el código ya fue migrado. Los agregados y límites de grupos no cambian.

## Transición aplicada 005 → 006 (2026-11-02)

Aplicada en código y reglas; verificada con emuladores, **no** con un proyecto Firebase real (T004 queda abierta).

- **Identidad**: `FirebaseRankingServices` ya no crea usuarios anónimos. El ranking usa `IdentidadRankingSource` (uid y username de la cuenta activa). `RankingRepository.cambiarAlias` y el alias libre se eliminaron; el alias de miembro es siempre el username del perfil.
- **Migración de una identidad anónima**: `DefaultAccountCoordinator.register` intenta `linkLegacyIdentity` (conserva el UID, probado en el emulador de Auth) y, si falla, crea una cuenta nueva. `signIn` desde una identidad anónima limpia primero sus membresías y, si no puede, no cambia de cuenta. Los grupos locales anteriores se conservan solo si la cuenta ya es miembro (`RankingLocalStore.replaceGroups`); al cerrar sesión se borran (`clearOwner`).
- **Reglas** (`firebase/firestore.rules`): se reemplazó `signedInAnonymously()` por `activeAccount()` (proveedor `password` con perfil `activo`). Un perfil `eliminando` y una identidad anónima heredada solo pueden **retirar** su membresía (`mayLeave()`), nunca publicar ni leer. `miembros` incorpora el campo `uid`, validado contra `request.auth.uid`, y una consulta `collectionGroup` por propietario.
- **Orden de activación**: desplegar reglas e índice (`firestore.indexes.json`, `fieldOverrides` de `miembros.uid`) **antes** de publicar la app; las reglas nuevas rechazan a las versiones anónimas de 005 para publicar. No desplegar desde esta feature automáticamente.
- **Datos de 005**: los miembros antiguos no tienen `uid`; el campo se agrega en la primera publicación de la cuenta migrada. Hasta entonces la limpieza por propietario no los encuentra, y se usa además la lista local de grupos como respaldo.
