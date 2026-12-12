# Prompts usados con IA

El PDF del proyecto pide declarar el uso de IA y listar los prompts. Herramienta: Claude Code (asistente en VS Code). Por regla del equipo, la IA **no escribe el cuerpo de los siete algoritmos** (BFS, DFS, DLS, IDS, A\*, Kruskal/UnionFind y Prim) ni el Dijkstra de ALT; sólo deja esqueletos, pseudocódigo, guías y pruebas.

| # | Fecha | Prompt (resumen fiel) | Qué hizo la IA |
|---|---|---|---|
| 1 | 2026-12-11 | Prompt inicial del proyecto (texto completo en `PROMPT_PROYECTO.md`): problemática #2 con MiBici, fuentes de datos, modelado en escenarios A/B/C, reparto, regla de integridad académica, estructura, fases 0 a 5 y estilo. También: "Usa la cuenta de GitHub de JavierCeti, no dejes rastro en los commits de Claude", con las instrucciones de `git init` y `remote` del repositorio `proyecto_final_dsa`. | Leyó el PDF, preguntó los nombres y el correo de git, inicializó el repo, verificó y descargó los datos (MiBici `nomenclatura_2026_10.csv`; OSM por una instancia alterna de Overpass porque la oficial bloqueó la IP), eligió el bbox y R = 500 m con mediciones, y escribió `propuesta.md`, `decisiones.md` y `descargar.sh`. Continúa con las fases 1 a 5. |
