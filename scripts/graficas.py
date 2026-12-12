#!/usr/bin/env python3
"""Genera las gráficas del reporte a partir de resultados/*.csv.

Uso (desde la raíz del proyecto):
    python3 scripts/graficas.py            # lee y escribe en resultados/
    python3 scripts/graficas.py otra/carpeta

Requiere matplotlib (pip install matplotlib). Gráficas que produce:
    expandidos.png, frontera.png, tiempo.png, costo.png   por algoritmo (escenario A)
    heuristicas_a_estrella.png                            A* con h=0, haversine y ALT por par
    ids_por_iteracion.png                                 nodos generados por iteración de IDS
    kruskal_vs_prim.png                                   tiempo contra n (escenario C)

Las tablas de datos de cada gráfica son los propios CSV.
"""
import csv
import statistics
import sys
from pathlib import Path

import matplotlib

matplotlib.use("Agg")
import matplotlib.pyplot as plt  # noqa: E402

# Paleta categórica validada para daltonismo (orden fijo, nunca se cicla).
AZUL, NARANJA, AQUA = "#257de0", "#f47230", "#00b894"
TINTA, TINTA_2, REJILLA, EJE = "#191919", "#666666", "#e7e7e7", "#c2c2c2"

plt.rcParams.update({
    "font.size": 10,
    "axes.edgecolor": EJE,
    "axes.labelcolor": TINTA_2,
    "axes.titlecolor": TINTA,
    "xtick.color": TINTA_2,
    "ytick.color": TINTA_2,
    "axes.spines.top": False,
    "axes.spines.right": False,
    "axes.grid": True,
    "axes.grid.axis": "y",
    "grid.color": REJILLA,
    "grid.linewidth": 0.8,
    "axes.axisbelow": True,
    "figure.dpi": 150,
    "savefig.bbox": "tight",
})

ORDEN = ["BFS", "DFS-iterativo", "DFS-recursivo", "DLS", "IDS", "A*-cero", "A*-haversine", "A*-ALT"]


def familia(nombre):
    """'DLS(L=12)' -> 'DLS'; 'A*-ALT-8' -> 'A*-ALT'."""
    if nombre.startswith("DLS"):
        return "DLS"
    if nombre.startswith("A*-ALT"):
        return "A*-ALT"
    return nombre


def leer(ruta):
    with open(ruta, newline="", encoding="utf-8") as f:
        return list(csv.DictReader(f))


def numero(texto):
    if texto in ("", "inf"):
        return None
    return float(texto)


def barras(ax, etiquetas, valores, formato):
    """Barras delgadas de un solo color con etiqueta de valor encima."""
    xs = range(len(etiquetas))
    rects = ax.bar(xs, valores, width=0.5, color=AZUL, edgecolor="white", linewidth=2)
    ax.set_xticks(list(xs))
    ax.set_xticklabels(etiquetas, rotation=30, ha="right")
    for r, v in zip(rects, valores):
        ax.annotate(formato(v), (r.get_x() + r.get_width() / 2, r.get_height()),
                    xytext=(0, 3), textcoords="offset points", ha="center", fontsize=8, color=TINTA)


def graficas_busqueda(filas, salida):
    # Para DLS se usa la versión con L = d (la que da SOLUCION): es la de mayor límite por par.
    elegidas = {}
    for f in filas:
        fam = familia(f["algoritmo"])
        clave = (f["par"], fam)
        if fam == "DLS":
            limite = int(f["algoritmo"].split("=")[1].rstrip(")"))
            previo = elegidas.get(clave)
            if previo is not None and int(previo["algoritmo"].split("=")[1].rstrip(")")) >= limite:
                continue
        elegidas[clave] = f

    por_alg = {}
    no_terminaron = {}
    for (_, fam), f in elegidas.items():
        if f["terminado"] != "true":
            no_terminaron[fam] = no_terminaron.get(fam, 0) + 1
            continue
        por_alg.setdefault(fam, []).append(f)
    algoritmos = [a for a in ORDEN if a in por_alg]
    if not algoritmos:
        print("busquedas.csv no tiene corridas terminadas; ¿ya están implementados los algoritmos?")
        return

    # Costo óptimo por par (A*-cero = Dijkstra) para normalizar el costo
    optimo = {f["par"]: numero(f["costo_m"]) for (_, fam), f in elegidas.items()
              if fam == "A*-cero" and f["terminado"] == "true"}

    def nota(fam):
        n = no_terminaron.get(fam, 0)
        return f"{fam}\n({n} no term.)" if n else fam

    metricas = [
        ("nodos_expandidos", "Nodos expandidos (mediana entre pares)", "expandidos.png", True,
         lambda v: f"{v:,.0f}"),
        ("frontera_maxima", "Frontera máxima (mediana entre pares)", "frontera.png", True,
         lambda v: f"{v:,.0f}"),
        ("tiempo_mediana_ns", "Tiempo en ms (mediana de 30 repeticiones; mediana entre pares)", "tiempo.png",
         True, lambda v: f"{v:.2f}"),
    ]
    for col, titulo, archivo, log, fmt in metricas:
        valores = []
        for a in algoritmos:
            datos = [float(f[col]) for f in por_alg[a] if f[col] != ""]
            v = statistics.median(datos) if datos else 0
            valores.append(v / 1e6 if col == "tiempo_mediana_ns" else v)
        fig, ax = plt.subplots(figsize=(8, 4.2))
        barras(ax, [nota(a) for a in algoritmos], valores, fmt)
        if log:
            ax.set_yscale("log")
        ax.set_title(titulo + " - escenario A", loc="left")
        fig.savefig(salida / archivo)
        plt.close(fig)
        print("  ", salida / archivo)

    # Costo relativo al óptimo
    valores = []
    for a in algoritmos:
        razones = [numero(f["costo_m"]) / optimo[f["par"]] for f in por_alg[a]
                   if numero(f["costo_m"]) and optimo.get(f["par"])]
        valores.append(statistics.median(razones) if razones else 0)
    fig, ax = plt.subplots(figsize=(8, 4.2))
    barras(ax, [nota(a) for a in algoritmos], valores, lambda v: f"{v:.2f}×")
    ax.axhline(1.0, color=EJE, linewidth=1)
    ax.set_title("Costo del camino / costo óptimo (mediana entre pares) - escenario A", loc="left")
    fig.savefig(salida / "costo.png")
    plt.close(fig)
    print("  ", salida / "costo.png")

    # A* por par: tres heurísticas
    variantes = [("A*-cero", AZUL, "h = 0"), ("A*-haversine", NARANJA, "haversine"), ("A*-ALT", AQUA, "ALT")]
    pares = sorted({f["par"] for f in filas}, key=int)
    fig, ax = plt.subplots(figsize=(10, 4.2))
    ancho = 0.26
    for k, (fam, color, etiqueta) in enumerate(variantes):
        xs, ys = [], []
        for i, p in enumerate(pares):
            f = elegidas.get((p, fam))
            if f and f["terminado"] == "true":
                xs.append(i + (k - 1) * ancho)
                ys.append(float(f["nodos_expandidos"]))
        if xs:
            ax.bar(xs, ys, width=ancho, color=color, edgecolor="white", linewidth=2, label=etiqueta)
    rangos = {f["par"]: f["rango"] for f in filas}
    ax.set_xticks(range(len(pares)))
    ax.set_xticklabels([f"{p}\n{rangos[p]}" for p in pares], fontsize=8)
    ax.set_yscale("log")
    ax.set_xlabel("Par origen-destino")
    ax.set_title("A*: nodos expandidos por heurística (escala log) - escenario A", loc="left")
    ax.legend(frameon=False, ncol=3, loc="upper left")
    fig.savefig(salida / "heuristicas_a_estrella.png")
    plt.close(fig)
    print("  ", salida / "heuristicas_a_estrella.png")

    # IDS: generados por iteración (un renglón por par; se resalta el par más profundo)
    ids = [f for (_, fam), f in elegidas.items() if fam == "IDS" and f["generados_por_iteracion"]]
    if ids:
        fig, ax = plt.subplots(figsize=(8, 4.2))
        mas_largo = max(ids, key=lambda f: len(f["generados_por_iteracion"].split(";")))
        for f in ids:
            ys = [int(x) for x in f["generados_por_iteracion"].split(";")]
            if f is mas_largo:
                continue
            ax.plot(range(len(ys)), ys, color=EJE, linewidth=1)
        ys = [int(x) for x in mas_largo["generados_por_iteracion"].split(";")]
        ax.plot(range(len(ys)), ys, color=AZUL, linewidth=2, marker="o", markersize=4)
        ax.annotate(f"par {mas_largo['par']} ({mas_largo['rango']}): {ys[-1]:,} en L = {len(ys) - 1}",
                    (len(ys) - 1, ys[-1]), xytext=(-14, -4), textcoords="offset points", ha="right", va="top", color=TINTA,
                    fontsize=8)
        bfs = elegidas.get((mas_largo["par"], "BFS"))
        if bfs:
            ax.axhline(float(bfs["nodos_generados"]), color=NARANJA, linewidth=1.5, linestyle="--")
            ax.annotate(f"BFS: {int(bfs['nodos_generados']):,} generados", (0, float(bfs["nodos_generados"])),
                        xytext=(2, 4), textcoords="offset points", color=TINTA, fontsize=8)
        ax.set_xlabel("Iteración (límite L)")
        ax.set_ylabel("Nodos generados en la iteración")
        ax.set_title("IDS: nodos generados por iteración (gris: otros pares)", loc="left")
        fig.savefig(salida / "ids_por_iteracion.png")
        plt.close(fig)
        print("  ", salida / "ids_por_iteracion.png")


def grafica_voraces(filas, salida):
    series = {}
    for f in filas:
        series.setdefault(f["algoritmo"], []).append((int(f["n"]), float(f["tiempo_mediana_ns"]) / 1e6))
    if not series:
        print("voraces.csv está vacío; ¿ya están implementados Kruskal y Prim?")
        return
    fig, ax = plt.subplots(figsize=(7, 4.2))
    estilos = {"Kruskal": (AZUL, "o"), "Prim": (NARANJA, "s")}
    for alg, puntos in series.items():
        puntos.sort()
        color, marcador = estilos.get(alg, (AZUL, "o"))
        xs = [p[0] for p in puntos]
        ys = [p[1] for p in puntos]
        ax.plot(xs, ys, color=color, linewidth=2, marker=marcador, markersize=7,
                markeredgecolor="white", markeredgewidth=2, label=alg)
        ax.annotate(f"{alg} {ys[-1]:.1f} ms", (xs[-1], ys[-1]), xytext=(6, 0), textcoords="offset points",
                    va="center", color=TINTA, fontsize=9)
    ax.set_xlabel("n (estaciones; grafo completo con n(n-1)/2 aristas)")
    ax.set_ylabel("Tiempo, mediana de 30 repeticiones (ms)")
    ax.set_title("Kruskal contra Prim - escenario C", loc="left")
    ax.legend(frameon=False, loc="upper left")
    ax.set_xlim(right=ax.get_xlim()[1] * 1.15)
    fig.savefig(salida / "kruskal_vs_prim.png")
    plt.close(fig)
    print("  ", salida / "kruskal_vs_prim.png")


def main():
    carpeta = Path(sys.argv[1]) if len(sys.argv) > 1 else Path("resultados")
    print("Generando gráficas en", carpeta)
    if (carpeta / "busquedas.csv").exists():
        graficas_busqueda(leer(carpeta / "busquedas.csv"), carpeta)
    else:
        print("No existe", carpeta / "busquedas.csv", "- corre primero los experimentos.")
    if (carpeta / "voraces.csv").exists():
        grafica_voraces(leer(carpeta / "voraces.csv"), carpeta)
    else:
        print("No existe", carpeta / "voraces.csv", "- corre primero los experimentos.")


if __name__ == "__main__":
    main()
