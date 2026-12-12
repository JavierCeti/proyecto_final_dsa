package mx.edu.eda.proyecto.voraces;

/**
 * Conjuntos disjuntos (Union-Find) con <b>unión por rango</b> y <b>compresión de caminos</b>.
 * <b>Responsable: Integrante A (Javier Reynoso).</b>
 *
 * <p>Cada conjunto es un árbol; {@code padre[x]} apunta hacia la raíz, que representa al
 * conjunto. {@code rango[r]} es una cota superior de la altura del árbol con raíz r.
 * Guía: {@code docs/guia_kruskal.md}.</p>
 *
 * <p>Complejidad: con las dos optimizaciones, m operaciones cuestan O(m·α(n)), donde α es la
 * inversa de Ackermann (α(n) ≤ 4 para cualquier n práctico).</p>
 */
public class UnionFind {

    private final int[] padre;
    private final int[] rango;
    private int numConjuntos;

    /**
     * Crea n conjuntos unitarios {0}, {1}, ..., {n-1}.
     *
     * <pre>
     * para i desde 0 hasta n-1: padre[i] ← i ; rango[i] ← 0
     * numConjuntos ← n
     * </pre>
     *
     * @param n número de elementos
     */
    public UnionFind(int n) {
        this.padre = new int[n];
        this.rango = new int[n];
        for (int i = 0; i < n; i++) {
            padre[i] = i; // cada elemento es su propia raíz
            rango[i] = 0;
        }
        this.numConjuntos = n;
    }

    /**
     * Representante (raíz) del conjunto de {@code x}, con compresión de caminos.
     *
     * <pre>
     * encontrar(x):
     *     si padre[x] ≠ x:
     *         padre[x] ← encontrar(padre[x])     // compresión: x apunta directo a la raíz
     *     regresar padre[x]
     * </pre>
     *
     * @param x elemento
     * @return raíz de su conjunto
     */
    public int encontrar(int x) {
        if (padre[x] != x) {
            padre[x] = encontrar(padre[x]); // compresión de caminos
        }
        return padre[x];
    }

    /**
     * Une los conjuntos de {@code a} y {@code b} por rango.
     *
     * <pre>
     * ra ← encontrar(a) ; rb ← encontrar(b)
     * si ra = rb: regresar falso                 // ya estaban juntos (formaría ciclo)
     * si rango[ra] &lt; rango[rb]: padre[ra] ← rb
     * si no, si rango[ra] &gt; rango[rb]: padre[rb] ← ra
     * si no: padre[rb] ← ra ; rango[ra] ← rango[ra] + 1
     * numConjuntos ← numConjuntos − 1
     * regresar verdadero
     * </pre>
     *
     * @param a elemento
     * @param b elemento
     * @return {@code true} si estaban en conjuntos distintos y se unieron
     */
    public boolean unir(int a, int b) {
        int raizA = encontrar(a);
        int raizB = encontrar(b);
        if (raizA == raizB) {
            return false; // ya estaban juntos: la arista formaría un ciclo
        }
        // unión por rango: el árbol más bajo cuelga del más alto
        if (rango[raizA] < rango[raizB]) {
            padre[raizA] = raizB;
        } else if (rango[raizA] > rango[raizB]) {
            padre[raizB] = raizA;
        } else {
            padre[raizB] = raizA;
            rango[raizA]++;
        }
        numConjuntos--;
        return true;
    }

    /**
     * @param a elemento
     * @param b elemento
     * @return {@code true} si están en el mismo conjunto
     */
    public boolean mismoConjunto(int a, int b) {
        return encontrar(a) == encontrar(b);
    }

    /** @return número de conjuntos disjuntos actuales */
    public int getNumConjuntos() {
        return numConjuntos;
    }
}
