#!/usr/bin/env python3
"""Dibuja como PNG los mapas GeoJSON de resultados/ (para el reporte y el README).

Uso (desde la raíz del proyecto, después de correr Experimento):
    python3 scripts/mapas.py

Produce:
    resultados/mapa_rutas_parN.png   red vial en gris + ruta de cada algoritmo
    resultados/mapa_componentes_b.png estaciones coloreadas por componente (R = 500 m)
    resultados/mapa_mst.png           trazo mínimo de ciclovía entre las 470 estaciones

Para explorarlos de forma interactiva, abre los .geojson en https://geojson.io.
"""
import json
import math
from pathlib import Path

import matplotlib

matplotlib.use("Agg")
import matplotlib.pyplot as plt  # noqa: E402

RES = Path("resultados")
OSM = Path("datos/crudos/red_vial_centro_gdl.json")
TINTA, TINTA_2, GRIS = "#191919", "#666666", "#c9c9c9"

# Orden en que se dibujan las rutas y estilo de cada una (color de la paleta validada + trazo)
ESTILOS = {
    "BFS": ("#257de0", "-", 3.0),
    "DFS-iterativo": ("#ee7fac", ":", 1.2),
    "DFS-recursivo": ("#6a4ce2", ":", 1.2),
    "IDS": ("#00b894", "--", 2.0),
    "A*-cero": ("#f47230", "-", 5.0),
    "A*-haversine": ("#f2a600", "--", 2.5),
    "A*-ALT-8": ("#008a17", ":", 2.0),
}


def red_vial(ax):
    datos = json.loads(OSM.read_text(encoding="utf-8"))
    coords = {e["id"]: (e["lon"], e["lat"]) for e in datos["elements"] if e["type"] == "node"}
    for e in datos["elements"]:
        if e["type"] == "way":
            pts = [coords[n] for n in e["nodes"] if n in coords]
            if len(pts) > 1:
                ax.plot([p[0] for p in pts], [p[1] for p in pts], color=GRIS, linewidth=0.5, zorder=1)


def preparar(ax, titulo):
    ax.set_aspect(1 / math.cos(math.radians(20.67)))
    ax.set_xticks([])
    ax.set_yticks([])
    for lado in ax.spines.values():
        lado.set_visible(False)
    ax.set_title(titulo, loc="left", color=TINTA, fontsize=11)
    ax.text(1, -0.02, "© colaboradores de OpenStreetMap · MiBici datos abiertos", transform=ax.transAxes,
            ha="right", va="top", fontsize=7, color=TINTA_2)


def mapa_rutas(archivo):
    gj = json.loads(archivo.read_text(encoding="utf-8"))
    fig, ax = plt.subplots(figsize=(8, 7.5))
    red_vial(ax)
    lineas = {f["properties"]["algoritmo"]: f for f in gj["features"] if f["geometry"]["type"] == "LineString"}
    xs_ruta, ys_ruta = [], []
    for alg, (color, trazo, ancho) in ESTILOS.items():
        f = lineas.get(alg)
        if not f:
            continue
        c = f["geometry"]["coordinates"]
        p = f["properties"]
        ax.plot([x for x, _ in c], [y for _, y in c], color=color, linestyle=trazo, linewidth=ancho, zorder=3,
                solid_capstyle="round", label=f"{alg}: {p['costo_m']:,.0f} m, {p['aristas']} aristas")
        if not alg.startswith("DFS"):
            xs_ruta += [x for x, _ in c]
            ys_ruta += [y for _, y in c]
    for f in gj["features"]:
        if f["geometry"]["type"] == "Point":
            x, y = f["geometry"]["coordinates"]
            ax.scatter([x], [y], s=70, color=TINTA, edgecolor="white", linewidth=2, zorder=5)
            ax.annotate(f["properties"]["nombre"], (x, y), xytext=(6, 6), textcoords="offset points", fontsize=7,
                        color=TINTA, zorder=6)
    # Encuadre en las rutas buenas (los DFS se salen por toda la red)
    if xs_ruta:
        mx = (max(xs_ruta) - min(xs_ruta)) * 0.35 + 0.002
        my = (max(ys_ruta) - min(ys_ruta)) * 0.35 + 0.002
        ax.set_xlim(min(xs_ruta) - mx, max(xs_ruta) + mx)
        ax.set_ylim(min(ys_ruta) - my, max(ys_ruta) + my)
    preparar(ax, f"Rutas por algoritmo - {archivo.stem.replace('rutas_', '').replace('par', 'par ')}")
    ax.legend(loc="upper center", bbox_to_anchor=(0.5, -0.05), ncol=2, frameon=False, fontsize=8)
    salida = RES / f"mapa_{archivo.stem}.png"
    fig.savefig(salida, dpi=150, bbox_inches="tight")
    plt.close(fig)
    print("  ", salida)


def mapa_componentes():
    archivo = RES / "componentes_b.geojson"
    if not archivo.exists():
        return
    gj = json.loads(archivo.read_text(encoding="utf-8"))
    fig, ax = plt.subplots(figsize=(8, 8))
    for f in gj["features"]:
        if f["geometry"]["type"] == "LineString":
            c = f["geometry"]["coordinates"]
            ax.plot([c[0][0], c[1][0]], [c[0][1], c[1][1]], color=GRIS, linewidth=0.6, zorder=1)
    grupos = {}
    for f in gj["features"]:
        if f["geometry"]["type"] == "Point":
            p = f["properties"]
            grupos.setdefault((p["componente"], p["marker-color"], p["tamano_componente"]), []).append(
                f["geometry"]["coordinates"])
    for (comp, color, tam), pts in sorted(grupos.items()):
        ax.scatter([x for x, _ in pts], [y for _, y in pts], s=22 if tam > 5 else 60, color=color,
                   edgecolor="white", linewidth=1, zorder=3, label=f"Componente {comp}: {tam} estaciones")
        if tam <= 9:
            x = sum(p[0] for p in pts) / len(pts)
            y = sum(p[1] for p in pts) / len(pts)
            ax.annotate(f"C{comp}", (x, y), xytext=(7, -3), textcoords="offset points", fontsize=8, color=TINTA)
    preparar(ax, "Escenario B: componentes con R = 500 m (DFS)")
    ax.legend(loc="upper center", bbox_to_anchor=(0.5, -0.04), ncol=2, frameon=False, fontsize=8)
    fig.savefig(RES / "mapa_componentes_b.png", dpi=150, bbox_inches="tight")
    plt.close(fig)
    print("  ", RES / "mapa_componentes_b.png")


def mapa_mst():
    archivo = RES / "mst_estaciones.geojson"
    if not archivo.exists():
        return
    gj = json.loads(archivo.read_text(encoding="utf-8"))
    fig, ax = plt.subplots(figsize=(8, 8))
    total = 0.0
    for f in gj["features"]:
        if f["geometry"]["type"] == "LineString":
            c = f["geometry"]["coordinates"]
            total += f["properties"]["peso_m"]
            ax.plot([c[0][0], c[1][0]], [c[0][1], c[1][1]], color="#257de0", linewidth=1.4, zorder=2)
    pts = [f["geometry"]["coordinates"] for f in gj["features"] if f["geometry"]["type"] == "Point"]
    ax.scatter([x for x, _ in pts], [y for _, y in pts], s=10, color="#f47230", edgecolor="white", linewidth=0.5,
               zorder=3)
    preparar(ax, f"Escenario C: trazo mínimo de ciclovía entre {len(pts)} estaciones ({total / 1000:,.1f} km)")
    fig.savefig(RES / "mapa_mst.png", dpi=150, bbox_inches="tight")
    plt.close(fig)
    print("  ", RES / "mapa_mst.png")


def main():
    print("Generando mapas en", RES)
    for archivo in sorted(RES.glob("rutas_par*.geojson")):
        mapa_rutas(archivo)
    mapa_componentes()
    mapa_mst()


if __name__ == "__main__":
    main()
