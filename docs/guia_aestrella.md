# Guía: A*

**Responsable:** Integrante A (Javier Reynoso) · **Archivo:** `src/main/java/mx/edu/eda/proyecto/busqueda/AEstrella.java`
**Heurísticas** (Integrante B): `heuristicas/`, ver `docs/heuristicas.md`. **Pruebas:** `AEstrellaTest`.

## 1. Idea

A* responde: **¿cuál es la ruta más corta en metros entre dos estaciones sobre la red vial?** (escenario A).

Cada nodo *n* tiene:
- **g(n):** costo real conocido del origen a *n*.
- **h(n):** estimación del costo de *n* al destino (heurística).
- **f(n) = g(n) + h(n):** costo estimado del mejor camino que pasa por *n*.

Siempre se expande el nodo de la **lista abierta** (`PriorityQueue<EntradaCola>`) con menor *f*. Los nodos ya expandidos van a la **lista cerrada** (`boolean[] cerrado`). Si *h* es **admisible** (nunca sobreestima) y **consistente**, el primer momento en que el destino **sale** de la lista abierta su *g* es el óptimo.

`PriorityQueue` no permite disminuir la prioridad de un elemento. Cuando se mejora *g(v)* se mete una entrada nueva, y las entradas viejas se ignoran al sacarlas (`if (cerrado[u]) continue;`). A esto se le llama **borrado perezoso**.

Con `HeuristicaCero`, A* es **Dijkstra**.

## 2. Trazo a mano en el grafo de 6 nodos, de 0 a 4

```
Aristas: 0-1:7  0-2:9  0-5:14  1-2:10  1-3:15  2-3:11  2-5:2  3-4:6  4-5:9
Costo real al destino 4, h*(n):  0:20  1:21  2:11  3:6  4:0  5:9
```

### a) h = 0 (Dijkstra)

| Saca (nodo, f) | Acción | Lista abierta después |
|---|---|---|
| (0, 0) | cierra 0; g1 = 7, g2 = 9, g5 = 14 | (1,7) (2,9) (5,14) |
| (1, 7) | cierra 1; g3 = 22 | (2,9) (5,14) (3,22) |
| (2, 9) | cierra 2; g3 = 20 (mejora), g5 = 11 (mejora) | (5,11) (5,14) (3,20) (3,22) |
| (5, 11) | cierra 5; g4 = 20 | (5,14) (3,20) (4,20) (3,22) |
| (5, 14) | **vieja**, 5 ya cerrado: se ignora | |
| (3, 20) | cierra 3 (empate con 4, desempata el índice); 20 + 6 = 26 no mejora a g4 | (4,20) (3,22) |
| (4, 20) | **meta** | |

Camino [0, 2, 5, 4], costo **20**. **5 nodos expandidos**, 8 generados.

### b) Con una heurística admisible y consistente

Tabla de ejemplo, menor o igual que h* en todos los nodos: h = {0:15, 1:18, 2:10, 3:5, 4:0, 5:8}.

| Saca (nodo, f = g + h) | Acción | Lista abierta después |
|---|---|---|
| (0, 0+15) | g1 = 7 → f = 25; g2 = 9 → f = 19; g5 = 14 → f = 22 | (2,19) (5,22) (1,25) |
| (2, 19) | g3 = 20 → f = 25; g5 = 11 → f = 19 | (5,19) (5,22) (1,25) (3,25) |
| (5, 19) | g4 = 20 → f = 20 | (4,20) (5,22) (1,25) (3,25) |
| (4, 20) | **meta** | |

Mismo camino y costo, pero sólo **3 expandidos**. La heurística "apunta" hacia el destino. Es justo lo que se mide en el escenario A con haversine y ALT frente a h = 0.

## 3. Errores típicos

1. **Probar la meta al generar** el nodo en vez de al sacarlo: puede devolver un camino que no es el óptimo.
2. **No ignorar las entradas viejas** de la cola: se expande el mismo nodo varias veces.
3. **Ordenar la cola por g o por h** en lugar de por f = g + h. Por g sólo es Dijkstra; por h sólo es búsqueda voraz, que no es óptima.
4. **Heurística no admisible**: por ejemplo, haversine si el peso fuera en minutos. A* deja de garantizar el óptimo. La prueba `haversineEsAdmisibleYConsistente` lo detecta.
5. **No reconstruir con `padre[]`** o no voltear el camino.

## 4. Complejidad

| | |
|---|---|
| Tiempo | Peor caso O((V + E) log V), igual que Dijkstra con montículo binario |
| Espacio | O(V): `g[]`, `padre[]`, `cerrado[]` y la lista abierta |

Es **completo** y **óptimo** con *h* admisible (en búsqueda en grafo con lista cerrada hace falta *h* consistente; las nuestras lo son). Mientras más se acerque *h* a *h**, menos nodos expande: con h = h* sólo expande los del camino óptimo.
