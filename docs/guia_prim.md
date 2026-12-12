# Guía: Prim

**Responsable:** Integrante B (Aldo Ricoy) · **Archivo:** `voraces/Prim.java`
**Pruebas:** `VoracesTest` (`prim*`, empates, grafo desconectado y escenario C con n = 100, 200 y 470).

## 1. Idea

Prim resuelve la misma pregunta que Kruskal (MST del escenario C) con otra estrategia voraz: hace **crecer un solo árbol** desde una raíz. En cada paso agrega el vértice de fuera del árbol que se conecta con la arista **más barata**.

Por vértice se guardan:
- `clave[v]`: peso de la arista más barata conocida entre v y el árbol (+∞ al inicio).
- `padre[v]`: el vértice del árbol en el otro extremo de esa arista.

Y un **montículo** (`PriorityQueue<EntradaCola>`) ordenado por clave. Java no tiene "disminuir clave", así que se usa **borrado perezoso**: se mete una entrada nueva y las viejas se ignoran al sacarlas (`if (enArbol[u]) continue;`).

Si el grafo es **desconectado**, al vaciarse el montículo se reinicia desde el siguiente vértice que no esté en el árbol. Así devuelve el mismo bosque mínimo que Kruskal.

**Requisito del PDF:** verificar que su peso total es **igual** al de Kruskal. Lo hacen las pruebas, con tolerancia 1e-6.

## 2. Trazo a mano en el grafo de 6 nodos (raíz 0)

```
Aristas: 0-1:7  0-2:9  0-5:14  1-2:10  1-3:15  2-3:11  2-5:2  3-4:6  4-5:9
```

| Saca (v, clave) | Arista agregada | Actualizaciones de clave (padre) | Montículo después |
|---|---|---|---|
| (0, 0) | — (raíz) | 1:7 (0), 2:9 (0), 5:14 (0) | (1,7) (2,9) (5,14) |
| (1, 7) | 0-1 | 2: 10 no mejora a 9; 3:15 (1) | (2,9) (5,14) (3,15) |
| (2, 9) | 0-2 | 3:11 (2); 5:2 (2) | (5,2) (3,11) (5,14) (3,15) |
| (5, 2) | 2-5 | 4:9 (5) | (4,9) (3,11) (5,14) (3,15) |
| (4, 9) | 5-4 | 3:6 (4) | (3,6) (3,11) (5,14) (3,15) |
| (3, 6) | 4-3 | — | (3,11) (5,14) (3,15), todas viejas |
| viejas | se ignoran | | vacío |

Árbol: {0-1, 0-2, 2-5, 5-4, 4-3}, **peso 7 + 9 + 2 + 9 + 6 = 33**. Es el mismo peso que Kruskal y, en este caso, las mismas aristas en otro orden.

## 3. Errores típicos

1. **Comparar con `dist[u] + w`** como en Dijkstra. En Prim la clave es **sólo w**, el peso de la arista que une con el árbol, no la distancia desde la raíz.
2. **No ignorar entradas viejas:** se agrega el mismo vértice dos veces y el árbol queda con ciclos y más aristas.
3. **Agregar la arista al meter al montículo** en lugar de al sacar el vértice.
4. **No reiniciar** en grafos desconectados: el peso no coincide con Kruskal (hay una prueba para eso).
5. Para agregar la arista al resultado usa `grafo.buscarArista(padre[u], u)`.

## 4. Complejidad

| Implementación | Tiempo | Espacio |
|---|---|---|
| Montículo binario con borrado perezoso (la nuestra) | O(E log E) = O(E log V) | O(V + E) |
| Arreglo sin montículo (buscar el mínimo en O(V)) | O(V²) | O(V) |

En el **grafo completo** (escenario C), E ≈ V²/2: con montículo O(V² log V) y con arreglo O(V²). Kruskal también es O(V² log V) por el ordenamiento. En los experimentos se compara el tiempo real con n = 100, 200 y 470; las constantes (ordenar 110 mil aristas frente a meter y sacar del montículo) deciden quién gana.
