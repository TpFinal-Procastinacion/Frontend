# Quickstart: validar Amigos y Ranking

## Requisitos

- JDK 21 para Gradle en el entorno de desarrollo y Android SDK con API 29 o superior.
- Node.js/npm y Firebase CLI (el paquete local `firebase-tools` queda instalado con `npm install`).
- Para probar la app contra Firebase real: proyecto de desarrollo con Authentication anónima habilitada y Firestore creado.
- `app/google-services.json` es configuración local del proyecto Firebase; no versionarlo ni compartirlo.

## 1. Pruebas locales sin Firebase

Desde la raíz del repositorio:

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug :app:compileDebugAndroidTestKotlin
```

Esperado: pasan las pruebas de dominio, ViewModel, UI y borrado; se compila la app y la suite instrumentada. Para ejecutar la prueba instrumentada de navegación con una app instalada, iniciar un emulador Android y ejecutar:

```powershell
.\gradlew.bat :app:connectedDebugAndroidTest
```

## 2. Emuladores de Authentication y Firestore

Desde `firebase/` en PowerShell:

```powershell
npm install
npm run test:emulator
```

El script ejecuta `firebase emulators:exec --only auth,firestore "npm test"` con las reglas del repositorio. Incluye pruebas de límites de campos, acceso de miembros/no miembros, creación y unión por código, y borrado en varios grupos. No requiere `google-services.json`, cuentas reales ni conexión a un proyecto Firebase.

## 3. TTL de los documentos

La política TTL de Firestore está declarada en `firebase/firestore.indexes.json` para el campo `expiraEn` de la colección de grupo `miembros`. Desplegar la configuración al proyecto seleccionado con:

```powershell
npx firebase deploy --only firestore:indexes
```

Cada publicación asigna `expiraEn` a 30 días desde la actualización; Firestore elimina eventualmente los documentos vencidos. El borrado explícito de Ajustes sigue siendo el mecanismo inmediato y no depende del TTL.

## 4. Dos dispositivos con el proyecto Firebase de desarrollo

1. Desplegar las reglas y la configuración TTL con `npx firebase deploy --only firestore:rules,firestore:indexes` desde `firebase/`.
2. Instalar `app/google-services.json` localmente y habilitar Authentication anónima en Firebase Console.
3. En el dispositivo A, abrir Amigos y crear una invitación. Compartir el código o link `antiadiccion://unirse/{codigo}`.
4. En el dispositivo B, abrir el link o introducir el código y unirse. Abrir Amigos en ambos; comprobar alias, posiciones y los tres filtros. Las fuentes sin datos disponibles deben aparecer como `No disponible`.
5. En Firestore, comprobar que cada `grupos/{codigo}/miembros/{uid}` contiene solo `alias`, `tiempoUsoMs`, `tareasCompletadas`, `rachaDias`, `fecha`, `actualizadoEn` y `expiraEn`; nunca debe incluir detalle de uso por app.

Las pruebas automáticas de reglas usan los emuladores; la app Android de esta guía usa el proyecto Firebase de desarrollo configurado localmente.

## 5. Modo avión y borrado

1. En un dispositivo que ya se haya unido a un grupo, activar modo avión y abrir Amigos. Debe mostrarse `SinConexion`, no datos cacheados como actuales; el botón de reintento debe seguir disponible.
2. Con conexión, en Ajustes → Borrar mis datos → confirmar. El borrado local se completa; los documentos propios de miembro y la identidad anónima se eliminan de todos los grupos.
3. Repetir sin conexión. La app debe informar que el borrado remoto está pendiente, conservar los códigos mínimos necesarios y reintentar al volver a primer plano con conexión. Confirmar desde el otro dispositivo que el usuario deja de aparecer después del borrado remoto (objetivo SC-AMI-02: menos de un minuto).
