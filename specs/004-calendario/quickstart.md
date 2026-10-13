# Quickstart: validación de Calendario

Guía para validar la pantalla, el contrato fake y la integración local con Calendar Provider. Las pruebas fake no sustituyen la verificación del proveedor real.

## Requisitos

- Android Studio, JDK 17+ y Android SDK configurado para el proyecto.
- Emulador o dispositivo Android 10 (API 29) o superior con una cuenta/calendario local utilizable.
- Contrato de pantalla revisado con backend y tema/tokens de `001-base-launcher`.
- Eventos de prueba de al menos dos días de la semana, incluyendo dos con el mismo horario y un día vacío.
- Concesión de permiso de lectura de calendario; la app no necesita permiso de escritura.
- Persistencia Room conectada al flujo de borrado local de `001-base-launcher`.

## Validación automatizada

Desde la raíz del repositorio, en PowerShell:

```powershell
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:assembleDebug
```

Si hay pruebas instrumentadas de navegación o Calendar Provider:

```powershell
.\gradlew.bat :app:connectedDebugAndroidTest
```

## Escenarios

1. **Entrada desde Home**: tocar el acceso de calendario en `HomeScreen`; validar que se abre `CalendarioScreen` sin alterar los destinos de navegación existentes.
2. **Semana y día actual**: validar los siete días de la semana visible, resaltado de hoy y lista del día actual con horas localizadas.
3. **Cambio de día**: seleccionar otro día con eventos y luego un día vacío; comprobar que cambia la lista y aparece el estado vacío sin perder la semana.
4. **Eventos simultáneos**: devolver dos eventos con la misma hora; comprobar que ambos aparecen separados y en orden determinista.
5. **Completar y persistir**: marcar una tarea, comprobar el cambio visible en menos de un segundo, reiniciar la app y verificar el estado en Room. Comparar el evento Calendar Provider antes/después; ningún campo del evento debe cambiar.
6. **Evento recurrente**: marcar una ocurrencia; comprobar que las otras ocurrencias del mismo evento/serie también presentan el estado de completado.
7. **Permisos**: negar lectura y comprobar `SinPermiso`; concederla desde `PermisosScreen`, volver y confirmar recarga. Revocar en Ajustes con la pantalla abierta y volver a la app; debe detectar la revocación sin cerrarse. Confirmar que no se solicita `WRITE_CALENDAR`.
8. **Error de persistencia**: simular escritura Room fallida; comprobar error visible y reintento. La UI no debe presentar un cambio fallido como persistido.
9. **Borrado local**: cancelar la confirmación y verificar que los completados permanecen; confirmar el borrado de datos locales y verificar que el estado local de tareas también se elimina.
10. **Accesibilidad**: validar nombres accesibles para días, horarios y control de completado; probar objetivos táctiles, tema y tamaño de fuente ampliado.

El fake debe cubrir cada estado y operación del contrato descrito en [screen-contracts.md](./contracts/screen-contracts.md). La persistencia se verifica contra Room; Calendar Provider instrumentado se usa solo para confirmar lectura y que sus eventos no sean modificados.
