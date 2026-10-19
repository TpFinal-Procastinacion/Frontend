# Data Model: Amigos y Ranking

## Dominio (`domain/ranking`, sin dependencias Android/Firebase)

| Tipo | Campos / comportamiento | Validación |
|---|---|---|
| `MetricaRanking` (enum) | `MENOR_TIEMPO_USO`, `MAS_TAREAS_COMPLETADAS`, `RACHA_LIMITES`. Expone `ordenarAscendente`; el extractor y la fecha diaria se aplican en `Clasificacion`. | Cerrado a 3 valores (FR-033a). |
| `CodigoGrupo` (value) | 10 chars del alfabeto `ABCDEFGHJKMNPQRSTUVWXYZ23456789`; `generar()`, `desdeTextoOLink()` | Normaliza mayúsculas; rechaza otros caracteres/longitud. |
| `Alias` (value) | 2–20 chars, sin caracteres de control | Recortado y normalizado a NFC. |
| `AgregadosMiembro` | `tiempoUsoMs: Long?`, `tareasCompletadas: Int?`, `rachaDias: Int?`; `null` = no disponible | `>= 0`; solo estos 3 (SC-AMI-01). |
| `PerfilAmigo` | `uid`, `alias`, `agregados`, `fecha` | Uid anónimo de Auth; `fecha` identifica el día de los agregados diarios. |
| `EntradaRanking` | `perfil`, `valor: Long?`, `posicion`, `esPropia` | `posicion >= 1`. |
| `GrupoAmigos` | `codigo`, `miembros: List<PerfilAmigo>`, `cantidadMiembros` | 1..20 miembros. |
| `Clasificacion` | `ordenar(miembros, metrica, uidPropio, fechaActual)` → `List<EntradaRanking>`; `podio()` (primeras 3 entradas) | Las métricas diarias de otra fecha se vuelven `null`; `rachaDias` no depende de `fecha`. Reglas de empate/`null` en [research.md](./research.md) §8. |
| `RecompensaDia` | `texto` (recurso), `ganador: PerfilAmigo?` | Placeholder hasta diseño. |

## Persistencia local (DataStore, `data/ranking/RankingLocalStore`)

| Clave | Tipo | Uso |
|---|---|---|
| `alias` | String | Alias propio. |
| `gruposUnidos` | Set<String> | Códigos de grupo (máx. 5). |
| `borradoNubePendiente` | Boolean | Reintento de borrado remoto; sobrevive al borrado local hasta completarse. |

El detalle de uso por app **nunca** se escribe aquí ni en Firestore.

## Firestore (resumen; reglas en [contracts/firestore-schema-and-rules.md](./contracts/firestore-schema-and-rules.md))

`grupos/{codigo}`: `creadoEn` (timestamp), `cantidadMiembros` (int).
`grupos/{codigo}/miembros/{uid}`: `alias` (string), `tiempoUsoMs` (int|null), `tareasCompletadas` (int|null), `rachaDias` (int|null), `fecha` (string `yyyy-MM-dd`, día local de los agregados), `actualizadoEn` (timestamp), `expiraEn` (timestamp, TTL).

## Relaciones y transiciones

- Usuario (uid anónimo) 0..5 grupos; grupo 1..20 miembros; un `miembros/{uid}` por usuario y grupo.
- Ciclo del miembro: *sin grupo* → crear/unirse → *publicando* (upsert al refrescar) → salir/borrar datos → *eliminado*.
- Los miembros cuya `fecha` ≠ hoy se muestran con su último valor marcado como "de otro día" o se omiten de la métrica diaria de tiempo/tareas (regla: se tratan como `null`); `rachaDias` se muestra tal cual.
- Ciclo de borrado: `borradoNubePendiente=true` → borrar miembros → borrar Auth → `false`.
