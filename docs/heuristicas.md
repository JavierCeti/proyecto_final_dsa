# Heurísticas de A* y su admisibilidad

**Responsable:** Integrante B (Aldo Ricoy). Archivos en `src/main/java/mx/edu/eda/proyecto/heuristicas/`.

Notación: *t* es el destino, *d(a, b)* la distancia del camino más corto en el grafo, *h\*(n) = d(n, t)* y *w(u, v)* el peso de la arista. Recordatorios:
- **Admisible:** h(n) ≤ h\*(n) para todo n. Con ella, A* devuelve el camino óptimo.
- **Consistente (monótona):** h(u) ≤ w(u, v) + h(v) para toda arista, y h(t) = 0. Toda heurística consistente es admisible, y con ella A* nunca necesita reabrir nodos cerrados.

| Heurística | Clase | Precálculo | Costo por consulta |
|---|---|---|---|
| h = 0 (línea base, equivale a Dijkstra) | `HeuristicaCero` | — | O(1) |
| Haversine al destino | `HeuristicaHaversine` | — | O(1) |
| ALT con *k* landmarks | `HeuristicaALT` | *k* Dijkstras: O(k (V + E) log V) | O(k) |

## 1. h = 0

0 ≤ h\*(n), porque los pesos son longitudes (≥ 0). Es consistente porque 0 ≤ w(u, v) + 0. Expande todo lo que tenga g(n) < C\* y es la referencia para medir cuánto ayudan las otras dos.

## 2. Haversine

**Definición.** h(n) = hav(n, t), la distancia de gran círculo entre las coordenadas de *n* y las de *t*, con R = 6,371,008.8 m.

**Por qué es admisible.** En el escenario A, el peso de cada arista es *w(u, v) = hav(u, v)*: se calcula con **la misma fórmula**. La distancia de gran círculo es una métrica sobre la esfera y cumple la desigualdad del triángulo: hav(a, c) ≤ hav(a, b) + hav(b, c). Para cualquier camino n = v₀, v₁, …, v_k = t:

```
costo(camino) = Σ hav(vᵢ, vᵢ₊₁)  ≥  hav(v₀, v_k) = h(n)
```

aplicando la desigualdad k − 1 veces. Como vale para todo camino, vale para el óptimo: **h(n) ≤ h\*(n)**.

**Consistencia.** h(u) = hav(u, t) ≤ hav(u, v) + hav(v, t) = w(u, v) + h(v).

**Advertencia:** sólo es admisible porque el peso es una longitud igual o mayor que la geodésica. Si el peso fuera tiempo, h tendría que ser hav / v_max (como en la problemática #1 del PDF).

## 3. ALT (A*, Landmarks y desigualdad del Triángulo)

**Definición.** Se eligen *k* nodos de referencia (landmarks) L₁…L_k en la **periferia** del grafo. Para cada uno se precalcula d(L, v) hacia todos los nodos con un **Dijkstra propio** (`HeuristicaALT.dijkstra`). Entonces:

```
h(n) = máx_L | d(L, t) − d(L, n) |
```

**Por qué es admisible.** El grafo es **no dirigido**: ignoramos `oneway` (ver `decisiones.md`), así que d(a, b) = d(b, a). La distancia de camino más corto cumple la desigualdad del triángulo, y para cada landmark L:

```
d(L, t) ≤ d(L, n) + d(n, t)   ⇒   d(L, t) − d(L, n) ≤ d(n, t)
d(L, n) ≤ d(L, t) + d(t, n)   ⇒   d(L, n) − d(L, t) ≤ d(n, t)
```

Juntando las dos: |d(L, t) − d(L, n)| ≤ d(n, t) = h\*(n). Cada término es una cota inferior, y **el máximo de cotas inferiores también lo es**: h(n) ≤ h\*(n).

**Consistencia.** Para una arista (u, v) y un landmark L, sea a = d(L, t). Por la desigualdad del triángulo inversa, ||a − d(L,u)| − |a − d(L,v)|| ≤ |d(L,u) − d(L,v)| ≤ d(u, v) ≤ w(u, v). Entonces cada término cumple h_L(u) ≤ w(u, v) + h_L(v). Para el máximo: h(u) = h_{L\*}(u) ≤ w + h_{L\*}(v) ≤ w + h(v).

**Por qué en la periferia.** La cota |d(L, t) − d(L, n)| es ajustada cuando *n* queda "entre" L y *t*, es decir, cuando el camino más corto de L a *t* pasa cerca de *n*. Con landmarks en el borde, muchos pares origen-destino del interior quedan alineados con alguno. `seleccionarLandmarks` divide el plano en *k* sectores angulares alrededor del centro geográfico y toma el nodo más lejano de cada sector.

**Nodos inalcanzables.** Si d(L, n) o d(L, t) es infinito, el término de ese landmark se omite. En el escenario A no ocurre, porque es conexo.

**Comparación esperada.** ALT suele ser más ajustada que haversine en redes viales, porque "sabe" de las calles: haversine ignora que hay que rodear manzanas. Por eso esperamos menos nodos expandidos con ALT, a cambio del precálculo y de *k* × V números en memoria. Resultado medido (12 pares, ver `resultados/busquedas.csv`): en total, h = 0 expandió 20,095 nodos, haversine 4,401 y ALT 1,289. Haversine expande **4.6× menos** que h = 0, y ALT **3.4× menos que haversine** (15.6× menos que h = 0). Las tres variantes dieron el mismo costo en los 12 pares. El precálculo de ALT tomó 31.1 ms.

## 4. Verificación automática

`AEstrellaTest` comprueba, en una cuadrícula con diagonales "lentas", que **h(n) ≤ costo real** para todos los nodos y cada séptimo destino, y que **h(u) ≤ w(u, v) + h(v)** en todas las aristas, para haversine y para ALT. También compara los costos de A* con el Dijkstra de JGraphT, en grafos de prueba y en la red vial real.

## Referencias

- Hart, P., Nilsson, N., Raphael, B. (1968). *A Formal Basis for the Heuristic Determination of Minimum Cost Paths.* IEEE Trans. SSC.
- Goldberg, A. V., Harrelson, C. (2005). *Computing the Shortest Path: A\* Search Meets Graph Theory.* SODA 2005.
- Russell, S., Norvig, P. *Inteligencia Artificial: un enfoque moderno*, cap. 3.
