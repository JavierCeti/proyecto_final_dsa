# proyecto_final_dsa: Red de ciclovías entre estaciones MiBici

Proyecto en equipo de **Estructuras de Datos y Algoritmia**. Modelamos con grafos la red vial del Centro de Guadalajara (OpenStreetMap) y las 470 estaciones de MiBici, e implementamos desde cero BFS, DFS, DLS, IDS, A\*, Kruskal y Prim en Java.

> README inicial. Se completa en la Fase 5.

## Requisitos

- **JDK 17 o superior.** `JAVA_HOME` debe apuntar a un JDK, no a un JRE.
- No hace falta instalar Maven: el proyecto trae Maven Wrapper (`./mvnw`).

## Compilar y probar

```bash
./mvnw clean verify
```

## Ejecutar

```bash
./mvnw -q exec:java
# o bien
./mvnw -q -DskipTests package && java -jar target/proyecto-mibici-1.0-SNAPSHOT.jar
```

## Datos

```bash
./datos/descargar.sh      # vuelve a descargar los crudos en datos/crudos/
```

| Fuente | Archivo | Fecha de descarga |
|---|---|---|
| MiBici, datos abiertos: https://www.mibici.net/es/datos-abiertos/ | `nomenclatura_2026_10.csv` | 2026-12-11 |
| OpenStreetMap (© colaboradores de OSM, ODbL) vía Overpass API | `red_vial_centro_gdl.json` | 2026-12-11 |

## Equipo

- **Integrante A:** Javier Reynoso
- **Integrante B:** Aldo Ricoy

## Uso de IA

Ver [docs/prompts_ia.md](docs/prompts_ia.md).
