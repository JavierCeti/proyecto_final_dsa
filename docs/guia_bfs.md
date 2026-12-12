# Guía: BFS (búsqueda en anchura)

**Responsable:** Integrante A (Javier Reynoso) · **Archivo:** `src/main/java/mx/edu/eda/proyecto/busqueda/BFS.java`
**Pruebas:** `BusquedaNoInformadaTest`, métodos `bfs*`.

## 1. Idea

BFS explora el grafo **por niveles**: primero el origen, luego todos sus vecinos (nivel 1), luego los vecinos de esos (nivel 2), etcétera. Usa una **cola FIFO** (`ArrayDeque`: `add` y `poll`). Como visita los nodos en orden de número de aristas desde el origen, la primera vez que encuentra el destino lo hace por el camino con **menos aristas**. Ese camino no es necesariamente el de menos metros.

Para reconstruir el camino se guarda `padre[v]`, el nodo desde el que se descubrió `v`. Al final se camina `destino → padre[destino] → … → origen` y se voltea la lista.

En el proyecto responde dos preguntas:
- **Escenario A:** el camino entre dos estaciones con menos segmentos de calle (`buscar`).
- **Escenario B:** qué estaciones se alcanzan con a lo sumo *k* trayectos de ≤ 500 m (`alcanzables`).

## 2. Grafo de ejemplo (el mismo de las pruebas)

```
Aristas: 0-1:7  0-2:9  0-5:14  1-2:10  1-3:15  2-3:11  2-5:2  3-4:6  4-5:9
Listas de adyacencia (en el orden en que se agregan las aristas):
0: [1, 2, 5]     1: [0, 2, 3]     2: [0, 1, 3, 5]
3: [1, 2, 4]     4: [3, 5]        5: [0, 2, 4]
```

## 3. Trazo a mano: BFS de 0 a 4

Se marca `visitado` **al meter** el nodo a la cola. La prueba de meta se hace al sacarlo.

| Paso | Cola antes de sacar | Saca u | Vecinos nuevos (padre) | Cola después | Expandidos | Generados |
|---|---|---|---|---|---|---|
| 0 | — | — | origen 0 | [0] | 0 | 1 |
| 1 | [0] | 0 | 1(0), 2(0), 5(0) | [1, 2, 5] | 1 | 4 |
| 2 | [1, 2, 5] | 1 | 3(1) | [2, 5, 3] | 2 | 5 |
| 3 | [2, 5, 3] | 2 | — (0, 1, 3 y 5 ya visitados) | [5, 3] | 3 | 5 |
| 4 | [5, 3] | 5 | 4(5) | [3, 4] | 4 | 6 |
| 5 | [3, 4] | 3 | — | [4] | 5 | 6 |
| 6 | [4] | 4 | **meta**, se detiene | | 5 | 6 |

Reconstrucción: 4 → padre 5 → padre 0. Al voltear queda **[0, 5, 4]**: **2 aristas**, costo 14 + 9 = **23**. La frontera máxima es 3.

El camino de menor peso es 0-2-5-4 = 20, pero tiene 3 aristas. **BFS minimiza aristas, no metros;** para metros está A*.

**`alcanzables(g, 0, 1)`** devuelve `[0, 1, 2, 5]` y **`alcanzables(g, 0, 2)`** devuelve `[0, 1, 2, 5, 3, 4]`.

## 4. Errores típicos

1. **Marcar visitado al sacar en vez de al meter.** El mismo nodo entra varias veces a la cola: sigue siendo correcto, pero la frontera y los generados se inflan.
2. **Usar `push`/`pop` de `ArrayDeque`.** Eso la vuelve pila y el algoritmo se convierte en DFS. Usa `add`/`poll` (o `offer`/`poll`).
3. **No voltear el camino** reconstruido desde el destino.
4. **No contemplar origen = destino.** El camino debe ser `[origen]` con 0 aristas.
5. **Devolver `null`** cuando no hay camino. El contrato pide lista vacía, costo infinito y `numAristas = -1`; `resultado.fijarCamino(grafo, listaVacía)` lo hace por ti.
6. **No validar** el origen y el destino: usa `validar(grafo, origen, destino)` de `BusquedaBase`.

## 5. Complejidad

| | Grafo (lista de adyacencia) | Árbol de búsqueda (R&N) |
|---|---|---|
| Tiempo | O(V + E) | O(b^d) |
| Espacio | O(V) (cola, `padre[]` y `visitado[]`) | O(b^d) |

*b* = factor de ramificación, *d* = profundidad de la solución más somera. BFS es **completo**, y **óptimo** cuando todas las aristas cuestan lo mismo, que es el caso si se cuentan aristas. En el escenario A, *b* ≈ 2.5 (grado medio).
