Eres mi asistente de desarrollo para un proyecto escolar en equipo (2 integrantes) de Estructuras de Datos y Algoritmia. Trabaja en la carpeta actual. **Investiga por tu cuenta** todo lo que necesites (URLs vigentes de los datos, formato de los archivos, APIs, buenas prácticas de medición en Java) usando búsqueda web y descargas, y verifica cada dato antes de usarlo. No inventes datos, enlaces ni columnas: si algo no existe o cambió, búscalo y adapta el plan, y dime qué cambiaste.

La especificación completa está en `Proyecto en equipo Búsqueda y algoritmos voraces en Java.pdf`, en esta carpeta. **Léela primero.** Si este prompt y el PDF se contradicen, manda el PDF.

# 1. Decisiones ya tomadas

**Problemática:** #2, "Red de ciclovías entre estaciones de bicicleta compartida", con **MiBici (Guadalajara)**.

**Fuentes de datos reales** (cítalas en el README y en el reporte con su fecha de descarga):
1. **Estaciones MiBici:** el archivo de nomenclatura de estaciones del portal de datos abiertos, `https://www.mibici.net/es/datos-abiertos/`. Normalmente se llama `nomenclatura_AAAA_MM.csv`, viene en codificación latin1 y trae id, nombre y coordenadas. Busca la versión más reciente y confirma sus columnas reales. Hay unas 300 a 360 estaciones.
2. **Red vial:** OpenStreetMap a través de la Overpass API (`https://overpass-api.de/api/interpreter`). Descarga `way["highway"]` transitable en bicicleta (excluye `motorway`, `motorway_link`, `footway` si tiene `bicycle=no`, `construction` y `proposed`), con `out body; >; out skel qt;` en JSON, dentro de un bbox literal (Overpass no entiende `{{bbox}}`). Si Overpass falla, busca otra opción, como un extracto de BBBike o de Geofabrik recortado con osmium, y documenta la que uses.
3. Guarda los archivos crudos en `datos/crudos/` y la consulta Overpass en `datos/consulta_overpass.txt`, y escribe un script `datos/descargar.sh` que los vuelva a descargar.

**Modelado:**

| Escenario | Nodos | Aristas | Peso |
|---|---|---|---|
| **A. Red vial (escenario principal)** | Nodos OSM de la red vial dentro del bbox | Segmento de una `way` entre dos nodos consecutivos (no dirigido; ignora `oneway`, porque la bici puede ir a pie en contrasentido; justifícalo) | Longitud en metros (haversine entre los extremos) |
| **B. Red de estaciones** | Estaciones MiBici | Dos estaciones se unen si su distancia haversine es ≤ R metros, un "trayecto" | Distancia en metros |
| **C. Grafo completo de estaciones (Kruskal/Prim)** | Estaciones MiBici (≥ 100) | Todas contra todas | Distancia haversine en metros |

- **Tamaño del escenario A:** al menos 1,000 nodos y 2,000 aristas, como pide el PDF. Ajusta el bbox, empezando por el centro de Guadalajara, para que queden **entre 2,000 y 6,000 nodos**. Con más nodos, IDS y DFS se vuelven impracticables en los experimentos. Quédate con la componente conexa mayor e informa cuántos nodos se descartaron. Recortar está permitido; inventar no.
- Cada estación se **ancla** al nodo vial más cercano. Así los pares origen-destino son "de estación a estación".
- Para el escenario B, elige **R** (p. ej. 500–800 m) de modo que el grafo tenga varias componentes, así DFS tiene componentes desconectadas que encontrar. Justifica el valor.

**Uso de cada algoritmo (según el PDF, problemática #2):**

| Algoritmo | Pregunta que responde |
|---|---|
| BFS | ¿Qué estaciones son alcanzables con a lo sumo k trayectos desde una estación? (escenario B). También, el camino con menos segmentos entre dos estaciones (escenario A) |
| DFS (recursivo e iterativo) | ¿Cuántas componentes desconectadas tiene la red de estaciones y cuáles son? (escenario B) |
| Profundidad limitada (DLS) | ¿Hay ruta entre dos estaciones con a lo sumo L segmentos? (escenario A), distinguiendo SOLUCIÓN, FALLO y CORTE |
| Profundidad iterativa (IDS) | El mismo problema que BFS, comparando los nodos generados por iteración (escenario A) |
| A* | La ruta más corta en metros entre dos estaciones sobre la red vial (escenario A) |
| Kruskal y Prim | El trazo de ciclovía de longitud mínima que conecta todas las estaciones (escenario C) |

**Heurísticas de A*** (las dos se implementan y se comparan; h = 0, que equivale a Dijkstra, sirve de línea base):
1. **Haversine** al destino. Es admisible porque cada arista mide la longitud geodésica de su segmento, así que ningún camino es más corto que la distancia geodésica en línea recta (desigualdad del triángulo).
2. **ALT (landmarks):** elige de 4 a 8 nodos referencia en la periferia y precalcula sus distancias con un Dijkstra propio. La heurística es h(n) = máx_L |d(L,t) − d(L,n)|. Es admisible y consistente por la desigualdad del triángulo en un grafo no dirigido. Compara su número de nodos expandidos contra haversine.

Escribe la demostración de admisibilidad en el Javadoc de cada heurística y en `docs/heuristicas.md`.

**Equipo:** Integrante A y Integrante B. Si no sabes los nombres, pregúntamelos una sola vez al principio. Reparto: **A** hace BFS, DLS y Kruskal (con UnionFind); **B** hace DFS (las dos versiones), IDS y Prim. A* y las heurísticas se reparten (A: AEstrella; B: Heuristica, Haversine y ALT). Cada uno revisa el código del otro.

**Tecnología:** Java 17+, **Maven**, JUnit 5, Jackson para leer JSON y lectura manual (o Apache Commons CSV) para el CSV. **Prohibido** usar JGraphT, Guava Graph u otras bibliotecas de grafos en `src/main`; sólo se permiten en `src/test` para validar resultados. En `src/main` las únicas colecciones permitidas son `ArrayList`, `HashMap`, `ArrayDeque` y `PriorityQueue` (y tipos básicos y arreglos).

# 2. Regla de integridad académica (obligatoria)

El PDF permite usar IA para consultar conceptos y depurar, pero **los siete algoritmos deben ser nuestros y debemos poder defenderlos sin ayuda**. Por eso:
- En `busqueda/` (BFS, DFS, DLS, IDS, AEstrella), `voraces/` (UnionFind, Kruskal, Prim) y el Dijkstra de ALT, **no escribas el cuerpo de los métodos**. Deja la clase con sus firmas, su Javadoc, el pseudocódigo en comentarios y `throw new UnsupportedOperationException("TODO: <integrante>")`. Escribe también un archivo `docs/guia_<algoritmo>.md` con la explicación, un trazo a mano sobre un grafo de 6 nodos, los errores típicos y la complejidad.
- Escribe completo todo lo demás: modelo, cargador de datos, heurísticas como interfaz y esqueleto (la fórmula de haversine sí puedes darla), experimentos, `App`, pruebas, scripts, README y documentos.
- Cuando te digamos "revisa X", revisa nuestra implementación, corre las pruebas y señala los errores explicando la causa, sin reescribirla entera.
- Mantén `docs/prompts_ia.md` con **cada prompt que te demos**, con fecha y un resumen de lo que hiciste. El PDF pide esa lista; enlázala desde el README.

# 3. Estructura obligatoria

```
pom.xml
README.md
datos/                      descargar.sh, consulta_overpass.txt, crudos/ (en .gitignore si pesa > 20 MB; el script los regenera)
docs/                       propuesta.md, heuristicas.md, guia_*.md, reporte.md, guion_video.md, defensa.md, prompts_ia.md
scripts/graficas.py         genera las gráficas desde resultados/*.csv (matplotlib)
resultados/                 CSV y PNG de los experimentos
src/main/java/mx/edu/eda/proyecto/
  modelo/        Grafo (lista de adyacencia), Nodo (id, lat, lon), Arista (origen, destino, peso)
  datos/         CargadorOSM, CargadorMiBici, ConstructorEscenarios (A, B, C), Haversine
  busqueda/      AlgoritmoBusqueda, ResultadoBusqueda, EstadoDLS {SOLUCION, FALLO, CORTE}, BFS, DFS, DLS, IDS, AEstrella
  heuristicas/   Heuristica, HeuristicaCero, HeuristicaHaversine, HeuristicaALT
  voraces/       UnionFind, Kruskal, Prim, ResultadoArbol
  experimentos/  Experimento, Cronometro, ExportadorCSV, ExportadorGeoJSON
  App.java       Menú de consola
src/test/java/mx/edu/eda/proyecto/   Pruebas JUnit 5
```

`ResultadoBusqueda` incluye: `List<Integer> camino`, `double costo`, `int numAristas`, `long nodosExpandidos`, `long nodosGenerados`, `int fronteraMaxima`, `long tiempoNs`, `EstadoDLS estado` (sólo DLS/IDS) y `List<Long> generadosPorIteracion` (sólo IDS).

Requisitos mínimos de cada algoritmo, tal como los pide el PDF:
- **BFS:** reconstruye el camino con un arreglo de padres y devuelve el número de aristas.
- **DFS:** versión recursiva y versión iterativa con pila (`ArrayDeque`), ambas con control de estados repetidos. La recursiva puede desbordar la pila: ejecútala con `-Xss` grande o sólo en el escenario B, y documéntalo.
- **DLS:** distingue SOLUCIÓN, FALLO y CORTE.
- **IDS:** se construye sobre DLS y registra los nodos generados en cada iteración.
- **A*:** lista abierta con `PriorityQueue` y lista cerrada.
- **Kruskal:** UnionFind propio con unión por rango y compresión de caminos.
- **Prim:** montículo con clave y padre por vértice. Se verifica que su peso total sea igual al de Kruskal.

# 4. Plan de trabajo

Trabaja por fases. Al cerrar cada fase: compila, corre `mvn -q clean verify`, muéstrame la salida real, haz commit (te digo abajo cómo) y dame un resumen corto. Luego **continúa con la siguiente fase sin esperar**, salvo que algo bloquee o haga falta una decisión nuestra.

**Fase 0. Investigación y propuesta**
1. Verifica las URLs y descarga los datos (MiBici y Overpass). Anota la fecha de descarga.
2. Escribe `docs/propuesta.md`, de 1 a 2 páginas: problemática, fuentes con enlace, modelado de nodos, aristas y pesos, 4 o 5 preguntas que responderá el proyecto, y reparto del trabajo.

**Fase 1. Proyecto y datos**
- `pom.xml` (Java 17, JUnit 5, Jackson, surefire), `.gitignore`, `git init` si hace falta y README inicial.
- `modelo/` y `datos/` completos y con Javadoc. Al cargar, imprime el número de nodos y aristas de cada escenario y **lanza una excepción si A tiene menos de 1,000 nodos o 2,000 aristas, o si C tiene menos de 100 nodos**.
- `App` con un menú: cargar datos, mostrar estadísticas, ejecutar cada algoritmo sobre dos estaciones elegidas por id o nombre, correr experimentos y exportar GeoJSON.

**Fase 2. Avance 1: búsqueda no informada**
- Esqueletos y guías de BFS, DFS, DLS e IDS (ver la regla de la sección 2).
- Pruebas JUnit de estos algoritmos, que fallarán hasta que los implementemos. Úsalas como especificación.

**Fase 3. Avance 2: A* y voraces**
- Interfaz `Heuristica`, `HeuristicaCero`, `HeuristicaHaversine` y esqueleto de `HeuristicaALT`, con `docs/heuristicas.md`.
- Esqueletos y guías de AEstrella, UnionFind, Kruskal y Prim.
- Prueba de que el peso de Prim es igual al de Kruskal, con tolerancia 1e-6, en el escenario C y en grafos pequeños.

**Fase 4. Experimentos** (déjalo listo para correr en cuanto los algoritmos estén implementados)
- Elige **10 o más pares origen-destino** de estaciones con una semilla fija, en tres rangos de distancia (corta, media y larga), y guárdalos en `resultados/pares.csv`.
- Por cada par y algoritmo: **calentamiento** de la JVM y **30 repeticiones**. Mide el tiempo con `System.nanoTime()` y reporta la **mediana**. Mide la memoria como frontera máxima y nodos almacenados, y además el `Runtime` usado antes y después, aclarando que es aproximado.
- Para DFS, DLS e IDS en el escenario A, pon un límite configurable de nodos expandidos o de tiempo y regístralo como "no terminó" en lugar de colgarte. Explícalo en el reporte.
- Comparaciones: las dos heurísticas de A* (más h = 0) y Kruskal contra Prim en tiempo, sobre el mismo grafo C. Repite Kruskal/Prim con n = 100, 200 y todas las estaciones para ver la tendencia.
- Exporta `resultados/busquedas.csv` y `resultados/voraces.csv`. `scripts/graficas.py` genera las gráficas de nodos expandidos, frontera máxima, tiempo y costo por algoritmo, y la de Kruskal contra Prim.

**Fase 5. Calidad y entrega**
- **Al menos 15 pruebas JUnit 5** (te recomiendo unas 25) con grafos pequeños de resultado conocido. Incluye los casos borde: grafo desconectado, origen igual a destino, límite 0 en DLS, empates de peso en Kruskal y Prim, nodo inexistente, grafo de un solo nodo y heurística admisible (h ≤ costo real en todos los nodos de un grafo de prueba). Valida contra JGraphT **sólo en `src/test`**.
- Javadoc en todas las clases públicas. `mvn javadoc:javadoc` debe pasar.
- README: qué es el proyecto, requisitos, `./datos/descargar.sh`, `mvn clean verify`, cómo ejecutar (`mvn exec:java` o el jar), cómo correr los experimentos y las gráficas, fuentes con fecha, reparto del trabajo y la sección **"Uso de IA"** con enlace a `docs/prompts_ia.md`.
- `docs/reporte.md`, borrador del reporte técnico de 8 a 12 páginas: problemática, datos y modelado, algoritmos y su complejidad (O de tiempo y espacio de cada uno, con b, d, m, l, V y E), heurísticas y su admisibilidad, resultados (con tablas y gráficas), conclusiones con una recomendación (qué algoritmo usar para cada pregunta) y referencias (Russell y Norvig, Cormen et al., OSM, MiBici). Deja marcados con `[COMPLETAR CON RESULTADOS]` los números que aún no existan.
- `docs/guion_video.md`, para un video de 5 minutos como máximo.
- `docs/defensa.md`: 20 preguntas probables con su respuesta breve (trazar BFS, DLS o Prim sobre un grafo pequeño, por qué ALT es admisible, qué pasa si cambio el peso, qué cambio en vivo podría pedir el docente).
- **Extra (+5):** `ExportadorGeoJSON` escribe rutas, árboles de expansión y el MST en `resultados/*.geojson`, listos para abrir en geojson.io. Explica cómo verlos.
- Al final, recuérdanos crear la etiqueta `git tag v1.0` cuando todo esté implementado.

# 5. Commits

Haz commits pequeños con mensajes en español (`feat:`, `test:`, `docs:`, `fix:`). En cada commit, indica en el resumen **qué integrante debería hacerlo**, según el reparto, para que ambos tengan más del 30 % de los commits sustantivos y commits todas las semanas. Si no tengo configurado `git user`, pregúntame. No hagas push sin que te lo pida.

# 6. Estilo

- Todo en español: clases, métodos, variables, comentarios y documentos.
- Código claro y simple, a nivel de estudiante de cuarto semestre. Nada de streams ni lambdas complicadas en los algoritmos.
- Si un dato de la especificación es ambiguo, toma la decisión más razonable, anótala en `docs/decisiones.md` y sigue adelante.

Empieza ya por la Fase 0.
