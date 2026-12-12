# Guía: DFS (búsqueda en profundidad), recursivo e iterativo

**Responsable:** Integrante B (Aldo Ricoy) · **Archivo:** `src/main/java/mx/edu/eda/proyecto/busqueda/DFS.java`
**Pruebas:** `BusquedaNoInformadaTest`, métodos `dfs*`, que corren para las dos versiones.

## 1. Idea

DFS avanza lo más profundo posible por una rama y sólo retrocede (*backtracking*) cuando no queda vecino sin visitar. Tiene dos versiones:

- **Recursiva:** la pila es la de llamadas de Java. Es corta de escribir, pero cada nivel consume pila: en el escenario A puede haber miles de niveles y saltar `StackOverflowError`. Por eso Surefire corre con `-Xss64m`, y para la App se recomienda `java -Xss64m …` o usarla sólo en el escenario B.
- **Iterativa:** pila explícita con `ArrayDeque` (`push`/`pop`).

**Control de estados repetidos:** con `visitado[]` cada nodo se expande una sola vez. Sin él, DFS da vueltas infinitas en cualquier ciclo.

En el proyecto responde: **¿cuántas componentes desconectadas tiene la red de estaciones (escenario B, R = 500 m) y cuáles son?** (`componentes`). Con los datos reales salen **6**.

## 2. Grafo de ejemplo

```
0: [1, 2, 5]     1: [0, 2, 3]     2: [0, 1, 3, 5]
3: [1, 2, 4]     4: [3, 5]        5: [0, 2, 4]
```

## 3. Trazos a mano: DFS de 0 a 4

### Versión recursiva (recorre los vecinos en el orden de la lista)

```
visitar(0) → vecino 1 no visitado
  visitar(1) → 0 visitado; vecino 2
    visitar(2) → 0 y 1 visitados; vecino 3
      visitar(3) → 1 y 2 visitados; vecino 4
        visitar(4) → ¡meta!
```
Camino **[0, 1, 2, 3, 4]**: 4 aristas, costo 7 + 10 + 11 + 6 = **34**. Profundidad máxima (frontera) 5 y 4 nodos expandidos. Es un camino válido, **pero no el más corto** (BFS da 2 aristas y A*, 20 m).

### Versión iterativa (se marca visitado al sacar de la pila)

| Paso | Pila (tope a la derecha) | pop | Acción | Pila después |
|---|---|---|---|---|
| 0 | [0] | | | |
| 1 | [0] | 0 | visita 0; mete 1, 2, 5 (padre 0) | [1, 2, 5] |
| 2 | [1, 2, 5] | 5 | visita 5; mete 2 (padre 5) y 4 (padre 5) | [1, 2, 2, 4] |
| 3 | [1, 2, 2, 4] | 4 | **meta** | |

Camino **[0, 5, 4]**: 2 aristas, costo 23. Como la pila es LIFO, se explora primero el **último** vecino de la lista; por eso el resultado difiere de la versión recursiva. Las dos son correctas.

### Componentes del grafo desconectado de las pruebas

Aristas 0-1, 1-2, 0-2, 3-4; el nodo 5 queda aislado.

```
s = 0: no visitado → recorrer: 0, 1, 2          → componente [0, 1, 2]
s = 1, 2: ya visitados
s = 3: no visitado → recorrer: 3, 4             → componente [3, 4]
s = 4: visitado
s = 5: no visitado → recorrer: 5                → componente [5]
Resultado: 3 componentes
```

## 4. Errores típicos

1. **Olvidar `visitado[]`.** El recorrido entra en un ciclo infinito (0 → 1 → 0 → …).
2. **Versión iterativa: marcar visitado al meter** y reconstruir con `padre[]`. Funciona, pero el orden ya no es un DFS "puro". Recomendamos marcar al sacar y descartar con `if (visitado[u]) continue;`.
3. **No terminar al encontrar la meta en la recursiva.** Hay que propagar el `true` hacia arriba, si no la búsqueda sigue de más.
4. **`StackOverflowError`** en el escenario A con la versión recursiva: ejecuta con `-Xss64m`.
5. **Que `componentes` deje nodos fuera** o los repita. La suma de los tamaños debe ser V (hay una prueba para eso).
6. **Límite de expansiones:** cuando `excedeLimite(expandidos)` sea verdadero, marca `setTerminado(false)` y detente. Lo usan los experimentos del escenario A.

## 5. Complejidad

| | Con control de repetidos (grafo) | Árbol de búsqueda (R&N) |
|---|---|---|
| Tiempo | O(V + E) | O(b^m) |
| Espacio | O(V) | O(b·m) en la iterativa; O(m) en la recursiva |

*m* = profundidad máxima del árbol. DFS **no es óptimo**; con control de repetidos sí es completo en grafos finitos. Para contar componentes conviene, porque cada nodo y cada arista se tocan una vez: O(V + E).
