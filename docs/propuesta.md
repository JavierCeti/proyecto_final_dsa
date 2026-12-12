# Propuesta: Red de ciclovías entre estaciones de MiBici (Guadalajara)

**Materia:** Estructuras de Datos y Algoritmia. Proyecto en equipo: búsqueda y algoritmos voraces en Java.
**Equipo:** Javier Reynoso (Integrante A) y Aldo Ricoy (Integrante B).
**Problemática elegida:** #2, "Red de ciclovías entre estaciones de bicicleta compartida".

## 1. Problemática

MiBici es el sistema de bicicleta pública del Área Metropolitana de Guadalajara, con 470 estaciones en Guadalajara (GDL), Zapopan (ZPN) y Tlaquepaque (TLQ). Un usuario necesita saber cómo llegar en bicicleta de una estación a otra por las calles reales, y el gobierno municipal necesita decidir dónde trazar ciclovías que conecten todas las estaciones con la menor longitud posible. Modelamos ambas preguntas como problemas de grafos y comparamos con datos reales siete algoritmos que implementamos nosotros mismos.

## 2. Fuentes de datos (reales y citadas)

| Fuente | Enlace | Archivo | Descarga |
|---|---|---|---|
| Estaciones MiBici (datos abiertos) | https://www.mibici.net/es/datos-abiertos/ | `nomenclatura_2026_10.csv` (latin1; columnas `id, name, latitude, longitude, dpcapacity`; 470 estaciones) | 2026-12-11 |
| Red vial de OpenStreetMap (© colaboradores de OSM, licencia ODbL) | Overpass API, instancia https://maps.mail.ru/osm/tools/overpass/api/interpreter | `red_vial_centro_gdl.json` (snapshot OSM 2026-12-12T01:17Z) | 2026-12-11 (hora de Guadalajara) |

La consulta Overpass está en `datos/consulta_overpass.txt` y `datos/descargar.sh` vuelve a descargar ambos archivos.

## 3. Modelado como grafos

| Escenario | Nodos | Aristas | Peso |
|---|---|---|---|
| **A. Red vial (principal)** | Nodos OSM de calles transitables en bici dentro del bbox del Centro de Guadalajara (20.667, −103.358, 20.683, −103.338), componente conexa mayor: **4,332 nodos** | Cada segmento de una `way` entre dos nodos consecutivos, no dirigido: **5,435 aristas** | Longitud en metros (haversine) |
| **B. Red de estaciones** | Las 470 estaciones MiBici | Une dos estaciones si están a ≤ R = 500 m (un "trayecto") | Distancia en metros |
| **C. Grafo completo** | Las 470 estaciones (y submuestras de 100 y 200) | Todas contra todas (110,215 aristas con n = 470) | Distancia haversine en metros |

- En el escenario A ignoramos `oneway`: en contrasentido el ciclista puede bajarse y caminar con la bici por la banqueta. Las 47 estaciones que caen dentro del bbox se **anclan** al nodo vial más cercano, así cada búsqueda va "de estación a estación".
- En el escenario B, R = 500 m deja 6 componentes (de 409, 48, 9, 2, 1 y 1 estaciones). Con R ≥ 700 m todo queda conectado y DFS ya no tendría nada que encontrar.
- Recortamos los datos a una zona, pero no inventamos ninguno.

## 4. Preguntas que responderá el proyecto

1. **BFS:** ¿qué estaciones son alcanzables desde una estación con a lo sumo *k* trayectos (B)? ¿Cuál es el camino con menos segmentos de calle entre dos estaciones (A)?
2. **DFS (recursivo e iterativo):** ¿cuántas componentes desconectadas tiene la red de estaciones con R = 500 m y cuáles son (B)?
3. **DLS e IDS:** ¿hay ruta entre dos estaciones con a lo sumo *L* segmentos (SOLUCIÓN, FALLO o CORTE)? ¿Cuántos nodos genera IDS en cada iteración comparado con BFS (A)?
4. **A\*:** ¿cuál es la ruta más corta en metros entre dos estaciones sobre la red vial, y cuántos nodos ahorra la heurística ALT (landmarks) frente a la haversine y frente a h = 0 (Dijkstra)?
5. **Kruskal y Prim:** ¿cuál es el trazo de ciclovía de longitud mínima que conecta todas las estaciones, y cuál de los dos algoritmos es más rápido en un grafo completo de 100, 200 y 470 nodos?

## 5. Reparto del trabajo

| Integrante | Búsqueda no informada | Voraz | A* | Otros |
|---|---|---|---|---|
| **A: Javier Reynoso** | BFS, DLS | Kruskal (con UnionFind propio) | `AEstrella` | Revisa el código de B |
| **B: Aldo Ricoy** | DFS (recursivo e iterativo), IDS | Prim (montículo con clave y padre) | `Heuristica`, `HeuristicaHaversine`, `HeuristicaALT` (con su Dijkstra) | Revisa el código de A |

Los dos comparten el cargador de datos, los experimentos, el reporte y el video. Cada uno hace commits propios cada semana.

**Tecnología:** Java 17+, Maven, JUnit 5 y Jackson (lectura de JSON). Sin bibliotecas de grafos en `src/main`; JGraphT sólo en las pruebas.
