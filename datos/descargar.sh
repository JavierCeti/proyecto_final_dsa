#!/usr/bin/env bash
# Vuelve a descargar los datos crudos del proyecto en datos/crudos/.
#
# Uso:   ./datos/descargar.sh
# Variables opcionales:
#   OVERPASS_URL  instancia de Overpass a usar
#                 (por defecto la de VK Maps, porque overpass-api.de
#                 bloqueó la IP con la que se hizo la descarga original).
#
# Nota: OpenStreetMap cambia todos los días. Si vuelves a descargar,
# el número de nodos y aristas puede variar un poco respecto al reporte.
set -euo pipefail

DIR="$(cd "$(dirname "$0")" && pwd)"
CRUDOS="$DIR/crudos"
mkdir -p "$CRUDOS"

# El portal de MiBici (Mod_Security) rechaza peticiones sin encabezados de navegador.
UA="Mozilla/5.0 (X11; Linux x86_64; rv:128.0) Gecko/20100101 Firefox/128.0"

# 1) Estaciones MiBici (nomenclatura, codificación latin1)
MIBICI_URL="https://www.mibici.net/site/assets/files/1118/nomenclatura_2026_10.csv"
echo "Descargando estaciones MiBici..."
curl -fsSL --compressed -A "$UA" \
  -H "Accept: text/csv,*/*;q=0.8" \
  -H "Referer: https://www.mibici.net/es/datos-abiertos/" \
  "$MIBICI_URL" -o "$CRUDOS/nomenclatura_2026_10.csv"

# 2) Red vial de OpenStreetMap vía Overpass
OVERPASS_URL="${OVERPASS_URL:-https://maps.mail.ru/osm/tools/overpass/api/interpreter}"
echo "Descargando red vial OSM desde $OVERPASS_URL ..."
curl -fsS --data-urlencode "data@$DIR/consulta_overpass.txt" \
  "$OVERPASS_URL" -o "$CRUDOS/red_vial_centro_gdl.json"

if grep -q '"error"' "$CRUDOS/red_vial_centro_gdl.json" 2>/dev/null \
   || ! grep -q '"elements"' "$CRUDOS/red_vial_centro_gdl.json"; then
  echo "ERROR: Overpass no devolvió datos válidos. Prueba con otra instancia:" >&2
  echo "  OVERPASS_URL=https://overpass-api.de/api/interpreter ./datos/descargar.sh" >&2
  exit 1
fi

date -u +"%Y-%m-%dT%H:%M:%SZ" > "$CRUDOS/FECHA_DESCARGA.txt"
echo "Listo. Archivos en $CRUDOS"
ls -l "$CRUDOS"
