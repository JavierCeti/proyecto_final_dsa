---
title: "Búsqueda y algoritmos voraces sobre la red de ciclovías de MiBici (Guadalajara)"
subtitle: "Reporte técnico · Estructuras de Datos y Algoritmia · Proyecto en equipo"
author: "Javier Reynoso (Integrante A) · Aldo Ricoy (Integrante B)"
date: "Diciembre de 2026"
lang: es
---

**Repositorio:** https://github.com/JavierCeti/proyecto_final_dsa

## Resumen

Modelamos como grafos la red vial del Centro de Guadalajara, tomada de OpenStreetMap (4,332 nodos y 5,435 aristas), y las 470 estaciones del sistema de bicicleta pública MiBici. Implementamos en Java, sin bibliotecas de grafos, BFS, DFS (recursivo e iterativo), búsqueda en profundidad limitada (DLS), profundidad iterativa (IDS), A\* con tres heurísticas (h = 0, haversine y ALT), Kruskal con Union-Find y Prim con montículo. Los comparamos en 12 pares de estaciones con 30 repeticiones por medición.

Los tres A\* encuentran siempre la ruta óptima, pero sumando los 12 pares **haversine expande 4.6 veces menos nodos que h = 0, y ALT 15.6 veces menos**. BFS da caminos con menos segmentos, pero una mediana de 17 % más largos en metros. IDS llega a la misma profundidad que BFS generando una mediana de 22 veces más nodos (hasta 134 veces), porque en una cuadrícula de calles los nodos a distancia ≤ L crecen como L², no como b^L^. En el grafo completo de estaciones, **Prim fue 6.6 veces más rápido que Kruskal** con n = 470, y los dos dieron el mismo trazo mínimo: **126.6 km**.

## 1. Problemática

MiBici opera en Guadalajara, Zapopan y Tlaquepaque. Planteamos dos necesidades reales:

1. **Del usuario:** ir en bicicleta de una estación a otra por las calles, por la ruta más corta en metros o por la de menos segmentos (menos vueltas), y saber qué estaciones quedan "cerca" de otra.
2. **Del planeador urbano:** saber si la red de estaciones está conectada a distancias cortas y cuál es el trazo de ciclovía más corto que las une a todas.

**Tabla 1.** Preguntas del proyecto.

| # | Pregunta | Algoritmo | Escenario |
|-----|----------------------------------------------------------------------|---------------|----------|
| P1 | ¿Qué estaciones se alcanzan con a lo sumo *k* trayectos de ≤ 500 m? | BFS | B |
| P2 | ¿Cuántas componentes desconectadas tiene la red de estaciones y cuáles son? | DFS | B |
| P3 | ¿Hay ruta entre dos estaciones con a lo sumo *L* segmentos? | DLS | A |
| P4 | ¿Cuál es la ruta con menos segmentos? ¿Cuánto trabajo repite IDS respecto a BFS? | BFS, IDS | A |
| P5 | ¿Cuál es la ruta más corta en metros, y cuánto ayuda cada heurística? | A\* | A |
| P6 | ¿Cuál es el trazo de ciclovía de longitud mínima que conecta todas las estaciones? | Kruskal, Prim | C |

## 2. Datos y modelado

### 2.1 Fuentes

| Fuente | Archivo | Descarga | Contenido |
|--------------------------------|--------------|---------------------|--------------------------------|
| MiBici, datos abiertos: https://www.mibici.net/es/datos-abiertos/ | `nomenclatura_2026_10.csv` | 2026-12-11 | 470 estaciones (353 GDL, 102 ZPN y 15 TLQ). Columnas `id, name, latitude, longitude, dpcapacity`, en latin1 |
| OpenStreetMap (© colaboradores, ODbL) vía Overpass API | `red_vial_centro_gdl.json` | 2026-12-11 (snapshot 2026-12-12T01:17Z) | 1,096 *ways* y 4,368 nodos |

La consulta (`datos/consulta_overpass.txt`) toma las vías `highway` del bbox (20.667, −103.358, 20.683, −103.338). Excluye las no transitables en bicicleta (`motorway` y `motorway_link`), las que no existen todavía (`construction`, `proposed` y `abandoned`), los elementos que no son vías (`platform`, `bus_stop`, `elevator`, `corridor`, `services`, `rest_area` y `raceway`) y las `footway` con `bicycle=no`. La instancia oficial overpass-api.de rechazó nuestra IP ("permanently banned"), así que se usó la instancia pública de VK Maps (maps.mail.ru), que sirve los mismos datos de OSM. `datos/descargar.sh` reproduce la descarga. Los datos **se recortaron** a una zona; **no se inventó ninguno**.

### 2.2 Escenarios

**Tabla 2.** Escenarios modelados.

| Escenario | Nodos | Aristas | Peso | Tamaño |
|---------|----------------------------|---------------------------|--------|----------------------------|
| A. Red vial | Nodos OSM de la componente conexa mayor | Segmento entre nodos consecutivos de una *way*, no dirigido | metros (haversine) | **4,332 nodos y 5,435 aristas**; grado medio 2.51; 218.4 km de calles |
| B. Red de estaciones | 470 estaciones | Une dos estaciones si están a ≤ R = 500 m | metros | 470 nodos, 1,415 aristas, 6 componentes |
| C. Grafo completo | 470 estaciones (y submuestras de 100 y 200 con semilla fija) | Todas contra todas | metros | 470 nodos, 110,215 aristas |

Se cumplen los mínimos del PDF: A tiene más de 1,000 nodos y 2,000 aristas, y C más de 100 nodos. El cargador lanza una excepción si alguno no se cumple.

**Decisiones de modelado** (todas en `docs/decisiones.md`):

- **Grafo no dirigido** (se ignora `oneway`): en contrasentido el ciclista puede bajarse y caminar con la bici. La simetría d(u,v) = d(v,u) es además requisito de la heurística ALT.
- **Peso = longitud haversine** (R = 6,371,008.8 m). Es la misma fórmula que la heurística haversine, lo que garantiza su admisibilidad (sección 4).
- **Recorte a la componente mayor.** El bbox tenía 9 componentes; se conservó la mayor y se descartaron 36 nodos (0.8 %) de 8 componentes pequeñas desconectadas del resto.
- **Anclaje.** Las 47 estaciones dentro del bbox se anclan al nodo vial más cercano (a lo sumo 150 m), para que las rutas vayan de estación a estación.
- **R = 500 m en B.** La distancia de cada estación a su vecina más cercana tiene mediana de 236 m y máximo de 586 m. Con R = 450 m hay 8 componentes; con 500 m, 6; con 600 m, 2; y con 700 m o más, una sola, y DFS ya no tendría nada que encontrar. Elegimos 500 m: un trayecto corto, de unos dos minutos en bici, que deja estructura interesante.
- **Tamaño de A.** Un bbox de 2.2 × 2.6 km daba 5,473 nodos, cerca del límite de 6,000 que pusimos para que DFS e IDS fueran manejables; el definitivo mide ~1.8 × 2.1 km.

### 2.3 Implementación del grafo

`Grafo` es una **lista de adyacencia** (`ArrayList<ArrayList<Arista>>`) con índices internos 0..V−1 y un `HashMap<Long,Integer>` que traduce el id externo (OSM o MiBici) al índice. Los segmentos repetidos, cuando dos *ways* comparten un tramo, se detectan con un `HashMap` de pares. Ocupa O(V + E) en espacio. En `src/main` sólo se usan `ArrayList`, `HashMap`, `ArrayDeque`, `PriorityQueue` y arreglos.

## 3. Algoritmos y complejidad

Notación: *b* = factor de ramificación, *d* = profundidad de la solución más somera, *m* = profundidad máxima, *l* = límite de DLS, V y E = nodos y aristas.

**Tabla 3.** Complejidad teórica de lo implementado.

| Algoritmo | Estructura clave | Tiempo | Espacio | Completo | Óptimo |
|------------|---------------------------------|------------------|------------|------------|--------------|
| BFS | Cola `ArrayDeque`, `padre[]` | O(V + E); árbol O(b^d^) | O(V); árbol O(b^d^) | Sí | En número de aristas |
| DFS recursivo | Pila de llamadas, `visitado[]` | O(V + E); árbol O(b^m^) | O(V); árbol O(m) | Sí (grafo finito) | No |
| DFS iterativo | Pila `ArrayDeque` | O(V + E) | O(V); árbol O(b·m) | Sí (grafo finito) | No |
| DLS | Recursión con `mejorProfundidad[]` | O(b^l^) | O(l) pila + O(V) | Sólo si d ≤ l | No |
| IDS | DLS con l = 0, 1, …, d | O(b^d^) | O(b·d) | Sí | En número de aristas |
| A\* | `PriorityQueue` (abierta), `boolean[]` (cerrada) | O((V + E) log V) peor caso | O(V) | Sí | Sí, con h consistente |
| Dijkstra (de ALT) | `PriorityQueue` | O((V + E) log V) | O(V) | Sí | Sí |
| Union-Find | `padre[]`, `rango[]` | O(α(n)) amortizado | O(n) | — | — |
| Kruskal | Ordenar + Union-Find | O(E log E) | O(V + E) | — | MST |
| Prim | `PriorityQueue`, `clave[]`, `padre[]` | O(E log V) | O(V + E) | — | MST |

Las guías `docs/guia_*.md` tienen el pseudocódigo, un trazo a mano sobre un grafo de 6 nodos y los errores típicos de cada algoritmo. Detalles de implementación relevantes:

- **BFS** marca `visitado` al **meter** a la cola y prueba la meta al **sacar**; reconstruye el camino con `padre[]`.
- **DFS** tiene una versión recursiva y otra iterativa con `ArrayDeque` (`push`/`pop`), ambas con `visitado[]`. La recursiva puede llegar a cientos de niveles en A, así que la App y los experimentos corren en un hilo con pila de 512 MB, y las pruebas, con `-Xss64m`.
- **DLS** sigue a Russell y Norvig: **CORTE** si algún nodo que no es meta quedó en profundidad *l*; **FALLO** si se agotó lo alcanzable sin cortes. Para los estados repetidos usamos `mejorProfundidad[v]`: sólo se reentra a *v* si ahora se llega con menos profundidad. Con un `visitado[]` simple, DLS reporta CORTE aunque haya solución dentro del límite; la prueba `dlsNoPierdeSolucionesPorEstadosRepetidos` reproduce ese caso.
- **IDS** crea un `new DLS(l)` en cada iteración y guarda los nodos generados por iteración.
- **A\*** y **Prim** usan `PriorityQueue` con **borrado perezoso**, porque Java no tiene "disminuir clave": se inserta una entrada nueva y las viejas se descartan al salir. La cota asintótica no cambia, porque log E ≤ 2 log V.
- **Kruskal** ordena una copia de las aristas y usa `UnionFind` con unión por rango y compresión de caminos. **Prim** reinicia desde cada vértice no visitado para producir el bosque mínimo en grafos desconectados.

**Pruebas.** 61 pruebas JUnit 5 con grafos de resultado conocido: grafo desconectado, origen igual a destino, límite 0, empates de peso, nodo inexistente, grafo de un nodo y admisibilidad. Los resultados se validan contra JGraphT, que se usa **sólo en `src/test`**: BFS contra `BFSShortestPath`, A\* contra `DijkstraShortestPath` (también en la red vial real), DFS contra `ConnectivityInspector`, y Kruskal y Prim contra `KruskalMinimumSpanningTree`, incluidos 30 grafos aleatorios con muchos empates.

## 4. Heurísticas y admisibilidad

La demostración completa está en `docs/heuristicas.md` y en el Javadoc de cada clase.

1. **h = 0** (línea base; A\* se vuelve Dijkstra). Es admisible porque los pesos son no negativos.
2. **Haversine al destino.** Cada arista pesa la distancia haversine entre sus extremos, y la distancia de gran círculo cumple la desigualdad del triángulo. Por eso, para cualquier camino n = v₀, …, v_k = t, Σ hav(vᵢ, vᵢ₊₁) ≥ hav(n, t), y **h(n) ≤ h\*(n)**. También es **consistente**: h(u) = hav(u,t) ≤ hav(u,v) + hav(v,t) = w(u,v) + h(v).
3. **ALT con 8 landmarks**: h(n) = máx_L |d(L,t) − d(L,n)|. Los landmarks son el nodo más lejano del centro en cada uno de 8 sectores angulares. En un grafo **no dirigido** la distancia de camino más corto es simétrica y cumple la desigualdad del triángulo: d(L,t) ≤ d(L,n) + d(n,t) y d(L,n) ≤ d(L,t) + d(t,n). Juntas dan |d(L,t) − d(L,n)| ≤ d(n,t). Cada término es cota inferior de h\*(n), y su máximo también: **admisible**. Por la desigualdad del triángulo inversa, cada término cambia a lo más w(u,v) a lo largo de una arista: **consistente**.

Además de las demostraciones, una prueba JUnit comprueba h(n) ≤ costo real y h(u) ≤ w(u,v) + h(v) en todos los nodos y aristas de un grafo de prueba. **Costo de ALT:** precálculo de 8 Dijkstras en **31.1 ms** y 8 × 4,332 `double` (≈ 277 KB).

## 5. Metodología experimental

- **Pares:** 12 pares de estaciones del escenario A (`resultados/pares.csv`), elegidos con la semilla 2026: 4 en cada tercil de distancia en línea recta. **Corta:** 399–667 m, **media:** 834–986 m y **larga:** 1,177–1,541 m.
- **Algoritmos por par:** BFS; DFS iterativo y recursivo; DLS con L = d (la profundidad que da BFS) y con L = d − 1; IDS (profundidad máxima 3d); A\* con h = 0, haversine y ALT-8.
- **Tiempo:** 5 ejecuciones de calentamiento (para que el compilador JIT optimice el código), luego **30 repeticiones** con `System.nanoTime()`; se reporta la **mediana**.
- **Memoria:** el **tamaño máximo de la frontera** y los **nodos generados**, que son medidas exactas e independientes de la JVM. También medimos la diferencia de `Runtime.totalMemory() − freeMemory()` antes y después de una corrida tras `System.gc()`, pero salió entre 598 y 614 KB para **todos** los algoritmos: es la granularidad con que la JVM reparte memoria a cada hilo (TLAB), no el consumo del algoritmo. Por eso no se usa en el análisis; está en la columna `memoria_aprox_bytes`.
- **Límite:** DFS, DLS e IDS se detienen al rebasar 2,000,000 nodos expandidos y se registran como "no terminó". **Ninguna corrida llegó al límite**: la que más expandió fue IDS en el par 12, con 409,349 nodos.
- **Voraces:** Kruskal y Prim sobre **el mismo** grafo C con n = 100, 200 y 470, con 30 repeticiones cada uno.
- **Equipo:** Intel Xeon E3-1505M v5 a 2.80 GHz (8 hilos), 31 GiB de RAM, Linux 7.0, OpenJDK 17.0.21.

## 6. Resultados

### 6.1 Búsquedas en la red vial (escenario A)

**Tabla 4.** Mediana entre los 12 pares (`resultados/busquedas.csv`). "Costo/óptimo" divide el largo en metros del camino entre el de A\* (que es óptimo).

| Algoritmo | Expandidos | Generados | Frontera máx. | Tiempo (ms) | Costo/óptimo | Aristas | Estado |
|----------------|-----------:|----------:|--------------:|------------:|-------------:|--------:|---------------|
| BFS | 1,164 | 1,278 | 126 | 0.108 | 1.17 | 22 | — |
| DFS iterativo | 1,685 | 2,400 | 648 | 0.132 | 14.37 | 464 | — |
| DFS recursivo | 1,498 | 1,499 | 588 | 0.105 | 14.40 | 416 | — |
| DLS (L = d) | 4,058 | 4,877 | 23 | 0.173 | 1.17 | 22 | SOLUCIÓN 12/12 |
| DLS (L = d − 1) | 3,782 | 4,562 | 22 | 0.150 | — | — | CORTE 12/12 |
| IDS | 21,124 | 26,199 | 23 | 1.091 | 1.17 | 22 | SOLUCIÓN 12/12 |
| A\* h = 0 | 1,226 | 1,505 | 96 | 0.356 | **1.00** | 35 | — |
| A\* haversine | 161 | 232 | 52 | 0.082 | **1.00** | 35 | — |
| A\* ALT-8 | **62** | **120** | 54 | **0.039** | **1.00** | 35 | — |

![Nodos expandidos por algoritmo (escala logarítmica).](../resultados/expandidos.png){width=62%}

![Frontera máxima por algoritmo.](../resultados/frontera.png){width=62%}

![Tiempo por algoritmo.](../resultados/tiempo.png){width=62%}

![Costo del camino relativo al óptimo.](../resultados/costo.png){width=62%}

**Tabla 5.** Detalle por par: profundidad de BFS, metros de BFS frente al óptimo, nodos expandidos por cada A\* y nodos generados por IDS frente a BFS.

| Par | Rango | d | BFS (m) | Óptimo (m) | A\* h=0 | A\* hav. | A\* ALT | IDS gen. | BFS gen. | IDS/BFS |
|---------|------|-----:|--------:|------------:|------------:|-----------:|-----------:|---------:|---------:|--------:|
| 1 | corta | 13 | 434 | 424 | 460 | 23 | 14 | 3,998 | 536 | 7.5× |
| 2 | corta | 20 | 840 | 827 | 653 | 168 | 66 | 23,140 | 1,081 | 21.4× |
| 3 | corta | 12 | 914 | 877 | 877 | 123 | 27 | 5,017 | 598 | 8.4× |
| 4 | corta | 22 | 938 | 743 | 933 | 103 | 33 | 24,655 | 1,401 | 17.6× |
| 5 | media | 24 | 1,331 | 1,231 | 1,153 | 131 | 46 | 27,297 | 1,140 | 23.9× |
| 6 | media | 18 | 1,093 | 1,027 | 1,358 | 154 | 69 | 22,513 | 1,184 | 19.0× |
| 7 | media | 22 | 1,434 | 1,200 | 987 | 299 | 114 | 25,101 | 1,093 | 23.0× |
| 8 | media | 22 | 1,189 | 871 | 1,299 | 34 | 32 | 29,189 | 1,373 | 21.3× |
| 9 | larga | 32 | 1,797 | 1,465 | 2,289 | 430 | 101 | 180,528 | 2,773 | 65.1× |
| 10 | larga | 33 | 2,345 | 2,036 | 3,417 | 1,105 | 397 | 256,872 | 3,111 | 82.6× |
| 11 | larga | 38 | 2,464 | 1,947 | 3,357 | 903 | 333 | 436,573 | 3,472 | 125.7× |
| 12 | larga | 39 | 2,251 | 1,880 | 3,312 | 928 | 57 | 453,214 | 3,389 | 133.7× |
| **Suma** | | | | | **20,095** | **4,401** | **1,289** | | | |

![Nodos expandidos por A\* con cada heurística, por par (escala logarítmica).](../resultados/heuristicas_a_estrella.png){width=80%}

![Nodos generados en cada iteración de IDS; en azul, el par más profundo, y en naranja, los generados por BFS para ese par.](../resultados/ids_por_iteracion.png){width=62%}

![Par 9: ruta de cada algoritmo sobre la red vial. BFS e IDS toman un camino de 32 segmentos y 1,797 m; los tres A\*, uno de 37 segmentos y 1,465 m; los DFS recorren buena parte de la red.](../resultados/mapa_rutas_par9.png){width=55%}

### 6.2 DLS: SOLUCIÓN, CORTE y FALLO

En los 12 pares, DLS con L = d dio **SOLUCIÓN** con exactamente d aristas, y con L = d − 1 dio **CORTE**, como se esperaba. FALLO no aparece en A porque es conexo; sí aparece en las pruebas con grafos desconectados (`dlsFalloCuandoNoHayCamino`, `idsFalloYCorte`). La frontera de DLS es de apenas d + 1 = 23 nodos (la profundidad de la recursión), frente a 126 de BFS. A cambio, expande 3.5 veces más nodos que BFS (4,058 contra 1,164), porque `mejorProfundidad[]` reabre nodos cuando los alcanza por un camino más corto.

### 6.3 Escenario B: alcanzables y componentes

**Tabla 6.** Estaciones alcanzables con BFS desde GDL-001 (C. Epigmenio González / Av. 16 de Septiembre), con trayectos de ≤ 500 m (`resultados/escenario_b.csv`).

| k (trayectos) | 0 | 1 | 2 | 3 | 4 | 5 | 6 | 7 | 8 |
|--------------------------------------|-------:|-------:|-------:|-------:|-------:|-------:|-------:|-------:|-------:|
| Estaciones alcanzables | 1 | 7 | 20 | 41 | 66 | 94 | 129 | 163 | 195 |

El crecimiento es casi cuadrático en k (1, 7, 20, 41, 66, …), como se espera en una red plana: el número de estaciones dentro de un "radio" de k trayectos crece con el área, ∝ k².

**Tabla 7.** Componentes de la red de estaciones con R = 500 m (`resultados/componentes_b.csv`). DFS recursivo e iterativo dan el mismo resultado, igual al de JGraphT.

| Componente | Estaciones | Ejemplos | Ubicación |
|----------|----------:|-------------------|-------------------------------------------------------------|
| 1 | 409 | GDL-001, GDL-237, … | Núcleo: 350 de Guadalajara, 15 de Tlaquepaque y 44 de Zapopan |
| 2 | 48 | ZPN-001, ZPN-052, … | Zapopan, ~6 km al norte del núcleo |
| 3 | 1 | GDL-188 | Aislada, ~4 km al norte, entre el núcleo y la componente 2 |
| 4 | 9 | ZPN-082 … ZPN-103 | Zapopan, ~8 km al oeste-suroeste |
| 5 | 1 | ZPN-092 | Aislada, ~8 km al oeste |
| 6 | 2 | GDL-288, GDL-290 | Pareja aislada, ~3 km al noroeste |

Tiempo (mediana de 30): DFS recursivo **0.089 ms** e iterativo **0.230 ms**. El iterativo puede meter el mismo nodo varias veces a la pila antes de visitarlo, y `ArrayDeque<Integer>` crea objetos `Integer` para cada elemento.

![Componentes del escenario B.](../resultados/mapa_componentes_b.png){width=50%}

### 6.4 Trazo mínimo de ciclovía (escenario C)

**Tabla 8.** Kruskal contra Prim sobre el mismo grafo completo (`resultados/voraces.csv`; mediana de 30 repeticiones).

| n | Aristas del grafo | Peso del MST | Kruskal (ms) | Prim (ms) | Kruskal/Prim | ¿Mismo peso? |
|-----:|----------------------:|----------------:|---------------:|-----------:|---------------:|---------------|
| 100 | 4,950 | 56.92 km | 1.77 | 0.72 | 2.5× | Sí |
| 200 | 19,900 | 79.61 km | 4.89 | 2.80 | 1.7× | Sí |
| 470 | 110,215 | **126.63 km** | 34.93 | 5.30 | **6.6×** | Sí |

![Kruskal contra Prim.](../resultados/kruskal_vs_prim.png){width=50%}

![Trazo mínimo de ciclovía entre las 470 estaciones (126.6 km).](../resultados/mapa_mst.png){width=50%}

## 7. Discusión: resultados contra complejidad teórica

**BFS contra IDS.** Los dos encuentran el camino con menos aristas, d. La fórmula de libro dice que IDS genera alrededor de b/(b−1) veces lo de BFS (≈ 1.7× con b = 2.5), pero esa fórmula supone un **árbol** que crece como b^d^. Una red de calles es casi una **cuadrícula plana**: los nodos a ≤ L segmentos crecen como **L²**, no exponencialmente. Entonces BFS trabaja ∝ d², mientras que IDS repite d + 1 iteraciones cuyo costo suma Σ L² ≈ d³/3. **La razón IDS/BFS debe crecer de forma lineal con d**, y eso medimos: 7.5–8.4× con d = 12–13, ~20× con d ≈ 20 y 126–134× con d = 38–39 (tabla 5). Por la misma razón, la última iteración no domina: aporta sólo entre 7 % y 23 % del total (figura de IDS), frente a la fracción ≈ (b−1)/b que predice el modelo de árbol. Además, en un grafo con ciclos, cada DLS reexplora nodos por caminos distintos. La ventaja de IDS es la memoria: su frontera máxima es d + 1 = 23 contra 126 de BFS, y la diferencia crece con d.

**DFS.** Visita O(V + E) y corre tan rápido como BFS (~0.1 ms), pero sus caminos miden una mediana de **14 veces el óptimo**, con cientos de segmentos (hasta 1,094). Su frontera (588–648) es la más grande, porque la pila guarda ramas enteras. Ilustra que DFS no es óptimo y no sirve para rutas. Para componentes, en cambio, es ideal: hay que visitar todo de todas formas, y cuesta O(V + E).

**A\* y heurísticas.** Con h = 0, A\* expande todo nodo con g < C\*: un "disco" alrededor del origen cuya área crece ∝ C\*², y eso se ve en la tabla 5, donde los pares largos expanden entre 2.5 y 7 veces más que los cortos. Haversine orienta la búsqueda hacia el destino: **4.6× menos expansiones** en total. ALT es aún más ajustada porque "conoce" la red, ya que sus distancias son de camino y no de línea recta: **3.4× menos que haversine y 15.6× menos que h = 0**. La mejora de ALT depende de la geometría. En el par 12 bajó de 928 a 57 expansiones (probablemente porque el destino quedaba casi alineado con un landmark), y en el par 8 casi no ayudó (34 contra 32). En tiempo, ALT fue el más rápido (0.039 ms frente a 0.356 ms de h = 0), aunque la proporción es menor que en expansiones, por el costo de la cola de prioridad y de evaluar h. Su precálculo de 31 ms se amortiza tras unas **98 consultas** frente a Dijkstra o unas **720** frente a haversine. Los tres variantes dieron el **mismo costo en los 12 pares**, como garantiza la admisibilidad.

**BFS frente a A\* en metros.** BFS minimiza segmentos: sus caminos tuvieron una mediana de 22 aristas contra 35 del óptimo en metros, pero midieron una mediana de **17 % más** (hasta 36.5 % en el par 8). En una red con segmentos de longitud muy desigual, menos segmentos no implica menos distancia.

**Kruskal contra Prim.** En el grafo completo, E = V(V−1)/2. Kruskal cuesta O(E log E), dominado por ordenar 110,215 aristas, aunque sólo use 469. Prim con montículo binario cuesta O(E log V) en el peor caso, pero en la práctica recorre las E aristas con una comparación barata cada una, y sólo inserta en el montículo cuando una clave mejora, lo cual ocurre relativamente pocas veces en un grafo geométrico. Al pasar de n = 200 a 470, E crece ×5.5: Kruskal creció ×7.1, consistente con E log E, y Prim sólo ×1.9, porque su costo real está dominado por el recorrido lineal O(E) y por pocas operaciones de montículo. Con n = 470, **Prim fue 6.6× más rápido**. Los dos dieron **el mismo peso** (diferencia < 10⁻⁶ m) en todos los casos, como exige el PDF.

## 8. Conclusiones y recomendación

**Tabla 9.** Recomendación por pregunta, basada en la evidencia.

| Pregunta | Recomendación | Evidencia |
|---------------------|----------------------------------------|----------------------------------------|
| P5. Ruta más corta en metros | **A\* con ALT** para un servicio con muchas consultas sobre la misma red; **A\* con haversine** para consultas aisladas | Las tres heurísticas dan el óptimo; ALT expande 15.6× menos que Dijkstra, y su precálculo (31 ms) se paga en ~100 consultas |
| P4. Ruta con menos segmentos | **BFS** | Óptimo en aristas y O(V + E). IDS da lo mismo con 22× más trabajo; sólo conviene si la memoria es crítica |
| P3. ¿Ruta con ≤ L segmentos? | **DLS** con memoria por profundidad | Responde con SOLUCIÓN o CORTE usando una pila de L + 1 |
| P1. Alcanzables con k trayectos | **BFS por niveles** | Los niveles de BFS son exactamente "número de trayectos" |
| P2. Componentes | **DFS** (recursivo en B; iterativo si el grafo es grande) | O(V + E); 6 componentes en 0.09 ms |
| P6. Trazo mínimo de ciclovía | **Prim** en grafos densos o completos; Kruskal en grafos dispersos | Prim 6.6× más rápido con n = 470; mismo MST |

**Hallazgos sobre la red real.** Con trayectos de 500 m, la red MiBici **no es conexa**: 61 estaciones (13 %) quedan fuera del núcleo de 409, y un grupo de 48 estaciones de Zapopan, ~6 km al norte, forma una isla. Conectar todas las estaciones con ciclovías en línea recta requiere como mínimo **126.6 km**, una cuarta parte de los 503 km que sumarían todas las conexiones de ≤ 500 m del escenario B. En el Centro, la ruta más corta entre estaciones a 1.2–1.5 km en línea recta mide 1.5–2.0 km por calles.

**Limitaciones.** No se modelan la pendiente, el tráfico, el sentido de circulación ni las ciclovías existentes. El MST se calcula sobre la línea recta, no sobre calles. Los tiempos dependen de la máquina; las razones entre algoritmos son más estables que los valores absolutos. La red vial es un recorte del Centro de Guadalajara, no del área metropolitana completa.

## 9. Referencias

1. Russell, S. y Norvig, P. *Inteligencia Artificial: un enfoque moderno*, 3.ª ed. Cap. 3: búsqueda no informada, DLS, IDS, A\*, heurísticas admisibles y consistentes.
2. Cormen, T. H., Leiserson, C. E., Rivest, R. L. y Stein, C. *Introduction to Algorithms*, 3.ª ed., MIT Press. Cap. 21: conjuntos disjuntos; cap. 22: BFS y DFS; cap. 23: Kruskal y Prim; cap. 24: Dijkstra.
3. Hart, P. E., Nilsson, N. J. y Raphael, B. (1968). A Formal Basis for the Heuristic Determination of Minimum Cost Paths. *IEEE Transactions on Systems Science and Cybernetics*, 4(2), 100–107.
4. Goldberg, A. V. y Harrelson, C. (2005). Computing the Shortest Path: A\* Search Meets Graph Theory. *Proc. 16th ACM-SIAM SODA*, 156–165.
5. OpenStreetMap contributors. Datos bajo licencia ODbL. https://www.openstreetmap.org/copyright. Descargados con Overpass API el 2026-12-11.
6. MiBici. Datos abiertos, `nomenclatura_2026_10.csv`. https://www.mibici.net/es/datos-abiertos/. Descargado el 2026-12-11.

## Anexo A. Uso de IA

Como permite el PDF, usamos un asistente de IA (Claude Code). Le pedimos investigar y descargar las fuentes, generar la infraestructura (modelo, cargadores, experimentos, menú, pruebas y scripts), escribir guías por algoritmo con trazos a mano y, en una segunda instrucción, **implementar los siete algoritmos**, correr los experimentos y redactar este reporte. La lista de prompts, con su fecha y lo que se hizo, está en `docs/prompts_ia.md`. El equipo revisó el código y se preparó para defenderlo con `docs/defensa.md` y las guías.

## Anexo B. Reproducibilidad

```bash
./datos/descargar.sh            # opcional: los crudos ya vienen en el repositorio
./mvnw clean verify             # 61 pruebas
./mvnw -q -DskipTests package
java -cp "target/classes:target/lib/*" mx.edu.eda.proyecto.experimentos.Experimento
python3 scripts/graficas.py && python3 scripts/mapas.py
```
