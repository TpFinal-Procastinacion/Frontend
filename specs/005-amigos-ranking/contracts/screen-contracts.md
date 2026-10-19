# Contrato de pantalla: AmigosScreen

Contrato frontend/backend. Compose solo representa estado inmutable y emite acciones; Firebase queda detrás de `RankingRepository`.

**Aprobación de contrato**: frontend y backend aprobaron conjuntamente este contrato y el de Firestore el 2026-10-14, según confirmación del usuario. Los nombres personales no se registraron.

## `AmigosUiState` (inmutable)

| Variante | Datos / comportamiento |
|---|---|
| `Cargando` | Ranking aún no disponible; conserva la métrica seleccionada. |
| `ConDatos` | `metricaSeleccionada`, `metricasDisponibles` (las 3), `podio` (hasta 3 `EntradaRanking`), `recompensaDelDia?`, `clasificacion` (lista completa con posición, alias, valor formateable o "no disponible", `esPropia`), `codigoInvitacionPropio?`. |
| `Vacio` | El usuario no tiene grupos o no tiene amigos; ofrece generar o ingresar código. |
| `Error` | Fallo de Firebase con red presente; mensaje localizado y reintento. Los errores de acciones (`CodigoInvalido`, `GrupoLleno`, `LimiteGrupos`) se exponen mediante `aviso` sin perder el estado previo cuando existe una pantalla vacía o con datos. |
| `SinConexion` | Sin red; distinto de `Vacio` y `Error`; ofrece reintentar. |

Tipos inmutables; los valores se exponen en unidades de dominio y se formatean en UI con recursos.

## Acciones de usuario → `AmigosViewModel`

- `refrescar()` — publica agregados propios y relee el ranking.
- `seleccionarMetrica(metrica: MetricaRanking)` — reordena sin nueva consulta de red.
- `generarInvitacion()` — crea grupo si no existe y devuelve código/link para compartir.
- `unirseConCodigo(textoOLink: String)` — valida `CodigoGrupo`, crea el propio miembro.
- `cambiarAlias(alias: String)` — valida `Alias` (2–20).
- (Apoyo) `salirDelGrupo(codigo)`.

`AmigosViewModel` expone `LiveData<AmigosUiState>`; las operaciones de red corren fuera del hilo principal; el estado se actualiza solo tras confirmación del repositorio.

## `RankingRepository` (límite UI↔datos)

```text
observarClasificacion(): Flow<ResultadoRanking>  // Datos | Vacio | SinConexion | Error
publicarAgregados(fecha): ResultadoOperacion
crearGrupo(): CodigoGrupo
unirse(codigo: CodigoGrupo): ResultadoOperacion
salir(codigo): ResultadoOperacion
borrarDatosEnNube(): ResultadoOperacion          // FR-038b
```

`AgregadosRankingSource` (solo lectura, respaldado por `002`/`004`): `leerAgregadosDelDia(fecha): AgregadosMiembro` con métricas nulables.

## Integración con "Borrar mis datos"

`RankingCloudLocalDataEraser` implementa `LocalDataEraser`; ver [research.md](../research.md) §10. Debe informar fallo/pendiente sin bloquear el borrado local.

## Verificación

Preview o prueba Compose por cada variante (5), prueba de ViewModel con fake para las acciones, y una prueba de integración de contrato por pantalla.
