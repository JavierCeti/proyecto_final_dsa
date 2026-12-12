# Guía: DLS (búsqueda en profundidad limitada)

**Responsable:** Integrante A (Javier Reynoso) · **Archivo:** `src/main/java/mx/edu/eda/proyecto/busqueda/DLS.java`
**Pruebas:** `BusquedaNoInformadaTest`, métodos `dls*`.

## 1. Idea

Es un DFS que **no baja más de L aristas** desde el origen. Responde: **¿hay ruta entre dos estaciones con a lo sumo L segmentos?** (escenario A). Tiene tres resultados posibles (Russell y Norvig, fig. 3.17):

| Estado | Significa |
|---|---|
| `SOLUCION` | Encontró un camino con ≤ L aristas. |
| `CORTE` | No lo encontró, **pero** alguna rama se cortó por llegar a profundidad L: con un L mayor quizá sí lo hay. |
| `FALLO` | No lo encontró y nada se cortó: exploró todo lo alcanzable, así que **no hay camino** con ningún L. |

Regla clave: cuando un nodo que **no** es meta llega a profundidad L, se marca `hubeCorte = true` y no se expande.

## 2. Control de estados repetidos: por qué no basta `visitado[]`

Con `visitado[]` de DFS normal, DLS **puede perder soluciones**. Ejemplo (es la prueba `dlsNoPierdeSolucionesPorEstadosRepetidos`):

```
Aristas en este orden: 0-1, 1-2, 0-2, 2-3        destino 3, L = 2
0: [1, 2]   1: [0, 2]   2: [1, 0, 3]   3: [2]
```

Con `visitado[]` pasa esto: 0 → 1 (prof. 1) → 2 (prof. 2 = L, **corte**, queda marcado). Al volver a 0, el vecino 2 ya está visitado y se salta. Resultado: CORTE, **mal**, porque 0-2-3 tiene 2 aristas.

**Solución:** guardar `mejorProfundidad[v]`, la menor profundidad con la que se ha llegado a v, y volver a entrar a v sólo si ahora llegamos con **menos** profundidad. Así 2 se reexplora desde 0 con profundidad 1, y luego 3 se alcanza con profundidad 2: SOLUCION [0, 2, 3].

## 3. Trazo a mano: DLS de 0 a 4 en el grafo de 6 nodos

```
0: [1, 2, 5]     1: [0, 2, 3]     2: [0, 1, 3, 5]
3: [1, 2, 4]     4: [3, 5]        5: [0, 2, 4]
```

**L = 1:**
```
rec(0, 0): no es meta, 0 < 1 → expandir
  rec(1, 1): prof = L → CORTE
  rec(2, 1): prof = L → CORTE
  rec(5, 1): prof = L → CORTE
Resultado: CORTE   (generados 4, expandidos 1)
```

**L = 2** (`mp` = mejorProfundidad):
```
rec(0,0)  mp[0]=0
  v=1: mp[1]=1 → rec(1,1)
     v=0: mp[0]=0 ≤ 2, se salta
     v=2: mp[2]=2 → rec(2,2): CORTE
     v=3: mp[3]=2 → rec(3,2): CORTE
  v=2: 1 < mp[2]=2 → mp[2]=1, padre 0 → rec(2,1)      ← se reexplora con menos profundidad
     v=0 y v=1 se saltan; v=3: 2 < mp[3]=2 no, se salta
     v=5: mp[5]=2 → rec(5,2): CORTE
  v=5: 1 < mp[5]=2 → mp[5]=1, padre 0 → rec(5,1)
     v=0 y v=2 se saltan
     v=4: mp[4]=2, padre 5 → rec(4,2): ¡META!
Resultado: SOLUCION [0, 5, 4]   (generados 8, expandidos 4)
```

**L = 0** con origen ≠ destino da CORTE; con origen = destino, SOLUCION `[origen]`.
**FALLO:** en el grafo desconectado de las pruebas, de 0 a 3 con L = 5, la componente {0, 1, 2} tiene profundidad máxima 2 < 5, nada se corta y no aparece 3: FALLO.

## 4. Errores típicos

1. **Confundir CORTE con FALLO.** Si al menos un nodo se cortó por el límite, el resultado es CORTE, aunque en realidad no exista camino.
2. **Usar `visitado[]` simple**, que pierde soluciones (sección 2).
3. **Revisar el límite antes que la meta.** Un nodo meta en profundidad exactamente L es SOLUCION, no CORTE.
4. **No dejar `estado`** en el resultado: las pruebas esperan que nunca sea `null`.
5. **Límite de expansiones:** si se rebasa, `setTerminado(false)` y estado CORTE.

## 5. Complejidad

| | Árbol de búsqueda |
|---|---|
| Tiempo | O(b^l) |
| Espacio | O(b·l) iterativa; O(l) recursiva |

*l* = límite. Es completo sólo si *d* ≤ *l*, y no es óptimo (puede devolver un camino de más aristas que BFS). Con `mejorProfundidad[]` el espacio extra es O(V), pero se evita el trabajo exponencial de reexplorar sin control en grafos con muchos ciclos, como la cuadrícula de calles del Centro.
