# Guía: Kruskal y Union-Find

**Responsable:** Integrante A (Javier Reynoso) · **Archivos:** `voraces/UnionFind.java`, `voraces/Kruskal.java`
**Pruebas:** `VoracesTest` (`unionFind*`, `kruskal*` y las que comparan con Prim).

## 1. Idea

**Pregunta:** ¿cuál es el trazo de ciclovía de **longitud mínima** que conecta **todas** las estaciones? (escenario C, grafo completo con peso igual a la distancia haversine).

Es un **árbol de expansión mínima** (MST). Kruskal es voraz:

1. Ordena todas las aristas de menor a mayor peso.
2. Recorre la lista y toma la arista (u, v) **si u y v están en componentes distintas**, porque si ya estaban conectados la arista formaría un ciclo.
3. Termina al tener V − 1 aristas, o al acabarse las aristas si el grafo es desconectado (bosque).

¿Por qué funciona? Por la **propiedad del corte**: la arista más ligera que cruza cualquier corte pertenece a algún MST (Cormen et al., cap. 23).

### Union-Find (conjuntos disjuntos)

Para saber rápido si u y v ya están conectados:
- `padre[x]`: cada conjunto es un árbol y su raíz lo representa.
- `encontrar(x)`: sube hasta la raíz. **Compresión de caminos:** al regresar, cada nodo del recorrido apunta directo a la raíz.
- `unir(a, b)`: une las raíces. **Unión por rango:** la raíz de menor rango (cota de la altura) cuelga de la de mayor; si empatan, se elige una y su rango aumenta en 1.

## 2. Trazo a mano en el grafo de 6 nodos

Aristas ordenadas. Los empates se rompen por origen, como hace `Arista.compareTo`:

| # | Arista | Peso | ¿Distintos conjuntos? | Acción de Union-Find | ¿Se toma? |
|---|---|---|---|---|---|
| 1 | 2-5 | 2 | sí | rangos iguales: padre[5] = 2, rango[2] = 1 | ✔ |
| 2 | 3-4 | 6 | sí | padre[4] = 3, rango[3] = 1 | ✔ |
| 3 | 0-1 | 7 | sí | padre[1] = 0, rango[0] = 1 | ✔ |
| 4 | 0-2 | 9 | sí (raíces 0 y 2, rango 1 y 1) | padre[2] = 0, rango[0] = 2 | ✔ |
| 5 | 4-5 | 9 | encontrar(4) = 3; encontrar(5): 5 → 2 → 0, y **comprime** padre[5] = 0 | rango[3] = 1 < rango[0] = 2: padre[3] = 0 | ✔ |
| | | | ya hay 5 = V − 1 aristas: **termina** | | |

Árbol: {2-5, 3-4, 0-1, 0-2, 4-5}, **peso total 33**. Estado final: `padre = [0, 0, 0, 0, 3, 0]` y `rango = [2, 0, 1, 1, 0, 0]`.

**Empates:** 0-2 y 4-5 pesan 9. Si se tomara primero 4-5, el árbol sería el mismo en este caso. En general, con empates puede haber **varios MST distintos, pero todos con el mismo peso**. Por eso se compara el **peso** contra Prim y no las aristas.

## 3. Errores típicos

1. **Ordenar la lista original** del grafo (`grafo.getAristas()`): haz una copia con `new ArrayList<>(...)`.
2. **Unir sin `encontrar`** (`padre[a] = b`): rompe los árboles.
3. **Olvidar la compresión o el rango.** Sigue dando resultados correctos, pero el PDF exige ambos y la complejidad empeora a O(log n) u O(n) por operación.
4. **No detenerse** al llegar a V − 1 aristas. Es correcto, pero en el grafo completo (110,215 aristas) recorre de más.
5. **Comparar `double` con `==`** al validar contra Prim: usa tolerancia (1e-6).

## 4. Complejidad

| | |
|---|---|
| Ordenar | O(E log E) = O(E log V) |
| Union-Find | O(E · α(V)), prácticamente lineal |
| **Total** | **O(E log E)** tiempo, O(V + E) espacio |

En el grafo completo E = V(V−1)/2, así que el total es O(V² log V). En el escenario C con V = 470 hay 110,215 aristas.
