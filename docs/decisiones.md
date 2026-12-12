# Decisiones y cambios respecto al plan inicial

Cada decisión indica la fecha y su motivo.

## 2026-12-11. Fase 0

1. **Hay 470 estaciones, no de 300 a 360.** El archivo más reciente del portal es `nomenclatura_2026_10.csv` (enlace verificado: `https://www.mibici.net/site/assets/files/1118/nomenclatura_2026_10.csv`). Trae 470 estaciones (353 GDL, 102 ZPN y 15 TLQ), sin ids repetidos y con todas las coordenadas dentro del área metropolitana. Sus columnas reales son `id,name,latitude,longitude,dpcapacity`, en latin1.
2. **El portal de MiBici rechaza a `curl` sin encabezados (HTTP 406, Mod_Security).** `descargar.sh` envía `User-Agent`, `Accept` y `Referer` de navegador.
3. **overpass-api.de bloqueó de forma permanente la IP desde la que trabajamos.** Respondió "Your queries are permanently banned". Las instancias kumi.systems y private.coffee daban error de base de datos ese día. Usamos la instancia pública de **VK Maps** (`https://maps.mail.ru/osm/tools/overpass/api/interpreter`), que sirve los mismos datos de OSM (snapshot del 2026-12-12T01:17Z). `descargar.sh` permite cambiarla con la variable `OVERPASS_URL`. No hizo falta recurrir a BBBike ni a Geofabrik.
4. **Exclusiones adicionales en la consulta.** Además de `motorway`, `motorway_link`, `construction`, `proposed` y `footway` con `bicycle=no`, excluimos los valores de `highway` que no son vías por las que se circule: `abandoned`, `platform`, `bus_stop`, `elevator`, `corridor` (pasillos interiores), `services`, `rest_area` y `raceway`.
5. **bbox del escenario A: (20.667, −103.358, 20.683, −103.338)**, de unos 1.8 × 2.1 km en el Centro Histórico. La primera prueba, (20.665, −103.360, 20.685, −103.335), dio 5,473 nodos, demasiado cerca del tope de 6,000. El bbox elegido deja 4,368 nodos y 5,464 aristas en 9 componentes; la mayor tiene **4,332 nodos y 5,435 aristas**, así que se descartan 36 nodos. Contiene 47 estaciones.
6. **R = 500 m en el escenario B.** Con todas las estaciones, la distancia al vecino más cercano tiene mediana de 236 m y máximo de 586 m. Con R = 500 m quedan 1,415 aristas y **6 componentes** (409, 48, 9, 2, 1 y 1 estaciones). Con 450 m quedan 8, con 600 m 2 y con 700 m o más una sola. Elegimos 500 m porque cae dentro del rango propuesto (500–800 m), es una distancia corta y razonable para un "trayecto" de unos dos minutos en bici, y deja varias componentes para que DFS tenga qué encontrar.
7. **Ignoramos `oneway`.** En sentido contrario el ciclista puede bajarse y caminar con la bici, así que todas las aristas son no dirigidas. Esto además garantiza que ALT sea admisible, porque d(u,v) = d(v,u).
8. **Maven no está instalado en la máquina.** Se agrega Maven Wrapper (`./mvnw`) para que el proyecto compile con un solo comando sin instalar nada.

## 2026-12-11. Fase 1

9. **Anclaje de estaciones al bbox de la consulta.** Overpass devuelve las `way` completas, así que la red vial se sale del bbox. Al principio se anclaban las estaciones dentro del rectángulo de los nodos, y una quedó a 532 m de la calle más cercana (la detectó una prueba). Ahora sólo se anclan las estaciones dentro del bbox de la consulta (`BBOX_A`), y se descarta cualquiera que quede a más de 150 m de la red. Con los datos actuales se anclan las 47 y no se descarta ninguna.
10. **Componentes en el cargador.** Para recortar la red a la componente mayor, `ConstructorEscenarios` usa un recorrido por niveles privado y sencillo. Es infraestructura del cargador y no sustituye al BFS ni al DFS del equipo; las pruebas comparan su conteo con el del DFS.
11. **Colecciones.** Como en `src/main` sólo se permiten `ArrayList`, `HashMap`, `ArrayDeque` y `PriorityQueue`, los "conjuntos" se representan con `HashMap<..., Boolean>` o con arreglos `boolean[]`.
12. **Entorno de esta máquina:** `java` es el JRE 21 y `javac` es del JDK 17. Se compila con `JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64`. No es un cambio del proyecto.
