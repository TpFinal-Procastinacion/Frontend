# Research: Uso y Límites por App

**Fecha**: 2026-10-05  
**Alcance**: decisiones de frontend para `002-uso-y-limites`, con medición, persistencia y enforcement reservados al backend.

## Decisiones

### UI existente y dependencias

- **Decisión**: implementar las nuevas superficies con Kotlin/Jetpack Compose, Material 3, ViewModel y LiveData existentes; reutilizar `LauncherTokens`, `LauncherCard`, el destino `AppDestination.Uso` y la estructura actual de `AjustesUiState`.
- **Rationale**: el módulo `app/` ya contiene estas dependencias, el tema común y las pantallas base. Añadir otra arquitectura o una biblioteca de gráficas aumentaría el alcance sin necesidad; los valores del gráfico se recibirán listos para dibujar.
- **Alternativas consideradas**: UI imperativa o biblioteca externa de gráficos (descartadas por duplicar tecnología para una visualización sencilla y romper consistencia con el scaffold).

### UI pasiva, estados y fakes

- **Decisión**: las pantallas reciben estado inmutable y callbacks. El ViewModel traduce acciones a llamadas del contrato; la UI no calcula uso, porcentajes, umbrales, días ni elegibilidad de emergencia. Cada estado tendrá fake para previews/pruebas.
- **Rationale**: conserva la separación de responsabilidades y permite desarrollar frontend/backend en paralelo.
- **Alternativas consideradas**: consultar APIs Android desde composables o calcular reglas de límites en la UI (descartadas por los principios IV y V y por el alcance solicitado).

### Configuración de límites y contrato compartido

- **Decisión**: mostrar los estados semánticos `Bloqueada`, `Limitada(minutos)` y `SinLimite`, sin codificarlos con números centinela. El deslizador informa posición normalizada y texto de valor proporcionados/aceptados por el contrato; el backend acuerda su conversión exacta a minutos.
- **Rationale**: el contrato base existente expone `dailyLimitMinutes`, pero ese entero por sí solo no distingue de forma segura los dos extremos especiales. La especificación define esos extremos pero no un máximo ni granularidad numérica; no corresponde al frontend inventarlos.
- **Alternativas consideradas**: asumir un límite máximo de minutos en la pantalla (descartado: sería una regla de producto no especificada); valores centinela dentro de `dailyLimitMinutes` (descartado: ambiguo y propenso a errores).
- **Gate**: acuerdo frontend/backend del tipo semántico, rango y persistencia antes de integrar el deslizador. La pantalla sigue presentando posición, etiquetas y cambios recibidos por el contrato.

### Avisos y pantalla de límite

- **Decisión**: mostrar avisos in-app usando los `HomeAlert` existentes en Home, y emplear estado de pantalla y callbacks para `LimiteAlcanzadoScreen`. El diálogo de emergencia solo confirma la acción y presenta el resultado informado por backend.
- **Rationale**: reutiliza patrones de UI y evita que la presentación afirme haber concedido minutos si la operación local falla o no está disponible.
- **Alternativas consideradas**: activar notificaciones Android, conceder minutos o redirigir otras apps desde la pantalla (fuera del frontend y de este plan).

### Acceso de uso y límites de plataforma

- **Decisión**: el backend detecta uso/bloqueo con su motor y comunica paquete/estado. El frontend muestra `LimiteAlcanzadoScreen` como pantalla normal de la app; no hospeda su contenido en `WindowManager`, implementa el servicio foreground ni consulta `UsageStatsManager`.
- **Rationale**: separa la presentación del enforcement y evita duplicar las APIs de plataforma. El permiso y el motor pertenecen al backend/base; la UI maneja únicamente estado y navegación.
- **Alternativas consideradas**: crear una UI overlay con `SYSTEM_ALERT_WINDOW`, un servicio foreground o una consulta de eventos desde composables (descartadas: responsabilidad backend y violación de separación de capas).

## Referencias del proyecto y de plataforma

- [Contrato de pantallas de `001-base-launcher`](../001-base-launcher/contracts/screen-contracts.md): estados inmutables, ViewModels con LiveData y fakes.
- [Modelo de datos de `001-base-launcher`](../001-base-launcher/data-model.md): `AppInstalada`, `AppConLimite` y contrato combinado de Ajustes.
- [UsageStatsManager](https://developer.android.com/reference/android/app/usage/UsageStatsManager) y [acceso especial de estadísticas de uso](https://developer.android.com/reference/android/provider/Settings#ACTION_USAGE_ACCESS_SETTINGS): contexto de integración backend; esta pantalla no llama esas APIs.
- [Permiso de notificaciones](https://developer.android.com/develop/ui/compose/notifications/notification-permission): contexto para integración de avisos de sistema, fuera del alcance de la UI de esta feature.
