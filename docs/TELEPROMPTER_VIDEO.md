# TELEPROMPTER + GUÍA PASO A PASO — Video 5 min

> **Imprime esto o tenlo en segunda pantalla. Lee lo que está en **negrita cursiva**; lo demás son acciones que haces en pantalla.**

---

## 🎬 PREPARACIÓN (antes de grabar)

```bash
cd C:\Users\aldik\OneDrive\Documentos\Workspace\proyecto_final_dsa-entrega-final
./mvnw -q -DskipTests package
```
- Abre **terminal** (PowerShell o CMD) en esa carpeta
- Abre **geojson.io** en navegador (4 pestañas lista: rutas_par5.geojson, mst_estaciones.geojson, componentes_b.geojson, alcanzables_b_k3.geojson)
- Abre **visores de imagen** con: heuristicas_a_estrella.png, kruskal_vs_prim.png, expandidos.png
- Abre **GitHub repo** en otra pestaña
- **Micrófono ok**, fuente terminal ≥ 14 pt, 1080p

---

## 🎥 GRABACIÓN — 5:00 exactos

---

### 0:00–0:25 | INTRO (Javier)
**Pantalla:** GitHub repo → geojson.io con `rutas_par5.geojson` cargado (arrastra el archivo)

> ***"Somos Javier Reynoso y Aldo Ricoy. Estructuras de Datos y Algoritmia. Problemática 2: red de ciclovías MiBici en Guadalajara. Tres preguntas: ¿cómo ir entre estaciones por calles reales? ¿Qué estaciones alcanzo en k trayectos? ¿Cuál es el trazo mínimo que conecta las 470 estaciones?"***

**Acción:** Muestra el mapa con 6 rutas de colores (cada color = un algoritmo).

---

### 0:25–0:55 | DATOS Y ESCENARIOS (Aldo)
**Pantalla:** Terminal → ejecuta la app

```bash
./mvnw -q compile exec:java
```

> ***"Datos reales: 470 estaciones MiBici (CSV) y red vial OpenStreetMap (Overpass). Tres grafos:"***

**Escribe en terminal:**
```
1          ← Cargar datos
```
> ***"Escenario A: red vial, 4 332 nodos, 5 435 aristas, 47 estaciones ancladas. Escenario B: estaciones a ≤ 500 m, 6 componentes. Escenario C: grafo completo, 110 mil aristas."***

**Escribe:**
```
2          ← Mostrar estadísticas
```
> ***"Aquí ves los conteos exactos. Mínimos del enunciado cumplidos."***

**Escribe:**
```
0          ← Salir (para reiniciar limpio)
```

---

### 0:55–1:35 | BFS + DLS (Javier)
**Pantalla:** Terminal → vuelve a abrir app

```bash
./mvnw -q compile exec:java
```

**Escribe:**
```
1          ← Cargar
3          ← BFS ruta menos segmentos
```
**Estación origen:** `GDL-025`  (Enter)
**Estación destino:** `GDL-076`  (Enter)

> ***"BFS: ruta con menos segmentos (37 aristas). Usa cola y array padre para reconstruir. 1 164 nodos expandidos."***

**Acción:** Anota mentalmente: **profundidad = 37** (aristas del camino).

**Escribe:**
```
7          ← DLS
```
**Límite L:** `37`  (Enter)

> ***"DLS con L = profundidad de BFS → SOLUCIÓN. Encuentra ruta."***

**Escribe:**
```
7          ← DLS otra vez
```
**Límite L:** `36`  (Enter)

> ***"DLS con L = 36 → CORTE. La meta está a 37, así que con 36 se corta y avisa que con más profundidad sí hay camino."***

---

### 1:35–2:15 | DFS COMPONENTES + IDS (Aldo)
**Pantalla:** Terminal (app abierta)

**Escribe:**
```
5          ← DFS componentes
```
**¿Recursiva?** `s`  (Enter)

> ***"DFS recursiva e iterativa. 6 componentes con R = 500 m: 409, 48, 9, 2, 1, 1 estaciones."***

**Acción:** Cambia a pestaña geojson.io `componentes_b.geojson` → muestra colores por componente.

**Escribe:**
```
8          ← IDS
```
**Profundidad máx:** `111`  (Enter)  (3 × 37)

> ***"IDS repite DLS con límites crecientes. Mismo camino que BFS, memoria lineal. Pero genera 22× más nodos que BFS por reexplorar en ciclos. Frontera: 23 vs 126."***

---

### 2:15–3:15 | A* TRES HEURÍSTICAS (Javier + Aldo)
**Pantalla:** Terminal

**Escribe:**
```
9          ← A* tres heurísticas
```
**Origen:** `GDL-025` → **Destino:** `GDL-076`

> ***"A* busca ruta más corta en metros. Tres heurísticas, mismo costo óptimo: 1 465 m, 37 aristas."***

**Lee en voz alta lo que sale:**
```
A*-cero:      2 289 expandidos  (Dijkstra)
A*-haversine:   430 expandidos  (4.6× menos)
A*-ALT-8:       101 expandidos  (15.6× menos)
```

**Aldo interviene:**
> ***"Haversine es admisible: línea recta nunca supera ruta real. ALT usa 8 landmarks geométricos, precalcula 8 Dijkstra en 31 ms. Máximo de cotas inferiores sigue siendo cota inferior."***

**Acción:** Cambia a geojson.io `rutas_par5.geojson` → click en cada línea → muestra propiedades (algoritmo, costo, expandidos).

**Acción:** Muestra gráfica `heuristicas_a_estrella.png` (barras de expandidos).

---

### 3:15–4:00 | KRUSKAL vs PRIM (Aldo + Javier)
**Pantalla:** Terminal

**Escribe:**
```
10         ← Kruskal y Prim
```

> ***"Trazo mínimo de ciclovía conectando 470 estaciones. Ambos 126.63 km."***

**Lee resultados:**
```
Kruskal: 34.9 ms  (ordena 110 mil aristas, Union-Find rango+compresión)
Prim:     5.3 ms  (montículo, clave, padre, borrado perezoso)
```

**Javier:**
> ***"Prim 6.6× más rápido en grafo denso. Kruskal gana en dispersos. Validados contra JGraphT."***

**Acción:** geojson.io `mst_estaciones.geojson` → muestra malla completa.

**Acción:** Gráfica `kruskal_vs_prim.png`.

---

### 4:00–4:35 | RESULTADOS EXPERIMENTOS (Javier)
**Pantalla:** Gráficas `expandidos.png` y `tiempo.png`

> ***"12 pares, 30 repeticiones, mediana. IDS genera 22× nodos de BFS (teoría dice 1.3×; aquí más por ciclos). BFS minimiza segmentos pero rutas 17% más largas que A*. DLS: L=d SOLUCIÓN 12/12, L=d−1 CORTE 12/12."***

---

### 4:35–5:00 | CIERRE (Aldo)
**Pantalla:** Terminal → `./mvnw clean verify` (tests verdes) → GitHub repo → `docs/prompts_ia.md`

> ***"61 tests JUnit 5, casos borde, JGraphT solo en test. README con cómo compilar y ejecutar. Uso de IA declarado en prompts_ia.md. Repo: github.com/JavierCeti/proyecto_final_dsa. ¡Gracias!"***

**Acción:** Pantalla final con URL del repo.

---

## 🎮 COMANDOS RÁPIDOS PARA COPIAR-PEGAR EN TERMINAL

```bash
# Compilar y ejecutar menú
./mvnw -q compile exec:java

# Solo compilar (para tests)
./mvnw clean verify

# Correr experimentos completos (tarda ~1 min)
./mvnw -q -DskipTests package
java -cp "target/classes;target/lib/*" mx.edu.eda.proyecto.experimentos.Experimento --reps 30 --calentamiento 5 --limite 2000000 --semilla 2026

# Generar gráficas (requiere Python + matplotlib)
pip install matplotlib
python scripts/graficas.py
python scripts/mapas.py
```

---

## 📍 ESTACIONES DEMO (usar estas en BFS, DLS, A*)

| Par | Origen | Destino | Profundidad BFS |
|-----|--------|---------|-----------------|
| **5 (usar este)** | `GDL-025` | `GDL-076` | **37** |
| 1 (corto) | `GDL-001` | `GDL-009` | ~15 |
| 9 (largo) | `GDL-012` | `GDL-067` | ~55 |

> **Tip:** Si dejas vacío el campo estación → muestra lista (máx 60). Busca por `GDL-` o parte del nombre (`degollado`, `minerva`, etc.).

---

## ⌨️ MENÚ DE LA APP (referencia rápida)

```
 1. Cargar datos
 2. Mostrar estadísticas
 3. BFS: ruta menos segmentos (A)
 4. BFS: alcanzables k trayectos (B)
 5. DFS: componentes (B)
 6. DFS: una ruta (A)
 7. DLS: ¿ruta con ≤ L segmentos? (A)
 8. IDS: ruta menos segmentos, nodos/iter (A)
 9. A*: 3 heurísticas, compara (A)
10. Kruskal + Prim: MST (C)
11. Correr experimentos completos
12. Exportar GeoJSON lo último
 0. Salir
```

---

## ⏱️ CRONÓMETRO MENTAL

| Sección | Inicio | Fin | Duración |
|---------|--------|-----|----------|
| Intro | 0:00 | 0:25 | 25" |
| Datos | 0:25 | 0:55 | 30" |
| BFS+DLS | 0:55 | 1:35 | 40" |
| DFS+IDS | 1:35 | 2:15 | 40" |
| A* | 2:15 | 3:15 | 60" |
| Voraces | 3:15 | 4:00 | 45" |
| Experimentos | 4:00 | 4:35 | 35" |
| Cierre | 4:35 | 5:00 | 25" |
| **Total** | | | **5:00** |

---

## 🚨 SI TE PASAS DE TIEMPO — RECORTES RÁPIDOS

1. **Quita DLS** (ahorra 20") → salta de BFS directo a DFS
2. **Une A* en una sola voz** (ahorra 20") → no alternes Javier/Aldo
3. **Solo una gráfica experimentos** (ahorra 15") → `expandidos.png` basta
4. **Cierre 15"** → solo repo + gracias

---

## ✅ CHECKLIST SEGUNDO DE GRABAR

- [ ] Terminal: `./mvnw -q -DskipTests package` ya corrido (JAR listo)
- [ ] 4 pestañas geojson.io abiertas y cargadas
- [ ] 3 gráficas PNG abiertas en visor
- [ ] GitHub repo abierto
- [ ] Micrófono probado
- [ ] Este papel / segunda pantalla visible
- [ ] Agua al lado

---

**¡Ánimo! Tienes el control total. Si te trabas: "editamos en post" y sigues. 🎬**