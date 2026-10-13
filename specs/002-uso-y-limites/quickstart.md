# Quickstart: validación de Uso y Límites por App

Guía para validar las superficies frontend con fakes; no verifica medición, persistencia ni enforcement backend.

## Requisitos

- Android Studio, JDK 17+ y Android SDK configurado para el proyecto.
- Emulador o dispositivo Android 10 (API 29) o superior.
- Contrato de pantallas revisado con backend y tema/tokens de `001-base-launcher`.
- Fakes capaces de producir los estados descritos en [screen-contracts.md](./contracts/screen-contracts.md).

## Validación automatizada

Desde la raíz del repositorio, en PowerShell:

```powershell
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:assembleDebug
```

Si se agregan pruebas instrumentadas de interacción Compose, ejecutar también:

```powershell
.\gradlew.bat :app:connectedDebugAndroidTest
```

## Resultados de validación de esta implementación

- `:app:testDebugUnitTest`: aprobado, 19 pruebas.
- `:app:assembleDebug`: aprobado.
- `:app:compileDebugAndroidTestKotlin`: aprobado.
- `:app:connectedDebugAndroidTest`: aprobado, 16 pruebas pasaron y 1 prueba de rendimiento preexistente (`HomePerformanceTest`) fue omitida.
- `git diff --check`: aprobado.
- Se abrió `MainActivity` mediante `ACTION_LIMIT_REACHED` y `EXTRA_LIMIT_PACKAGE_NAME` en el emulador; la jerarquía UI mostró el error esperado mientras no haya repositorio backend conectado y la acción para cerrar la pantalla.
- Se comprobó la pantalla de error de límite con escala de fuente 1.3: el mensaje y la acción de cierre permanecieron visibles/accesibles. La escala del emulador se restauró a 1.0.
- La comprobación visual con TalkBack y alto contraste en un dispositivo real sigue pendiente. Las pruebas de UI cubren semántica y acciones accesibles; la revisión estática de tema/tokens está registrada más abajo.
- Para esta ejecución, el emulador API 37 necesitó arranque en frío sin snapshot para que Package Manager instalara los APK. Se usó JDK 17 y se redirigió temporalmente la salida Gradle a `%TEMP%` por bloqueo de ACL en OneDrive; el script de redirección se eliminó al finalizar.

## Escenarios de UI

1. **Uso con datos**: cargar fake con total hoy, variación, siete días y apps limitadas. Verificar orden del gráfico, etiquetas accesibles, barras/porcentajes tal como vienen del estado y navegación disponible.
2. **Otros estados de Uso**: probar `Loading`, `Empty`, `Error` y `MissingPermission`; reintentar en error y navegar a PermisosScreen sin bloquear las otras pestañas.
3. **Ajustes**: cargar apps iniciales y restantes. Expandir “Ver más apps”, mover cada control a los dos extremos y un valor intermedio, y verificar que las callbacks entregan el paquete/posición esperados sin alterar preferencias/borrado.
4. **Acceso rápido al límite**: desde Home, abrir Ajustes, expandir “Ver más apps” si corresponde y mover el control junto a la app; comprobar que el cambio se emite en tres interacciones o menos.
5. **Avisos en Home**: emitir avisos de proximidad y límite alcanzado; validar texto neutral y acción/dismissal conectados al callback existente.
6. **Límite alcanzado**: probar `Loading`, `Data` disponible/no disponible para emergencia y `Error`. Abrir/cancelar el diálogo, confirmar y simular tanto éxito como fallo; comprobar que el frontend solo refleja el resultado informado.
7. **Tema y accesibilidad**: probar tema claro/oscuro y texto aumentado; validar contraste, semántica del gráfico y slider, targets táctiles y ausencia de valores visuales hardcodeados.

La exactitud de los minutos, el reinicio diario, el envío de notificaciones y el bloqueo de apps requieren escenarios backend/plataforma separados y no quedan acreditados por estas pruebas de UI.

La pantalla normal de límite se abre mediante un intent explícito a `MainActivity` con la acción y extra descritos en [screen-contracts.md](./contracts/screen-contracts.md). En esta entrega frontend, los repositorios backend permanecen sin implementación; los escenarios de UI usan fakes y la aplicación conectada muestra un error explícito hasta que se inyecte el adaptador backend.

## Revisión estática de accesibilidad y diseño

- Las pantallas usan estilos de `MaterialTheme` y espaciado/colores del tema; la revisión de `ui/usage`, `ui/limit` y `ui/settings` no encontró valores locales de color, tamaño de fuente ni dimensiones visuales en `dp`.
- El gráfico, el porcentaje de progreso y cada deslizador exponen descripciones semánticas. Los textos funcionales están en recursos localizados; las filas y pantallas permiten desplazamiento vertical cuando el contenido o el tamaño de letra lo requieren.
- Los sliders y botones usan controles Material con objetivos táctiles estándar; las alternativas y avisos son tarjetas táctiles. La ejecución visual con lector de pantalla, alto contraste y fuente ampliada en un dispositivo/emulador sigue pendiente de verificación manual.
