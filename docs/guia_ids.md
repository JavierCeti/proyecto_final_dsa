# Guía: IDS (profundidad iterativa)

**Responsable:** Integrante B (Aldo Ricoy) · **Archivo:** `src/main/java/mx/edu/eda/proyecto/busqueda/IDS.java`
**Pruebas:** `BusquedaNoInformadaTest`, métodos `ids*`. **Depende de `DLS`**, que hace el Integrante A: acuerden primero el comportamiento de DLS (las pruebas `dls*` lo fijan).

## 1. Idea

IDS llama a DLS con L = 0, 1, 2, … y se detiene en la primera `SOLUCION` (o en `FALLO`, porque subir L ya no ayuda). Combina lo mejor de los dos:

- Como **BFS**: encuentra el camino con **menos aristas**, porque prueba primero los límites pequeños.
- Como **DFS**: usa poca memoria, O(b·d).

El precio es repetir el trabajo de los niveles de arriba en cada iteración. En el proyecto se mide eso: **nodos generados por iteración** (`generadosPorIteracion`) comparados con los generados por BFS, en el escenario A.

## 2. Trazo a mano: IDS de 0 a 4 en el grafo de 6 nodos

Con los trazos de DLS de `guia_dls.md`:

| Iteración | L | Estado DLS | Generados en la iteración | Acumulado |
|---|---|---|---|---|
| 1 | 0 | CORTE (0 no es meta y prof = 0 = L) | 1 | 1 |
| 2 | 1 | CORTE | 4 | 5 |
| 3 | 2 | **SOLUCION** [0, 5, 4] | 8 | 13 |

`generadosPorIteracion = [1, 4, 8]`, con 3 elementos (d + 1, porque d = 2). BFS generó **6** nodos para el mismo problema; IDS, **13** en total. Con *b* = 2.5 el sobrecosto teórico es b/(b−1) ≈ 1.7×; en grafos pequeños pesa más la constante.

**FALLO:** en el grafo desconectado, de 0 a 3, L = 0 y L = 1 dan CORTE; L = 2 ya explora toda la componente {0, 1, 2}. ¿Se corta algo con L = 2? El nodo 2 llega por 0-1-2 en prof. 2 = L, así que hay corte; L = 3 ya no corta nada y da **FALLO**, e IDS se detiene.
**CORTE:** si `profundidadMaxima` es menor que la profundidad de la solución (camino 0-…-5 de 5 aristas con máximo 3), IDS termina con CORTE tras 4 iteraciones (L = 0..3).

## 3. Errores típicos

1. **Reescribir DLS dentro de IDS.** El PDF pide que IDS se construya **sobre** DLS: crea `new DLS(L)` en cada vuelta.
2. **Seguir iterando tras un FALLO.** Ningún L mayor lo arreglará.
3. **No acumular** los expandidos y generados de todas las iteraciones (el total) y, aparte, no guardar la lista por iteración.
4. **Ciclo sin fin** si no hay solución y DLS nunca da FALLO: por eso existe `profundidadMaxima`.
5. **Límite de expansiones:** pásale a cada DLS lo que queda del presupuesto, y si una iteración no terminó, detén IDS con `setTerminado(false)`.

## 4. Complejidad

| | Árbol de búsqueda |
|---|---|
| Tiempo | O(b^d): (d+1)·1 + d·b + (d−1)·b² + … + 1·b^d |
| Espacio | O(b·d) |

Es **completo** y **óptimo en número de aristas**, como BFS. En el escenario A, el número de generados en la última iteración domina la suma, y eso se debe ver en las gráficas.
