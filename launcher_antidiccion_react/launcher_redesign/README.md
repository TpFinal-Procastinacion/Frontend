# Launcher Anti-Adicción — Rediseño en React

## Ejecutar
```bash
npm install
npm run dev
```

Abrí la dirección local que muestre Vite. Para generar producción: `npm run build`.

## Páginas
- Inicio: hero, métricas, favoritos, accesos.
- Uso: tarjetas de actividad, gráfico semanal y listado por app.
- Amigos: ranking vacío, código de invitación, alias.
- Calendario: semana actual, agregar y completar tareas.
- Ajustes: notificaciones, tema, límites, modo Focus.

## Importante
Este es un prototipo frontend con **datos inventados para mostrar la interfaz**. No lee el uso del dispositivo ni aplica límites reales. Copilot debe conectar la interfaz a los componentes y permisos del launcher Android original. Los cambios de estado son locales y mayormente no persistentes; el botón de borrar elimina la clave `focus-redesign-v1` (reservada para una futura persistencia). Las notificaciones, permisos y Focus muestran mensajes de demostración.

## Prompt para Copilot
Usá este proyecto como referencia visual y de componentes para rediseñar mi launcher Android. Mantené las funcionalidades, navegación, permisos, estadísticas y almacenamiento reales del proyecto existente; no sustituyas la integración nativa por datos simulados. Reutilizá el sistema de colores, la tipografía, las dimensiones, las tarjetas, el gráfico, los iconos y los estados de pantalla. Implementá estados reales de carga, vacío, error y permisos denegados. Respetá TalkBack, áreas táctiles mínimas 48dp y contrastes accesibles. Si el proyecto es React Native, traducí los estilos y elementos HTML a View/Text/Pressable. Si es Kotlin/Jetpack Compose, convertí los componentes a Composables con Material 3 conservando la identidad visual.
