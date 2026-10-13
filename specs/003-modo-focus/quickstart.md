# Quickstart de validación: Modo Focus

Guía para verificar el contrato frontend con repositorio fake; no requiere permiso de uso ni espera a una alarma/reloj real. Consultar el [modelo de datos](./data-model.md) y los [contratos de pantalla](./contracts/screen-contracts.md).

## Prerrequisitos

- JDK 17 y Android SDK configurado para compileSdk 36.
- En Windows, usar el wrapper `.\gradlew.bat` desde la raíz.
- Para pruebas instrumentadas, emulador/dispositivo conectado con API 29 o superior.
- Las pruebas usan datos de apps, horarios, duraciones y sesiones fake; no alteran datos personales ni consultan servicios externos.

## Ejecutar validaciones

```powershell
.\gradlew.bat :app:testDebugUnitTest --tests "*ModoFocus*"
.\gradlew.bat :app:connectedDebugAndroidTest
.\gradlew.bat :app:assembleDebug
```

La primera orden cubre modelo/ViewModel y estado/acciones de pantalla relacionados con Focus. La segunda valida la integración Compose y navegación al bloqueo compartido; requiere dispositivo/emulador. La tercera confirma que la app se compila con el contrato y las pantallas.

## Escenarios esperados

1. Cargar una configuración fake: primero se observa `Loading`, luego `Data` con apps elegibles, duración y horarios.
2. Seleccionar/deseleccionar app, cambiar duración/prioridad y crear/editar/eliminar horario: cada acción actualiza el estado solo tras éxito; al simular fallo se presenta `Error`.
3. Activar manualmente con reloj fake: comienza una sesión con fin definido; al avanzar el reloj, expira al cumplirse la duración. Una sesión manual concurrente tiene prioridad sobre la programada.
4. En modo programado, variar día/hora fake para comprobar hora local, ocurrencia semanal y sesión creada con duración acordada; no esperar al reloj del sistema.
5. Enviar una app protegida desde el fake: no debe aparecer como seleccionable ni ser bloqueada por Focus.
6. Abrir la pantalla compartida con `ModoFocus`, `LimiteDiario` y ambas causas: se muestra el tiempo de la causa prioritaria, las dos siguen vigentes y, al expirar una, la otra mantiene el bloqueo si aún corresponde.
7. Presentar error o reintento: no declarar guardado/activación exitosa cuando el fake reporta fallo.

## Criterios de salida

- Pruebas unitarias y de UI para todos los estados aplicables (`Loading`, `Data`, `Error`) y cada acción.
- Pruebas de integración cubren configuración y pantalla compartida de bloqueo.
- La precisión de ±1 minuto (SC-002b) se mide con reloj controlado en pruebas backend; la UI solo muestra el tiempo recibido y no afirma verificar el scheduler.
- SC-005b se verifica con apps protegidas no elegibles y pruebas del enforcement backend; no se considera demostrado solo por una prueba de UI.
