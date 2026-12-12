# Preparación de la defensa: 20 preguntas probables

El docente elige quién responde. **Los dos** deben poder contestar todas. Practiquen trazando a mano en el pizarrón, con el grafo de 6 nodos de las guías:

```
Aristas: 0-1:7  0-2:9  0-5:14  1-2:10  1-3:15  2-3:11  2-5:2  3-4:6  4-5:9
```

## Trazos y funcionamiento

**1. Traza BFS de 0 a 4. ¿Qué camino da y cuántas aristas tiene?**
Cola: [0] → [1, 2, 5] → [2, 5, 3] → [5, 3] → [3, 4] → [4], meta. padre[4] = 5 y padre[5] = 0, así que el camino es **[0, 5, 4]**: 2 aristas y 23 de costo. Hay más detalle en `guia_bfs.md`.

**2. ¿Por qué BFS no devuelve 0-2-5-4, que cuesta 20?**
BFS minimiza el **número de aristas**, no el peso. 0-2-5-4 tiene 3 aristas. Para minimizar el peso se usa A\* o Dijkstra.

**3. Traza DLS de 0 a 4 con L = 1 y con L = 2.**
Con L = 1, los nodos 1, 2 y 5 quedan en profundidad 1 = L y no son meta: **CORTE**. Con L = 2: 0 → 1 → (2 y 3 cortados) → 2 (se reexplora con profundidad 1) → 5 (cortado) → 5 (profundidad 1) → 4, meta: **SOLUCIÓN [0, 5, 4]**. Ver `guia_dls.md`.

**4. ¿Qué diferencia hay entre FALLO y CORTE?**
CORTE: no se encontró la meta, pero alguna rama se detuvo por el límite; con un L mayor tal vez sí. FALLO: se exploró todo lo alcanzable sin cortes, así que no hay camino con ningún L.

**5. ¿Por qué DLS usa `mejorProfundidad[]` y no `visitado[]`?**
Con `visitado[]`, si un nodo se alcanza primero por una rama profunda, se corta, y después ya no se reexplora desde una rama más corta; se pierden soluciones. Ejemplo: aristas 0-1, 1-2, 0-2, 2-3, con L = 2.

**6. Traza Prim desde 0.**
Saca 0 → claves 1:7, 2:9, 5:14 → saca 1 (arista 0-1) → 3:15 → saca 2 (0-2) → 3:11, 5:2 → saca 5 (2-5) → 4:9 → saca 4 (5-4) → 3:6 → saca 3 (4-3). Peso **33**.

**7. Traza Kruskal y el Union-Find.**
Orden: 2-5(2), 3-4(6), 0-1(7), 0-2(9), 4-5(9). Se toman las cinco y suman 33. Con 4-5, `encontrar(5)` sube 5 → 2 → 0 y comprime padre[5] = 0; la raíz de rango 1 (3) cuelga de la de rango 2 (0).

**8. ¿Cuántos nodos genera IDS de 0 a 4 por iteración? ¿Y BFS?**
IDS genera [1, 4, 8], 13 en total. BFS genera 6. IDS repite el trabajo de los niveles anteriores, pero sólo guarda el camino actual.

## Heurísticas

**9. ¿Por qué haversine es admisible?**
El peso de cada arista es su distancia haversine, y la distancia de gran círculo cumple la desigualdad del triángulo. Cualquier camino de n a t mide al menos hav(n, t), así que h(n) ≤ h\*(n).

**10. ¿Por qué ALT es admisible?**
En un grafo no dirigido, d(L,t) ≤ d(L,n) + d(n,t) y d(L,n) ≤ d(L,t) + d(t,n); entonces |d(L,t) − d(L,n)| ≤ d(n,t). El máximo de cotas inferiores sigue siendo cota inferior.

**11. ¿Y si el grafo fuera dirigido (respetando `oneway`)?**
d(L,n) ≠ d(n,L) y la fórmula con valor absoluto deja de ser válida. Habría que calcular distancias **desde** y **hacia** cada landmark (Dijkstra en el grafo invertido) y usar máx(d(n,L) − d(t,L), d(L,t) − d(L,n)).

**12. ¿Qué pasa si cambio el peso a tiempo en minutos?**
Los algoritmos no cambian, porque sólo usan `getPeso()`. Pero **haversine en metros ya no es admisible**: hay que dividirla entre la velocidad máxima (h = hav / v_max) para que no sobreestime. ALT sigue siendo admisible porque se recalcula con los nuevos pesos.

**13. ¿Qué pasa si la heurística sobreestima?**
A\* puede devolver un camino que no es el óptimo. La prueba `haversineEsAdmisibleYConsistente` lo detectaría.

**14. ¿Qué diferencia hay entre admisible y consistente?**
Admisible: h(n) ≤ h\*(n). Consistente: h(u) ≤ w(u,v) + h(v). Consistente implica admisible y garantiza que un nodo cerrado nunca necesita reabrirse.

## Complejidad y diseño

**15. Complejidad de cada algoritmo** (ver la tabla 3 del reporte).
BFS y DFS: O(V + E). DLS: O(b^l). IDS: O(b^d) en tiempo y O(b·d) en espacio. A\* y Dijkstra: O((V + E) log V). Kruskal: O(E log E). Prim: O(E log V).

**16. ¿Por qué Prim y Kruskal dan el mismo peso aunque elijan aristas distintas?**
Con empates de peso puede haber varios MST, pero todos tienen el mismo peso mínimo (propiedad del corte). Por eso las pruebas comparan pesos con tolerancia 1e-6 y no las aristas.

**17. ¿Cuál conviene en el grafo completo, Kruskal o Prim?**
En grafos densos (E ≈ V²) Prim suele ganar, porque Kruskal ordena todas las aristas. Ver la figura de Kruskal contra Prim y la tabla 7 con nuestros números.

**18. ¿Por qué `PriorityQueue` y "borrado perezoso"?**
`PriorityQueue` de Java no tiene "disminuir clave". Se mete una entrada nueva con la prioridad mejorada, y al sacar una vieja se descarta (nodo ya cerrado). La cota sigue siendo O(E log V).

## Cambios en vivo que podría pedir el docente

**19. "Haz que BFS devuelva también los nodos a distancia exactamente k."**
En `alcanzables`, guardar `nivel[v]` y filtrar los nodos con `nivel[v] == k`. **"Cambia DFS iterativo para que explore los vecinos en el orden de la lista."** Hay que meterlos a la pila en orden inverso.

**20. Otros cambios probables y dónde se hacen:**
- *Contar los nodos podados por repetidos:* agregar un contador en el `else` del `if (!visitado[v])`.
- *A\* que pare en la primera de varias metas:* recibir un `boolean[] esMeta` y probar `esMeta[u]` al sacar.
- *Prim desde otra raíz:* cambiar el inicio del ciclo de raíces; el peso debe ser el mismo.
- *Kruskal sin rango, sólo con compresión:* quitar el `if` de rangos y comprobar que las pruebas siguen pasando (sólo cambia la eficiencia).
- *Usar otro R en el escenario B:* `ConstructorEscenarios.RADIO_B_METROS`. Con 700 m queda 1 componente.
- *Respetar `oneway`:* en `CargadorOSM`, leer `tags.oneway` y agregar arista dirigida. Hay que cambiar `Grafo` para que soporte aristas dirigidas, y entonces ALT deja de ser válida como está (pregunta 11).

## Consejos

- Cada integrante debe poder explicar **el código del otro**: revisen juntos cada algoritmo antes de la defensa.
- Tengan a la mano `mvn test` para mostrar que un cambio en vivo no rompe nada.
