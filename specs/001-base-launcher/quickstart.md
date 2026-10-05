# Quickstart: validación de Launcher Base y Permisos

Esta guía define la validación end-to-end para el módulo Android. El scaffold Gradle y el módulo `app/` ya están presentes.

## Requisitos

- Android Studio y Android SDK instalados.
- Emulador o dispositivo con Android 10 (API 29) o superior.
- Para comprobar permiso de notificaciones, un emulador API 33+.
- Al menos una app adicional instalable/iniciable en el dispositivo para probar el catálogo.
- Tokens/export de Figma aprobados y contratos de pantallas acordados antes de implementar la UI final.

## Construir y ejecutar pruebas

Desde la raíz del repositorio:

```powershell
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:connectedDebugAndroidTest
.\gradlew.bat :app:installDebug
```

Si Gradle no puede arrancar, corregir primero los requisitos del entorno (JDK 17 y Android SDK configurados); no reemplazar silenciosamente el wrapper por una descarga o instalación global de Gradle.

## Escenarios manuales de aceptación

1. **Launcher HOME**: instalar la app y elegirla como pantalla de inicio mediante el flujo del sistema. Presionar Home y medir que HomeScreen se muestra en menos de 1 segundo.
2. **Catálogo**: comprobar nombre e ícono de apps iniciables; tocar varias para abrirlas. Instalar/desinstalar una app y comprobar que el catálogo se actualiza sin reiniciar la app.
3. **Permisos faltantes**: denegar/revocar uno por vez (Usage Access, overlay, calendario y notificaciones cuando aplique). Confirmar explicación previa, acceso al flujo correcto del sistema y deshabilitación solo de la función dependiente; abrir apps desde Home continúa funcionando.
4. **Permisos por versión**: confirmar que `INTERNET` se explica sin falso diálogo runtime y que permisos de features futuras indican “no disponible en esta versión”.
5. **Navegación**: seleccionar Home, Uso, Amigos y Ajustes; seleccionar Calendario desde el control superior de Home. Destinos futuros deben mostrar placeholder informativo sin crash.
6. **Preferencias**: cambiar notificaciones, recordatorios y tema; cerrar/relanzar y verificar persistencia local. Separar la preferencia de notificaciones del permiso Android.
7. **Borrado local**: sembrar datos locales fake, solicitar borrado, cancelar y comprobar que persisten; repetir y confirmar, comprobando limpieza de historial, límites, horarios y configuración. Simular error y verificar que no aparece éxito falso.
8. **Tema y accesibilidad**: validar que los estilos provienen de tokens compartidos, que no hay valores visuales hardcodeados en pantallas, que el texto escala y que targets táctiles/contraste son adecuados.

Los contratos y entidades se describen en [contracts/screen-contracts.md](./contracts/screen-contracts.md) y [data-model.md](./data-model.md).

## Estado de validación del entorno de implementación

- `git diff --check` y la validación XML de `AndroidManifest.xml`/`strings.xml` se ejecutan localmente.
- Entorno validado con el JDK 21 de Android Studio (`C:\Users\mario\.jdks\ms-21.0.12.1`) y Android SDK 36.
- `:app:testDebugUnitTest`: **BUILD SUCCESSFUL**; las pruebas Compose JVM usan Robolectric SDK 35.
- `:app:compileDebugAndroidTestKotlin`: **BUILD SUCCESSFUL**.
- `:app:assembleDebug`: **BUILD SUCCESSFUL**.
- Validación instrumental realizada el 2026-10-05 en `emulator-5554`, Medium Phone x86_64, Android 17 / API 37. Este dispositivo cumple API 29+ y API 33+; no reemplaza una matriz de compatibilidad en las versiones mínimas.
- Los almacenes de historial, límites y horarios todavía no existen en esta feature; sus adaptadores de borrado están conectados como vacíos hasta que las subdivisiones propietarias proporcionen dichos almacenes. DataStore sí borra las preferencias locales.

## Resultados de T021 y T045; bloqueo de T046

| Validación | Resultado |
|---|---|
| Pruebas unitarias | 5 pruebas aprobadas con Robolectric API 35. |
| Contratos instrumentados | 8 pruebas aprobadas: navegación integrada con catálogo vacío, permisos y preferencias/borrado. |
| Catálogo y apps protegidas | 2 pruebas aprobadas con `LauncherAcceptanceTest`: resolución real de apps fuera del hilo principal y apertura de Teléfono/Ajustes sin acceso de uso concedido. No se realizan llamadas de emergencia. |
| SC-001 | **No aprobado de forma estable.** Una ejecución pasó con **842 ms, 265 ms, 172 ms**; tras recompilar e instalar el APK final, el primer retorno tardó **1609 ms** y falló el requisito `<1000 ms`. Se usa tecla HOME nativa, launcher predeterminado consentido y actividad ya inicializada. El fallo detiene las otras dos iteraciones del benchmark. |
| SC-008a / catálogo | 22 apps; consulta **62 ms**, actualización **139 ms** en la ejecución final. El test verifica que el trabajo del catálogo se despacha fuera del hilo principal. Primera consulta observada antes del calentamiento: **1438 ms**, también fuera del hilo principal. |
| SC-005 / SC-006 | Catálogo/apertura de Teléfono y Ajustes aprobados; Home sigue ofreciendo apertura ante un permiso ajeno ausente. La ruta de emergencia queda dentro de Teléfono: no se marca ningún número ni se valida una llamada real. |
| SC-TOK-01 | Revisión de fuentes: cero colores literales, dimensiones dp/sp o alpha numérico en pantallas/componentes fuera del tema; tipografía, radios y elevación consumen tema/tokens compartidos. |
| Suite final del dispositivo | **11 pruebas ejecutadas: 10 aprobadas, 1 fallo de rendimiento, 0 omisiones**, usando `AndroidJUnitRunner` sobre los APK finales instalados. La ejecución anterior había pasado las 11; no sustituye el resultado final. |

T021 y T045 quedan completadas porque se realizaron y registraron las mediciones y suites. T046 permanece pendiente: no se puede acreditar el rendimiento exigido por SC-001 en todas las ejecuciones. La ruta de reanudación conserva el catálogo existente mientras lo refresca en IO, pero vuelve a publicar estado y consultar el rol HOME; no se atribuye el retraso a una causa concreta sin perfilado. El siguiente paso es perfilar ese primer retorno con el APK final antes de introducir más cambios o aceptar el criterio.

Correcciones encontradas durante la validación: carga inicial de Ajustes, navegación independiente del estado del catálogo, refresco de permisos al reanudar, prevención de confirmaciones repetidas durante borrado, reutilización de la actividad HOME mediante `singleTask`, y superficie de tarjetas compatible con tema oscuro.

### Reproducir la medición real de HOME

La prueba de rendimiento necesita que el usuario haya elegido el launcher como predeterminado. Si no tiene ese rol, se omite explícitamente y **no acredita SC-001**. Gradle puede desinstalar los APK al terminar las pruebas conectadas, eliminando el rol; para medir sin perderlo:

```powershell
.\gradlew.bat :app:assembleDebug :app:assembleDebugAndroidTest
$adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
& $adb install -r ".\app\build\outputs\apk\debug\app-debug.apk"
& $adb install -r ".\app\build\outputs\apk\androidTest\debug\app-debug-androidTest.apk"
& $adb shell am start -n com.launcher.antiadiccion/.MainActivity
# En la app, elegir y confirmar el launcher predeterminado antes del siguiente comando.
& $adb shell am instrument -w -r com.launcher.antiadiccion.test/androidx.test.runner.AndroidJUnitRunner
& $adb logcat -d -s LauncherAcceptance:I "*:S"
```

El benchmark inyecta eventos de tecla mediante UiAutomation y espera el saludo visible en el árbol de accesibilidad de Compose; no usa el tiempo de `adb` ni el arranque del proceso `input` como medida de presentación. Los intentos anteriores basados en búsquedas de texto no compatibles con nodos virtuales de Compose o en el arranque de un comando shell no se consideran mediciones válidas de SC-001.

### Limitaciones del entorno

- Resultados de HOME para retorno en caliente, APK debug y un emulador API 37. No acreditan arranque en frío `<1 s`, rendimiento de un teléfono físico ni compatibilidad exhaustiva API 29/33. Un arranque en frío con `am start -W` observado durante diagnóstico dio 3440 ms; no se confunde con el retorno en caliente medido.
- La comprobación de IO y las duraciones del catálogo no sustituyen un perfilado de frames en dispositivos físicos.
- OneDrive impidió regenerar directorios de reportes (`AccessDeniedException`). La validación se completó redirigiendo temporalmente los directorios de build mediante un init script Gradle fuera de OneDrive, sin cambiar permisos del sistema ni borrar los reportes anteriores. Las rutas del ejemplo corresponden a un build normal; si se redirige su salida, usar los APK de ese directorio.
