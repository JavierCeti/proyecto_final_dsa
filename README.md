# Red de ciclovías MiBici: búsqueda y algoritmos voraces en Java

Proyecto en equipo de **Estructuras de Datos y Algoritmia**, problemática #2: *Red de ciclovías entre estaciones de bicicleta compartida*.

Modelamos como grafos la red vial del Centro de Guadalajara, tomada de **OpenStreetMap**, y las **470 estaciones de MiBici**. Sobre ellos implementamos en Java 17, sin bibliotecas de grafos, siete algoritmos: **BFS, DFS, profundidad limitada (DLS), profundidad iterativa (IDS), A\*, Kruskal y Prim**. Después los comparamos con experimentos sobre datos reales.

📄 **Reporte técnico:** [docs/reporte.pdf](docs/reporte.pdf) ([versión Markdown](docs/reporte.md))

<p align="center">
  <img src="resultados/mapa_rutas_par9.png" width="48%" alt="Rutas de cada algoritmo entre dos estaciones">
  <img src="resultados/mapa_mst.png" width="48%" alt="Trazo mínimo de ciclovía entre las 470 estaciones">
</p>

---

## Contenido

- [Preguntas que responde](#preguntas-que-responde)
- [Resultados principales](#resultados-principales)
- [Inicio rápido](#inicio-rápido)
- [Datos](#datos)
- [Modelado](#modelado)
- [Uso de la aplicación](#uso-de-la-aplicación)
- [Experimentos y gráficas](#experimentos-y-gráficas)
- [Ver los mapas (GeoJSON)](#ver-los-mapas-geojson)
- [Pruebas](#pruebas)
- [Estructura del código](#estructura-del-código)
- [Equipo y reparto](#equipo-y-reparto)
- [Documentación](#documentación)
- [Uso de IA](#uso-de-ia)
- [Referencias](#referencias)

## Preguntas que responde

| Pregunta | Algoritmo | Escenario |
|---|---|---|
| ¿Qué estaciones alcanzo con a lo sumo *k* trayectos de ≤ 500 m? | BFS por niveles | B |
| ¿Cuántas componentes desconectadas tiene la red de estaciones y cuáles son? | DFS recursivo e iterativo | B |
| ¿Hay ruta entre dos estaciones con a lo sumo *L* segmentos? (SOLUCIÓN, FALLO o CORTE) | DLS | A |
| ¿Cuál es la ruta con menos segmentos de calle? | BFS e IDS | A |
| ¿Cuál es la ruta más corta en metros? | A\* con h = 0, haversine y ALT | A |
| ¿Cuál es el trazo de ciclovía de longitud mínima que conecta todas las estaciones? | Kruskal y Prim | C |

## Resultados principales

Se midieron 12 pares de estaciones (4 cortos, 4 medios y 4 largos) con 30 repeticiones cada uno; se reporta la mediana. Los detalles están en el [reporte](docs/reporte.pdf).

| Algoritmo (escenario A) | Nodos expandidos | Frontera máx. | Tiempo | Largo / óptimo |
|---|---:|---:|---:|---:|
| BFS | 1,164 | 126 | 0.108 ms | 1.17 |
| DFS iterativo | 1,685 | 648 | 0.132 ms | 14.37 |
| DFS recursivo | 1,498 | 588 | 0.105 ms | 14.40 |
| DLS (L = d) | 4,058 | 23 | 0.173 ms | 1.17 |
| IDS | 21,124 | 23 | 1.091 ms | 1.17 |
| A\* h = 0 (Dijkstra) | 1,226 | 96 | 0.356 ms | **1.00** |
| A\* haversine | 161 | 52 | 0.082 ms | **1.00** |
| A\* ALT (8 landmarks) | **62** | 54 | **0.039 ms** | **1.00** |

- **A\*:** las tres heurísticas dan siempre la ruta óptima. Sumando los 12 pares, **haversine expande 4.6× menos nodos que Dijkstra y ALT 15.6× menos**. El precálculo de ALT (31 ms) se paga tras unas 100 consultas.
- **BFS contra A\*:** BFS minimiza segmentos (22 contra 35), pero sus rutas son una mediana de **17 % más largas** en metros.
- **IDS contra BFS:** misma profundidad, pero IDS genera **22× más nodos** (de 7.5× a 134×; crece con *d*). En una cuadrícula de calles los nodos a ≤ L pasos crecen como L², no como b^L. A cambio, la frontera de IDS es 23 contra 126.
- **DLS:** con L = d da SOLUCIÓN en 12 de 12 pares; con L = d − 1 da CORTE en 12 de 12.
- **Red de estaciones (R = 500 m):** **6 componentes** (409, 48, 9, 2, 1 y 1 estaciones). Desde GDL-001 se alcanzan 7, 20, 41, 66 … 195 estaciones con k = 1 … 8 trayectos.
- **Trazo mínimo de ciclovía:** **126.6 km** para las 470 estaciones. Kruskal y Prim dan el mismo peso; **Prim es 6.6× más rápido** en el grafo completo (5.3 ms contra 34.9 ms).

<p align="center">
  <img src="resultados/heuristicas_a_estrella.png" width="70%" alt="A*: nodos expandidos por heurística">
</p>
<p align="center">
  <img src="resultados/ids_por_iteracion.png" width="48%" alt="IDS: nodos generados por iteración">
  <img src="resultados/kruskal_vs_prim.png" width="48%" alt="Kruskal contra Prim">
</p>

## Inicio rápido

Requisitos: **JDK 17 o superior** (`JAVA_HOME` debe apuntar a un JDK, no a un JRE: verifícalo con `javac -version`). No hace falta instalar Maven, porque el repositorio trae Maven Wrapper.

```bash
git clone https://github.com/JavierCeti/proyecto_final_dsa.git
cd proyecto_final_dsa
./mvnw clean verify                 # compila y corre las 61 pruebas (Windows: mvnw.cmd clean verify)
./mvnw -q compile exec:java         # abre el menú de consola
```

O con el jar:

```bash
./mvnw -q -DskipTests package
java -jar target/proyecto-mibici-1.0-SNAPSHOT.jar
```

Los datos crudos ya vienen en `datos/crudos/`, así que no hace falta descargar nada para compilar ni ejecutar.

## Datos

| Fuente | Archivo | Descarga | Contenido |
|---|---|---|---|
| [MiBici, datos abiertos](https://www.mibici.net/es/datos-abiertos/) | `datos/crudos/nomenclatura_2026_10.csv` | 2026-12-11 | 470 estaciones; columnas `id, name, latitude, longitude, dpcapacity` (latin1) |
| [OpenStreetMap](https://www.openstreetmap.org/copyright) (© colaboradores, licencia ODbL) vía Overpass API | `datos/crudos/red_vial_centro_gdl.json` | 2026-12-11 (snapshot OSM 2026-12-12T01:17Z) | 1,096 vías y 4,368 nodos del Centro de Guadalajara |

Para volver a descargarlos:

```bash
./datos/descargar.sh
```

La consulta Overpass está en [`datos/consulta_overpass.txt`](datos/consulta_overpass.txt), con un bbox literal (20.667, −103.358, 20.683, −103.338). Excluye las autopistas, las vías en construcción o propuestas, los elementos que no son vías y las `footway` con `bicycle=no`.

> **Nota:** overpass-api.de bloqueó la IP desde la que se trabajó ("permanently banned"), así que el script usa por defecto la instancia pública de VK Maps, que sirve los mismos datos de OSM. Para usar otra instancia:
> `OVERPASS_URL=https://overpass-api.de/api/interpreter ./datos/descargar.sh`.
> Como OSM cambia a diario, una descarga nueva puede variar un poco el número de nodos.

## Modelado

| Escenario | Nodos | Aristas | Peso |
|---|---|---|---|
| **A. Red vial** (principal) | **4,332** nodos OSM: la componente conexa mayor; se descartaron 36 | **5,435** segmentos de calle, no dirigidos | metros (haversine) |
| **B. Red de estaciones** | 470 estaciones | 1,415: pares a ≤ **R = 500 m** | metros |
| **C. Grafo completo** | 470 estaciones (y submuestras de 100 y 200) | 110,215: todas contra todas | metros |

- El grafo es **no dirigido**: en contrasentido el ciclista puede bajarse y caminar con la bici. Además, ALT necesita simetría.
- Las 47 estaciones dentro del bbox se **anclan** al nodo vial más cercano, así las rutas van de estación a estación.
- Con **R = 500 m** quedan 6 componentes; con R ≥ 700 m todo queda conectado y DFS no tendría nada que encontrar.
- Se cumplen los mínimos del PDF: A tiene ≥ 1,000 nodos y ≥ 2,000 aristas, y C ≥ 100 nodos. El cargador lanza una excepción si no.

Todas las decisiones, con su justificación, están en [docs/decisiones.md](docs/decisiones.md).

## Uso de la aplicación

```
=== Red de ciclovías MiBici ===
 1. Cargar datos
 2. Mostrar estadísticas
 3. BFS: ruta con menos segmentos entre dos estaciones (A)
 4. BFS: estaciones alcanzables con k trayectos (B)
 5. DFS: componentes de la red de estaciones (B)
 6. DFS: una ruta entre dos estaciones (A)
 7. DLS: ¿hay ruta con a lo sumo L segmentos? (A)
 8. IDS: ruta con menos segmentos, nodos por iteración (A)
 9. A*: ruta más corta en metros, comparando heurísticas (A)
10. Kruskal y Prim: ciclovía mínima entre todas las estaciones (C)
11. Correr experimentos completos
12. Exportar a GeoJSON lo último calculado
 0. Salir
```

Las estaciones se eligen por **id** (`57`), por **código** (`GDL-055`) o por **parte del nombre** (`degollado`); se ignoran mayúsculas y acentos. Si dejas el campo vacío, se muestra la lista. La App corre en un hilo con pila de 512 MB, para que el DFS recursivo no se desborde en la red vial.

Ejemplo (opción 9, A\* entre GDL-025 y GDL-076):

```
A*-cero:      costo 1465,4 m, 37 aristas, expandidos 2289, generados 2741, frontera máx 125
A*-haversine: costo 1465,4 m, 37 aristas, expandidos 430,  generados 604,  frontera máx 88
A*-ALT-8:     costo 1465,4 m, 37 aristas, expandidos 101,  generados 174,  frontera máx 69
```

## Experimentos y gráficas

```bash
./mvnw -q -DskipTests package
java -cp "target/classes:target/lib/*" mx.edu.eda.proyecto.experimentos.Experimento \
     --reps 30 --calentamiento 5 --limite 2000000 --semilla 2026
pip install matplotlib            # una sola vez
python3 scripts/graficas.py       # gráficas de barras y líneas
python3 scripts/mapas.py          # mapas PNG de rutas, componentes y MST
```

En Windows, usa `;` en lugar de `:` en el classpath. Tarda menos de un minuto.

| Opción | Por defecto | Significado |
|---|---|---|
| `--reps` | 30 | repeticiones medidas por par y algoritmo (se reporta la mediana) |
| `--calentamiento` | 5 | ejecuciones previas sin medir, para el JIT |
| `--limite` | 2,000,000 | máximo de nodos expandidos para DFS, DLS e IDS; si se rebasa, se registra "no terminó" |
| `--semilla` | 2026 | semilla de los pares y de las submuestras de C |
| `--pares` | 4 | pares por rango de distancia (corta, media y larga) |
| `--landmarks` | 8 | landmarks de ALT |

Salidas en [`resultados/`](resultados/):

| Archivo | Contenido |
|---|---|
| `pares.csv` | los 12 pares origen-destino |
| `busquedas.csv` | por par y algoritmo: estado, costo, aristas, nodos expandidos y generados, frontera, tiempo (mediana, mínimo y máximo), generados por iteración de IDS |
| `escenario_b.csv`, `componentes_b.csv` | BFS con *k* trayectos y componentes con DFS |
| `voraces.csv` | Kruskal contra Prim con n = 100, 200 y 470 |
| `*.png` | gráficas y mapas |
| `*.geojson` | rutas, MST, componentes y alcanzables |

## Ver los mapas (GeoJSON)

Extra del PDF. Abre **https://geojson.io** y arrastra a la página cualquier `resultados/*.geojson` (o usa *Open → File*). También se abren en QGIS, y GitHub los muestra con vista de mapa.

| Archivo | Qué muestra |
|---|---|
| `rutas_par1.geojson`, `rutas_par5.geojson`, `rutas_par9.geojson` | la ruta de cada algoritmo entre las dos estaciones del par, una por color (un par corto, uno medio y uno largo) |
| `mst_estaciones.geojson` | trazo mínimo de ciclovía entre las 470 estaciones |
| `componentes_b.geojson` | estaciones coloreadas por componente conexa (R = 500 m) |
| `alcanzables_b_k3.geojson` | estaciones alcanzables desde GDL-001 con 3 trayectos |

Al hacer clic en una línea o un punto, geojson.io muestra sus propiedades: algoritmo, costo, aristas, nodos expandidos y nombre de la estación.

<p align="center">
  <img src="resultados/mapa_componentes_b.png" width="55%" alt="Componentes de la red de estaciones con R = 500 m">
</p>

## Pruebas

```bash
./mvnw test
```

Hay **61 pruebas JUnit 5** con grafos pequeños de resultado conocido, y todas pasan.

| Clase | Qué cubre |
|---|---|
| `BusquedaNoInformadaTest` (25) | BFS, DFS (las dos versiones), DLS e IDS: caminos, origen = destino, grafo desconectado, nodo inexistente, grafo de un nodo, límite 0, SOLUCIÓN, FALLO y CORTE, estados repetidos en DLS, IDS igual a BFS, límite de expansiones |
| `AEstrellaTest` (10) | A\* contra el Dijkstra de JGraphT (también en la red vial real), **admisibilidad y consistencia** de haversine y ALT en todos los nodos, el Dijkstra de ALT, landmarks periféricos |
| `VoracesTest` (10) | UnionFind, Kruskal y Prim: **empates de peso**, bosque en grafo desconectado, un nodo, Prim = Kruskal = JGraphT en 30 grafos aleatorios y en el escenario C (n = 100, 200 y 470) |
| `DatosRealesTest` (7) | lectura del CSV latin1 con comillas, tamaños mínimos de los escenarios y excepción si no se cumplen |
| `GrafoTest` (5), `ExperimentosTest` (4) | modelo, haversine, mediana, CSV, GeoJSON y pares reproducibles |

JGraphT se usa **sólo en `src/test`** para validar. En `src/main` sólo se usan `ArrayList`, `HashMap`, `ArrayDeque`, `PriorityQueue` y arreglos, más Jackson para leer el JSON.

Documentación de la API: `./mvnw javadoc:javadoc` (genera `target/reports/apidocs/index.html`).

## Estructura del código

```
pom.xml                      Maven: Java 17, JUnit 5, Jackson; JGraphT sólo en pruebas
mvnw, mvnw.cmd, .mvn/        Maven Wrapper
datos/                       descargar.sh, consulta_overpass.txt, crudos/
docs/                        reporte, propuesta, decisiones, heurísticas, guías, video, defensa, prompts de IA
scripts/                     graficas.py, mapas.py
resultados/                  CSV, PNG y GeoJSON de los experimentos
src/main/java/mx/edu/eda/proyecto/
  modelo/                    Grafo (lista de adyacencia), Nodo, Arista, Estacion, EntradaCola
  datos/                     CargadorOSM, CargadorMiBici, ConstructorEscenarios, Escenario, Haversine
  busqueda/                  AlgoritmoBusqueda, BusquedaBase, ResultadoBusqueda, EstadoDLS,
                             BFS, DFS, DLS, IDS, AEstrella
  heuristicas/               Heuristica, HeuristicaCero, HeuristicaHaversine, HeuristicaALT
  voraces/                   UnionFind, Kruskal, Prim, ResultadoArbol
  experimentos/              Experimento, Cronometro, ExportadorCSV, ExportadorGeoJSON
  App.java                   menú de consola
src/test/java/mx/edu/eda/proyecto/   pruebas JUnit 5
```

Cada búsqueda devuelve un `ResultadoBusqueda` con el camino, costo, número de aristas, nodos expandidos y generados, frontera máxima, tiempo en ns, estado (DLS e IDS) y generados por iteración (IDS).

## Equipo y reparto

| Integrante | Búsqueda no informada | Voraz | A\* | Revisión |
|---|---|---|---|---|
| **A: Javier Reynoso** | BFS, DLS | Kruskal + UnionFind | `AEstrella` | código de B |
| **B: Aldo Ricoy** | DFS (recursivo e iterativo), IDS | Prim | `Heuristica`, `HeuristicaHaversine`, `HeuristicaALT` (con su Dijkstra) | código de A |

## Documentación

| Documento | Para qué |
|---|---|
| [Reporte técnico (PDF)](docs/reporte.pdf) · [Markdown](docs/reporte.md) | problemática, datos, complejidad, heurísticas, resultados y recomendaciones |
| [Propuesta](docs/propuesta.md) | entregable 1 |
| [Decisiones](docs/decisiones.md) | cada decisión y cambio respecto al plan, con su motivo |
| [Heurísticas y admisibilidad](docs/heuristicas.md) | demostraciones para haversine y ALT |
| Guías: [BFS](docs/guia_bfs.md) · [DFS](docs/guia_dfs.md) · [DLS](docs/guia_dls.md) · [IDS](docs/guia_ids.md) · [A\*](docs/guia_aestrella.md) · [Kruskal](docs/guia_kruskal.md) · [Prim](docs/guia_prim.md) | explicación, trazo a mano en un grafo de 6 nodos, errores típicos y complejidad |
| [Guion del video](docs/guion_video.md) | demostración de 5 minutos |
| [Defensa](docs/defensa.md) | 20 preguntas probables con su respuesta |
| [Prompts de IA](docs/prompts_ia.md) | lista de prompts utilizados |

Para regenerar el PDF del reporte: `cd docs && pandoc reporte.md -o reporte.pdf --pdf-engine=xelatex -V mainfont="DejaVu Serif" -V geometry:margin=1.9cm`.

## Uso de IA

Como permite el PDF del proyecto, usamos un asistente de IA (**Claude Code**). Primero lo usamos para investigar y descargar las fuentes de datos, generar la infraestructura (modelo, cargadores, experimentos, menú, pruebas y scripts) y escribir guías por algoritmo con trazos a mano. Después, a petición del equipo, también **implementó los siete algoritmos**, corrió los experimentos y redactó el reporte y este README. Revisamos el código y nos preparamos para defenderlo con las guías y [docs/defensa.md](docs/defensa.md).

La lista completa de prompts, con su fecha y un resumen de lo que se hizo, está en **[docs/prompts_ia.md](docs/prompts_ia.md)**.

## Referencias

- Russell, S. y Norvig, P. *Inteligencia Artificial: un enfoque moderno*, cap. 3.
- Cormen, T. H., Leiserson, C. E., Rivest, R. L. y Stein, C. *Introduction to Algorithms*, caps. 21–24.
- Hart, P., Nilsson, N. y Raphael, B. (1968). A Formal Basis for the Heuristic Determination of Minimum Cost Paths.
- Goldberg, A. V. y Harrelson, C. (2005). Computing the Shortest Path: A\* Search Meets Graph Theory. SODA.
- © Colaboradores de OpenStreetMap, datos bajo ODbL · MiBici, datos abiertos.
