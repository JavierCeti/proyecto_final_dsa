# proyecto_final_dsa: Red de ciclovías entre estaciones MiBici

Proyecto en equipo de **Estructuras de Datos y Algoritmia** (problemática #2, "Red de ciclovías entre estaciones de bicicleta compartida").

Modelamos con grafos la red vial del Centro de Guadalajara (OpenStreetMap) y las 470 estaciones de **MiBici**. Sobre esos grafos implementamos **desde cero** en Java siete algoritmos (BFS, DFS, profundidad limitada, profundidad iterativa, A\*, Kruskal y Prim) y los comparamos con experimentos sobre datos reales.

| Pregunta | Algoritmo | Escenario |
|---|---|---|
| ¿Qué estaciones alcanzo con a lo sumo *k* trayectos de ≤ 500 m? | BFS | B |
| ¿Cuál es la ruta con menos segmentos de calle entre dos estaciones? | BFS, IDS | A |
| ¿Cuántas componentes desconectadas tiene la red de estaciones y cuáles son? | DFS (recursivo e iterativo) | B |
| ¿Hay ruta con a lo sumo *L* segmentos? (SOLUCIÓN, FALLO o CORTE) | DLS | A |
| ¿Cuál es la ruta más corta en metros? | A\* con h = 0, haversine y ALT | A |
| ¿Cuál es el trazo de ciclovía de longitud mínima que conecta todas las estaciones? | Kruskal y Prim | C |

## Escenarios

| Escenario | Nodos | Aristas | Peso |
|---|---|---|---|
| **A. Red vial** (principal) | 4,332 nodos OSM: la componente mayor del bbox (20.667, −103.358, 20.683, −103.338); se descartaron 36 | 5,435 segmentos de calle, no dirigidos | metros (haversine) |
| **B. Red de estaciones** | 470 estaciones | 1,415 aristas: pares a ≤ R = 500 m | metros |
| **C. Grafo completo** | 470 estaciones (y 100 y 200) | 110,215 aristas: todas contra todas | metros |

Las 47 estaciones dentro del bbox se anclan al nodo vial más cercano. Detalles y justificación en [docs/propuesta.md](docs/propuesta.md) y [docs/decisiones.md](docs/decisiones.md).

## Requisitos

- **JDK 17 o superior.** `JAVA_HOME` debe apuntar a un **JDK**, no a un JRE; se comprueba con `javac -version`.
- No hace falta instalar Maven: el repositorio trae **Maven Wrapper** (`./mvnw`, o `mvnw.cmd` en Windows).
- Python 3 con `matplotlib`, sólo para las gráficas (`pip install matplotlib`).
- `curl`, sólo para volver a descargar los datos.

## Datos

Los datos crudos ya están en `datos/crudos/` (pesan menos de 1 MB). Para volver a descargarlos:

```bash
./datos/descargar.sh
```

| Fuente | Enlace | Archivo | Descarga |
|---|---|---|---|
| Estaciones MiBici (portal de datos abiertos de MiBici) | https://www.mibici.net/es/datos-abiertos/ | `nomenclatura_2026_10.csv` | 2026-12-11 |
| Red vial de OpenStreetMap (© colaboradores de OpenStreetMap, licencia ODbL) | Overpass API, instancia https://maps.mail.ru/osm/tools/overpass/api/interpreter; consulta en `datos/consulta_overpass.txt` | `red_vial_centro_gdl.json` (snapshot OSM 2026-12-12T01:17Z) | 2026-12-11 |

> overpass-api.de bloqueó la IP desde la que se descargó; por eso se usó la instancia de VK Maps, que sirve los mismos datos de OSM. Para usar otra: `OVERPASS_URL=https://overpass-api.de/api/interpreter ./datos/descargar.sh`. Como OSM cambia a diario, una descarga nueva puede variar un poco el número de nodos.

## Compilar y probar

```bash
./mvnw clean verify          # compila y corre las pruebas JUnit 5
./mvnw javadoc:javadoc       # documentación en target/reports/apidocs/
```

Hay **61 pruebas** con grafos pequeños de resultado conocido y validación contra JGraphT (sólo en `src/test`). Mientras un algoritmo no esté implementado, sus pruebas aparecen como **omitidas** (*skipped*) y no como fallidas, así que el build pasa. En cuanto se implementa, las pruebas se activan solas.

## Ejecutar

```bash
./mvnw -q compile exec:java                                   # menú de consola
# o con el jar:
./mvnw -q -DskipTests package
java -jar target/proyecto-mibici-1.0-SNAPSHOT.jar
```

El menú permite cargar los datos, ver estadísticas, ejecutar cada algoritmo entre dos estaciones (por id, código como `GDL-001` o parte del nombre), correr los experimentos y exportar a GeoJSON. La App corre en un hilo con pila de 512 MB para que el DFS recursivo no se desborde en el escenario A.

## Experimentos y gráficas

```bash
./mvnw -q -DskipTests package
java -cp "target/classes:target/lib/*" mx.edu.eda.proyecto.experimentos.Experimento \
     --reps 30 --calentamiento 5 --limite 2000000 --semilla 2026
python3 scripts/graficas.py
```

(En Windows usa `;` en lugar de `:` en el classpath.)

- 12 pares origen-destino (4 cortos, 4 medios y 4 largos) elegidos con semilla fija: `resultados/pares.csv`.
- Por cada par y algoritmo: 5 ejecuciones de calentamiento y 30 medidas con `System.nanoTime()`, de las que se reporta la **mediana**.
- Salidas: `resultados/busquedas.csv`, `voraces.csv`, `escenario_b.csv`, `componentes_b.csv`, las gráficas `*.png` y los mapas `*.geojson`.
- DFS, DLS e IDS tienen un límite configurable de nodos expandidos (`--limite`); si lo rebasan, quedan como "no terminó".

### Ver los mapas (extra GeoJSON)

Abre https://geojson.io y arrastra a la página cualquier archivo `resultados/*.geojson`:
- `rutas_parN.geojson`: la ruta de cada algoritmo entre las dos estaciones del par, una por color.
- `mst_estaciones.geojson`: el trazo mínimo de ciclovía (MST) entre las 470 estaciones.
- `componentes_b.geojson`: las estaciones coloreadas por componente conexa (R = 500 m).
- `alcanzables_b_k3.geojson`: las estaciones alcanzables con 3 trayectos.

También se abren en QGIS y GitHub los muestra en su vista previa.

## Estructura

```
datos/          descargar.sh, consulta_overpass.txt, crudos/
docs/           propuesta, decisiones, heurísticas, guías de cada algoritmo, reporte, guion del video, defensa, prompts de IA
scripts/        graficas.py
resultados/     CSV, PNG y GeoJSON de los experimentos
src/main/java/mx/edu/eda/proyecto/
  modelo/       Grafo (lista de adyacencia), Nodo, Arista, Estacion, EntradaCola
  datos/        CargadorOSM, CargadorMiBici, ConstructorEscenarios, Escenario, Haversine
  busqueda/     AlgoritmoBusqueda, BusquedaBase, ResultadoBusqueda, EstadoDLS, BFS, DFS, DLS, IDS, AEstrella
  heuristicas/  Heuristica, HeuristicaCero, HeuristicaHaversine, HeuristicaALT
  voraces/      UnionFind, Kruskal, Prim, ResultadoArbol
  experimentos/ Experimento, Cronometro, ExportadorCSV, ExportadorGeoJSON
  App.java      menú de consola
src/test/java/  pruebas JUnit 5
```

En `src/main` sólo se usan `ArrayList`, `HashMap`, `ArrayDeque` y `PriorityQueue` (más arreglos), y Jackson para leer el JSON. No se usa ninguna biblioteca de grafos.

## Equipo y reparto

| Integrante | Búsqueda no informada | Voraz | A* | Revisión |
|---|---|---|---|---|
| **A: Javier Reynoso** | BFS, DLS | Kruskal + UnionFind | `AEstrella` | código de B |
| **B: Aldo Ricoy** | DFS (recursivo e iterativo), IDS | Prim | `Heuristica`, `HeuristicaHaversine`, `HeuristicaALT` (con su Dijkstra) | código de A |

Cada algoritmo tiene su guía en `docs/guia_*.md`, con la explicación, un trazo a mano sobre un grafo de 6 nodos, los errores típicos y la complejidad.

## Documentos

- [Propuesta](docs/propuesta.md) · [Decisiones](docs/decisiones.md) · [Heurísticas y admisibilidad](docs/heuristicas.md)
- [Reporte técnico (borrador)](docs/reporte.md) · [Guion del video](docs/guion_video.md) · [Preparación de la defensa](docs/defensa.md)
- Guías: [BFS](docs/guia_bfs.md) · [DFS](docs/guia_dfs.md) · [DLS](docs/guia_dls.md) · [IDS](docs/guia_ids.md) · [A*](docs/guia_aestrella.md) · [Kruskal](docs/guia_kruskal.md) · [Prim](docs/guia_prim.md)

## Uso de IA

Como permite el PDF del proyecto, usamos un asistente de IA (Claude Code) para investigar las fuentes de datos, consultar conceptos, generar la infraestructura (modelo, cargadores, experimentos, menú, pruebas y scripts) y redactar los documentos. Por regla del equipo, **la IA no escribió el cuerpo de los siete algoritmos ni el Dijkstra de ALT**: dejó las firmas, el pseudocódigo y las guías, y el código lo escribimos nosotros. Podemos defenderlo sin ayuda.

La lista completa de prompts, con su fecha y lo que se hizo, está en **[docs/prompts_ia.md](docs/prompts_ia.md)**.

## Referencias

- Russell, S. y Norvig, P. *Inteligencia Artificial: un enfoque moderno*, cap. 3 (búsqueda no informada e informada).
- Cormen, T. H., Leiserson, C. E., Rivest, R. L. y Stein, C. *Introduction to Algorithms*, caps. 20–23 (BFS, DFS, conjuntos disjuntos, MST).
- Goldberg, A. V. y Harrelson, C. (2005). *Computing the Shortest Path: A\* Search Meets Graph Theory.* SODA.
- OpenStreetMap: https://www.openstreetmap.org/copyright · Overpass API: https://wiki.openstreetmap.org/wiki/Overpass_API
- MiBici, datos abiertos: https://www.mibici.net/es/datos-abiertos/
