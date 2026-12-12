# Guion del video de demostración (máximo 5:00)

**Formato:** captura de pantalla con voz, en 1080p. Los dos integrantes hablan aproximadamente la mitad del tiempo cada uno.
**Antes de grabar:** `./mvnw -q -DskipTests package`, tener abiertos la terminal, geojson.io con los mapas, las gráficas PNG y el repositorio en GitHub. Hacer un ensayo con cronómetro.

| Tiempo | Quién | En pantalla | Qué se dice (guía, no leer literal) |
|---|---|---|---|
| 0:00–0:25 | Javier | Título y mapa de estaciones MiBici en geojson.io | "Somos Javier y Aldo. Elegimos la problemática 2: la red de ciclovías entre estaciones de MiBici en Guadalajara. Queremos saber cómo ir de una estación a otra por las calles y cuál sería el trazo de ciclovía más corto que las conecte a todas." |
| 0:25–1:05 | Aldo | `docs/propuesta.md`, tabla de escenarios; terminal con la opción 1 (cargar) | "Usamos datos reales: 470 estaciones del portal de datos abiertos de MiBici y la red vial de OpenStreetMap descargada con Overpass. Armamos tres grafos: A, la red vial del Centro, con 4,332 nodos y 5,435 aristas en metros; B, estaciones unidas si están a 500 metros o menos; y C, el grafo completo de estaciones." Mostrar la salida de la carga con los conteos. |
| 1:05–1:50 | Javier | Menú: opción 3 (BFS) y opción 7 (DLS) con dos estaciones | "BFS da la ruta con menos segmentos; reconstruimos el camino con un arreglo de padres. DLS responde si hay ruta con a lo sumo L segmentos: con L = d dice SOLUCIÓN y con L = d − 1, CORTE. FALLO aparece cuando no hay camino." Mostrar los dos casos. |
| 1:50–2:30 | Aldo | Opción 5 (componentes, recursivo e iterativo), opción 8 (IDS) y mapa `componentes_b.geojson` | "DFS, recursivo e iterativo con pila, cuenta las componentes de la red de estaciones: 6 con R = 500 m. En el mapa se ven las zonas aisladas. IDS repite DLS con límites crecientes: encuentra lo mismo que BFS con memoria lineal, pero vean cuántos nodos genera en la última iteración." |
| 2:30–3:20 | Javier y Aldo | Opción 9 (A\* con las tres heurísticas) y mapa `rutas_par*.geojson`; gráfica `heuristicas_a_estrella.png` | J: "A\* encuentra la ruta más corta en metros. Las tres variantes dan el mismo costo, pero no expanden lo mismo." A: "Haversine es admisible porque ninguna ruta mide menos que la línea recta. ALT usa 8 landmarks y la desigualdad del triángulo, y en total expande 15.6 veces menos nodos que Dijkstra, y 3.4 veces menos que haversine." |
| 3:20–4:00 | Aldo y Javier | Opción 10 (Kruskal y Prim), mapa `mst_estaciones.geojson` y gráfica `kruskal_vs_prim.png` | A: "Prim, con montículo, clave y padre." J: "Kruskal, con nuestro Union-Find con unión por rango y compresión de caminos. Los dos dan el mismo peso, 126.63 km, y en el grafo completo de 470 estaciones Prim es 6.6 veces más rápido porque Kruskal ordena 110 mil aristas." |
| 4:00–4:35 | Javier | Gráficas `expandidos.png` y `tiempo.png` | "Con 12 pares y 30 repeticiones: primero, IDS genera una mediana de 22 veces los nodos de BFS, más que el b/(b−1) clásico, porque en una red con ciclos cada iteración reexplora muchos caminos; a cambio su frontera es de 23 contra 126. Segundo, BFS encuentra el camino de menos aristas, pero mide una mediana de 17% más que el óptimo de A\*." |
| 4:35–5:00 | Aldo | `./mvnw clean verify` en verde; README y `docs/prompts_ia.md` | "Tenemos 61 pruebas JUnit con casos borde y validación contra JGraphT sólo en pruebas. El README explica cómo compilar y ejecutar, y declaramos el uso de IA con la lista de prompts. Gracias." |

## Recomendaciones

- No mostrar código línea por línea: la defensa en clase es para eso.
- Usar el mismo par de estaciones en BFS, DLS y A\* para comparar (p. ej. el par 5 de `pares.csv`).
- Antes de grabar, verificar que todo sale en menos de 5:00. Si sobra tiempo, quitar la parte de DLS.
