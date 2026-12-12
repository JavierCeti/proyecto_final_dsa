# Búsqueda y algoritmos voraces sobre la red de ciclovías de MiBici (Guadalajara)

**Reporte técnico. Borrador.**
Estructuras de Datos y Algoritmia · Proyecto en equipo
**Equipo:** Javier Reynoso (Integrante A) y Aldo Ricoy (Integrante B)
**Repositorio:** https://github.com/JavierCeti/proyecto_final_dsa (etiqueta `v1.0`)

> Las marcas `[COMPLETAR CON RESULTADOS]` se sustituyen con los valores de `resultados/*.csv` después de correr `Experimento` con los algoritmos implementados por el equipo.

---

## Resumen

Modelamos como grafos la red vial del Centro de Guadalajara (OpenStreetMap, 4,332 nodos y 5,435 aristas) y las 470 estaciones del sistema de bicicleta pública MiBici. Implementamos desde cero en Java BFS, DFS (recursivo e iterativo), búsqueda en profundidad limitada (DLS), profundidad iterativa (IDS), A\* con tres heurísticas (h = 0, haversine y ALT), Kruskal con Union-Find y Prim con montículo. Comparamos los algoritmos en 12 pares origen-destino de estación a estación, con 30 repeticiones cada uno, midiendo nodos expandidos, frontera máxima, tiempo y costo del camino. **[COMPLETAR CON RESULTADOS: una o dos frases con el hallazgo principal, p. ej. "ALT expandió X veces menos nodos que Dijkstra"].**

---

## 1. Problemática

MiBici opera en Guadalajara, Zapopan y Tlaquepaque. Planteamos dos necesidades reales:

1. **Del usuario:** ir en bicicleta de una estación a otra por las calles, sea por la ruta más corta en metros o por la de menos segmentos (menos vueltas), y saber qué estaciones quedan "cerca" de otra.
2. **Del planeador urbano:** saber si la red de estaciones está conectada a distancias cortas y cuál sería el trazo de ciclovía más corto que las uniera a todas.

Cada necesidad se convierte en una pregunta sobre un grafo, y cada pregunta en uno de los siete algoritmos del curso (tabla 1).

**Tabla 1.** Preguntas del proyecto.

| # | Pregunta | Algoritmo | Escenario |
|---|---|---|---|
| P1 | ¿Qué estaciones se alcanzan con a lo sumo *k* trayectos de ≤ 500 m? | BFS | B |
| P2 | ¿Cuántas componentes desconectadas tiene la red de estaciones y cuáles son? | DFS | B |
| P3 | ¿Hay ruta entre dos estaciones con a lo sumo *L* segmentos? | DLS | A |
| P4 | ¿Cuál es la ruta con menos segmentos? ¿Cuánto trabajo repite IDS respecto a BFS? | BFS, IDS | A |
| P5 | ¿Cuál es la ruta más corta en metros, y cuánto ayuda cada heurística? | A\* | A |
| P6 | ¿Cuál es el trazo de ciclovía de longitud mínima que conecta todas las estaciones? | Kruskal, Prim | C |

---

## 2. Datos y modelado

### 2.1 Fuentes

| Fuente | Archivo | Descarga | Contenido |
|---|---|---|---|
| MiBici, datos abiertos: https://www.mibici.net/es/datos-abiertos/ | `nomenclatura_2026_10.csv` | 2026-12-11 | 470 estaciones (353 GDL, 102 ZPN y 15 TLQ). Columnas `id, name, latitude, longitude, dpcapacity`, en latin1 |
| OpenStreetMap vía Overpass API (instancia maps.mail.ru) | `red_vial_centro_gdl.json` | 2026-12-11 (snapshot 2026-12-12T01:17Z) | 1,096 *ways* y 4,368 nodos |

La consulta Overpass (`datos/consulta_overpass.txt`) descarga todas las vías `highway` del bbox (20.667, −103.358, 20.683, −103.338). Excluye las no transitables en bicicleta (`motorway`, `motorway_link`), las que no existen todavía (`construction`, `proposed`, `abandoned`), los elementos que no son vías (`platform`, `bus_stop`, `elevator`, `corridor`, `services`, `rest_area`, `raceway`) y las `footway` con `bicycle=no`. El script `datos/descargar.sh` reproduce la descarga.

Los datos **se recortaron** a una zona; **no se inventó ninguno**.

### 2.2 Escenarios

**Tabla 2.** Escenarios modelados.

| Escenario | Nodos | Aristas | Peso | Tamaño |
|---|---|---|---|---|
| A. Red vial | Nodos OSM de la componente conexa mayor | Segmento entre dos nodos consecutivos de una *way*, no dirigido | Longitud en metros (haversine) | **4,332 nodos y 5,435 aristas** (se descartaron 36 nodos de 8 componentes pequeñas) |
| B. Red de estaciones | Las 470 estaciones | Une dos estaciones a ≤ R = 500 m | metros | 470 nodos, 1,415 aristas, 6 componentes |
| C. Grafo completo | 470 estaciones (y submuestras de 100 y 200 con semilla fija) | Todas contra todas | metros | 470 nodos, 110,215 aristas |

Así se cumplen los mínimos del PDF: A tiene más de 1,000 nodos y 2,000 aristas, y C más de 100 nodos. El cargador lanza una excepción si no se cumplen.

**Decisiones de modelado.**
- **No dirigido** (se ignora `oneway`): en contrasentido el ciclista puede bajarse y caminar con la bici. Además, la simetría d(u,v) = d(v,u) es necesaria para la heurística ALT.
- **Peso = longitud.** Se usa la fórmula haversine con R = 6,371,008.8 m. Es la misma fórmula que la heurística, lo que garantiza su admisibilidad (sección 4).
- **Anclaje.** Las 47 estaciones dentro del bbox se anclan al nodo vial más cercano (a lo sumo 150 m), para que las rutas vayan "de estación a estación".
- **R = 500 m en B.** La distancia de cada estación a su vecina más cercana tiene mediana de 236 m y máximo de 586 m. Con R = 500 m quedan 6 componentes (409, 48, 9, 2, 1 y 1 estaciones); con R ≥ 700 m todo queda conectado y DFS ya no tendría componentes que encontrar.
- **Tamaño de A.** Elegimos un bbox de ~1.8 × 2.1 km para quedar entre 2,000 y 6,000 nodos. La primera prueba, de 2.2 × 2.6 km, daba 5,473 nodos, demasiado cerca del límite superior para DFS e IDS.

**Figura 1.** Mapa de componentes del escenario B (`resultados/componentes_b.geojson`, visto en geojson.io). [COMPLETAR CON RESULTADOS: captura]

### 2.3 Implementación del grafo

`Grafo` es una **lista de adyacencia** (`ArrayList<ArrayList<Arista>>`) con índices internos 0..V−1 y un `HashMap<Long,Integer>` de id externo (OSM o MiBici) a índice. Las aristas repetidas, cuando dos *ways* comparten un segmento, se detectan con un `HashMap` de pares. Ocupa O(V + E) en espacio, y recorrer los vecinos de u cuesta O(grado(u)).

---

## 3. Algoritmos y complejidad

Notación: *b* = factor de ramificación (en A, grado medio 2.51), *d* = profundidad de la solución más somera, *m* = profundidad máxima, *l* = límite de DLS, V y E = nodos y aristas, C\* = costo óptimo y ε = peso mínimo de arista.

**Tabla 3.** Complejidad teórica de lo implementado.

| Algoritmo | Estructura clave | Tiempo | Espacio | Completo | Óptimo |
|---|---|---|---|---|---|
| BFS | Cola `ArrayDeque`, `padre[]` | O(V + E); árbol O(b^d) | O(V); árbol O(b^d) | Sí | En número de aristas |
| DFS recursivo | Pila de llamadas, `visitado[]` | O(V + E); árbol O(b^m) | O(V); árbol O(m) | Sí (grafo finito, con repetidos) | No |
| DFS iterativo | Pila `ArrayDeque` | O(V + E) | O(V); árbol O(b·m) | Sí | No |
| DLS | Recursión con `mejorProfundidad[]` | O(b^l) | O(b·l) + O(V) | Sólo si d ≤ l | No |
| IDS | DLS con l = 0, 1, …, d | O(b^d) | O(b·d) | Sí | En número de aristas |
| A\* | `PriorityQueue` (abierta) y `boolean[]` (cerrada) | O((V + E) log V) peor caso | O(V) | Sí | Sí, con h admisible y consistente |
| Dijkstra (de ALT; A\* con h = 0) | `PriorityQueue` | O((V + E) log V) | O(V) | Sí | Sí |
| Union-Find | `padre[]`, `rango[]` | O(α(n)) amortizado por operación | O(n) | — | — |
| Kruskal | Ordenar + Union-Find | O(E log E) | O(V + E) | — | MST |
| Prim | `PriorityQueue` con clave y padre | O(E log V) | O(V + E) | — | MST |

Detalles, pseudocódigo y trazos a mano están en `docs/guia_*.md`. Puntos que vale la pena destacar:

- **Control de estados repetidos en DLS.** Con un `visitado[]` simple, DLS puede reportar CORTE aunque exista solución dentro del límite: un nodo visitado primero por una rama profunda queda bloqueado para una rama más corta. Usamos `mejorProfundidad[v]` y reentramos sólo si llegamos con menos profundidad (prueba `dlsNoPierdeSolucionesPorEstadosRepetidos`).
- **SOLUCIÓN, FALLO y CORTE.** Seguimos a Russell y Norvig: CORTE significa que algún nodo que no es meta quedó en profundidad *l*; FALLO, que se agotó lo alcanzable sin cortes.
- **IDS** reutiliza `DLS` en cada iteración y guarda los nodos generados por iteración.
- **A\* y Prim con `PriorityQueue`.** Como no existe "disminuir clave", usamos **borrado perezoso**: se inserta una entrada nueva y las viejas se descartan al salir. Esto no cambia la cota asintótica, porque log E ≤ 2 log V.
- **Prim reinicia** desde cada vértice no visitado para producir el bosque mínimo cuando el grafo es desconectado, igual que Kruskal.

---

## 4. Heurísticas y admisibilidad

La demostración completa está en `docs/heuristicas.md` y en el Javadoc de cada clase. En resumen:

1. **h = 0** (línea base; A\* se vuelve Dijkstra). Es trivialmente admisible.
2. **Haversine al destino.** Los pesos de las aristas son distancias haversine, y la distancia de gran círculo cumple la desigualdad del triángulo. Por eso cualquier camino de *n* a *t* mide al menos hav(n, t), y **h(n) ≤ h\*(n)**. También es consistente: h(u) ≤ w(u,v) + h(v).
3. **ALT con 8 landmarks** periféricos: h(n) = máx_L |d(L,t) − d(L,n)|. En un grafo no dirigido, la desigualdad del triángulo da d(L,t) − d(L,n) ≤ d(n,t) y d(L,n) − d(L,t) ≤ d(n,t); cada término es una cota inferior de h\*(n), y su máximo también. Es consistente por la desigualdad del triángulo inversa.

Ambas se verificaron también **empíricamente**: una prueba JUnit comprueba h(n) ≤ costo real para todos los nodos de un grafo de prueba, y h(u) ≤ w(u,v) + h(v) en todas sus aristas.

**Costo de ALT:** precálculo de 8 Dijkstras = **[COMPLETAR CON RESULTADOS] ms** (lo imprime `Experimento`), más 8 × 4,332 números `double` (≈ 277 KB).

---

## 5. Metodología experimental

- **Pares:** 12 pares de estaciones del escenario A (`resultados/pares.csv`), elegidos con la semilla 2026: 4 en cada tercil de distancia en línea recta. Corta: 399–667 m; media: 834–986 m; larga: 1,177–1,541 m.
- **Algoritmos por par:** BFS, DFS iterativo, DFS recursivo, DLS con L = d (la profundidad que da BFS) y con L = d − 1, IDS (profundidad máxima 3d), y A\* con h = 0, haversine y ALT-8.
- **Medición de tiempo:** 5 ejecuciones de calentamiento (para que el compilador JIT optimice), luego 30 repeticiones medidas con `System.nanoTime()`. Se reporta la **mediana**, robusta ante pausas del recolector de basura.
- **Memoria:** se reporta la **frontera máxima** y los **nodos generados**, que son medidas exactas e independientes de la JVM. Además se reporta la diferencia de `Runtime` usado antes y después de una corrida (tras `System.gc()`), que es **aproximada**: el GC puede correr en medio y otros hilos asignan memoria.
- **Límite:** DFS, DLS e IDS se detienen al rebasar 2,000,000 nodos expandidos y se registran como "no terminó", en vez de colgar el experimento. [COMPLETAR CON RESULTADOS: ¿alguno no terminó?]
- **Voraces:** Kruskal y Prim sobre **el mismo** grafo C con n = 100, 200 y 470 (submuestras con semilla fija), con 30 repeticiones cada uno.
- **Equipo de medición:** [COMPLETAR: procesador, RAM, sistema operativo, versión de Java (`java -version`)].

---

## 6. Resultados

### 6.1 Búsquedas en la red vial (escenario A)

**Tabla 4.** Mediana entre los 12 pares (fuente: `resultados/busquedas.csv`).

| Algoritmo | Nodos expandidos | Nodos generados | Frontera máxima | Tiempo (ms) | Costo / óptimo | Aristas del camino |
|---|---|---|---|---|---|---|
| BFS | [COMPLETAR CON RESULTADOS] | | | | | |
| DFS iterativo | | | | | | |
| DFS recursivo | | | | | | |
| DLS (L = d) | | | | | | |
| IDS | | | | | | |
| A\* h = 0 | | | | | 1.00 | |
| A\* haversine | | | | | 1.00 | |
| A\* ALT-8 | | | | | 1.00 | |

**Figuras 2 a 5.** `resultados/expandidos.png`, `frontera.png`, `tiempo.png` y `costo.png`.

**Figura 6.** `resultados/heuristicas_a_estrella.png`: nodos expandidos por A\* con cada heurística, por par.

**Figura 7.** `resultados/ids_por_iteracion.png`: nodos generados por iteración de IDS contra BFS.

**Figura 8.** Ruta de cada algoritmo en el mapa (`resultados/rutas_par1.geojson`, `rutas_par5.geojson` y `rutas_par9.geojson`). [COMPLETAR: captura de geojson.io]

### 6.2 DLS: SOLUCIÓN y CORTE

Por construcción, DLS con L = d debe dar SOLUCIÓN en los 12 pares, y con L = d − 1, CORTE. [COMPLETAR CON RESULTADOS: confirmar, y reportar los nodos expandidos con L = d − 1 contra L = d]. Ningún par da FALLO, porque el escenario A es conexo. FALLO aparece en las pruebas con grafos desconectados.

### 6.3 Escenario B

**Tabla 5.** Estaciones alcanzables con BFS desde GDL-001 (fuente: `resultados/escenario_b.csv`).

| k | 0 | 1 | 2 | 3 | 4 | 5 | 6 | 7 | 8 |
|---|---|---|---|---|---|---|---|---|---|
| Estaciones | [COMPLETAR CON RESULTADOS] | | | | | | | | |

**Tabla 6.** Componentes con DFS (R = 500 m; fuente: `resultados/componentes_b.csv`). El conteo esperado, según el cargador y JGraphT, es 6, de tamaños 409, 48, 9, 2, 1 y 1. [COMPLETAR CON RESULTADOS: confirmar con su DFS e interpretar en el mapa: qué zonas quedan aisladas y por qué, p. ej. Zapopan norte o Tlaquepaque].

| | DFS recursivo | DFS iterativo |
|---|---|---|
| Componentes | [COMPLETAR CON RESULTADOS] | |
| Tiempo (mediana, µs) | | |

### 6.4 Trazo mínimo de ciclovía (escenario C)

**Tabla 7.** Kruskal contra Prim sobre el mismo grafo (fuente: `resultados/voraces.csv`).

| n | Aristas del grafo | Peso del MST (km) | Kruskal (ms) | Prim (ms) | ¿Mismo peso? |
|---|---|---|---|---|---|
| 100 | 4,950 | [COMPLETAR CON RESULTADOS] | | | |
| 200 | 19,900 | | | | |
| 470 | 110,215 | | | | |

**Figura 9.** `resultados/kruskal_vs_prim.png`. **Figura 10.** MST de las 470 estaciones en el mapa (`resultados/mst_estaciones.geojson`).

---

## 7. Discusión: resultados contra complejidad teórica

Esta sección contrasta lo esperado según la teoría con lo medido. Los textos entre corchetes se completan con los números.

- **BFS frente a IDS.** Los dos encuentran el camino con menos aristas, d. La teoría dice que IDS genera alrededor de b/(b−1) veces lo que BFS en un árbol; con b ≈ 2.5, eso es ~1.7×. En un grafo con muchos ciclos, como una cuadrícula de calles, cada iteración de DLS reexplora nodos por caminos distintos, así que el sobrecosto real puede ser mayor. Medido: [COMPLETAR CON RESULTADOS] veces. La figura 7 debería mostrar que la última iteración domina la suma. A cambio, la frontera de IDS es d + 1 (la profundidad de la recursión) frente a [COMPLETAR] de BFS: es la ventaja O(b·d) contra O(b^d).
- **DFS.** Recorre O(V + E), pero devuelve caminos muy largos: costo/óptimo = [COMPLETAR]×. Su frontera crece hasta [COMPLETAR], porque la pila guarda ramas enteras. Esto ilustra que DFS no es óptimo, y por qué no se usa para rutas, aunque sí para componentes (P2), donde de todas formas hay que visitar todo.
- **A\* con distintas heurísticas.** Con h = 0, A\* expande todos los nodos con g < C\*: un "círculo" alrededor del origen, que crece como el área (∝ C\*²). Haversine orienta la búsqueda hacia el destino, y ALT la orienta más porque "conoce" la red: la cota es exacta cuando el origen queda entre un landmark y el destino. Medido: haversine expandió [COMPLETAR]× menos que h = 0, y ALT [COMPLETAR]× menos que haversine. El tiempo no baja en la misma proporción, porque ALT hace 8 restas por evaluación y haversine usa funciones trigonométricas.
- **BFS frente a A\* en metros.** El camino de BFS tiene menos segmentos, pero es [COMPLETAR]% más largo en metros que el óptimo: minimizar aristas no es lo mismo que minimizar distancia en una red con segmentos de longitud muy distinta.
- **Kruskal frente a Prim.** En el grafo completo, E = V(V−1)/2. Kruskal ordena E aristas, O(E log E) ≈ O(V² log V); Prim con montículo binario también es O(E log V). La diferencia está en las constantes: Kruskal ordena todas las aristas aunque sólo use V − 1, mientras que Prim sólo mete al montículo las que mejoran una clave. Para grafos densos se espera que Prim sea más rápido. Medido: [COMPLETAR CON RESULTADOS]. De n = 200 a n = 470, E crece ×5.5; si el tiempo crece cerca de ×6, coincide con O(E log E). Ambos dieron el **mismo peso** en todos los casos (diferencia < 10⁻⁶ m), como exige el PDF.

---

## 8. Conclusiones y recomendación

**Tabla 8.** Recomendación por pregunta. Se ajusta con los resultados.

| Pregunta | Recomendación | Por qué |
|---|---|---|
| Ruta más corta en metros (P5) | **A\* con ALT** si se harán muchas consultas sobre la misma red; **A\* con haversine** si se hará una sola o no hay memoria para el precálculo | Las dos son óptimas; ALT expande menos nodos, pero su precálculo cuesta k Dijkstras |
| Ruta con menos segmentos (P4) | **BFS** | Óptimo en aristas y O(V + E); IDS sólo conviene si la memoria es crítica |
| ¿Hay ruta con ≤ L segmentos? (P3) | **DLS**, o BFS con corte en el nivel L | DLS usa memoria O(l) y distingue CORTE de FALLO |
| Alcanzables con k trayectos (P1) | **BFS por niveles** | Los niveles de BFS son exactamente "número de trayectos" |
| Componentes (P2) | **DFS iterativo** | O(V + E), sin riesgo de desbordar la pila |
| Trazo mínimo de ciclovía (P6) | **Prim** en grafos densos (completos); **Kruskal** en grafos dispersos o si las aristas ya vienen ordenadas | [COMPLETAR CON RESULTADOS] |

**Hallazgos sobre la red real.** [COMPLETAR CON RESULTADOS: longitud total del MST de las 470 estaciones (km) y comparación con la suma de distancias de B; qué componentes de B quedan aisladas a 500 m y qué implicaría para planear ciclovías.]

**Limitaciones.** No se modelan la pendiente, el tráfico, el sentido de circulación ni las ciclovías existentes. El MST es sobre distancia en línea recta, no sobre calles. Los tiempos dependen de la máquina; las razones entre algoritmos son más estables que los valores absolutos.

---

## 9. Referencias

1. Russell, S. y Norvig, P. *Inteligencia Artificial: un enfoque moderno*, 3.ª ed. (cap. 3: búsqueda no informada, DLS, IDS, A\* y heurísticas admisibles y consistentes).
2. Cormen, T. H., Leiserson, C. E., Rivest, R. L. y Stein, C. *Introduction to Algorithms*, 3.ª ed., MIT Press (cap. 21: conjuntos disjuntos; cap. 22: BFS y DFS; cap. 23: Kruskal y Prim; cap. 24: Dijkstra).
3. Hart, P. E., Nilsson, N. J. y Raphael, B. (1968). A Formal Basis for the Heuristic Determination of Minimum Cost Paths. *IEEE Transactions on Systems Science and Cybernetics*, 4(2).
4. Goldberg, A. V. y Harrelson, C. (2005). Computing the Shortest Path: A\* Search Meets Graph Theory. *Proc. SODA 2005*.
5. OpenStreetMap contributors. Datos bajo licencia ODbL. https://www.openstreetmap.org/copyright. Descargados con Overpass API el 2026-12-11.
6. MiBici. Datos abiertos, `nomenclatura_2026_10.csv`. https://www.mibici.net/es/datos-abiertos/. Descargado el 2026-12-11.

---

## Anexo A. Uso de IA

Usamos un asistente de IA (Claude Code) como permite el PDF: para investigar las fuentes, generar la infraestructura (modelo, cargadores, experimentos, pruebas y scripts) y redactar borradores. **Los siete algoritmos y el Dijkstra de ALT los escribimos nosotros** a partir de esqueletos con pseudocódigo. La lista de prompts está en `docs/prompts_ia.md`.

## Anexo B. Reproducibilidad

```bash
./datos/descargar.sh          # opcional: los crudos ya vienen en el repo
./mvnw clean verify
./mvnw -q -DskipTests package
java -cp "target/classes:target/lib/*" mx.edu.eda.proyecto.experimentos.Experimento
python3 scripts/graficas.py
```
