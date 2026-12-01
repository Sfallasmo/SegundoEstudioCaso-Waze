import java.util.ArrayList;

/**
 * Cola de prioridad implementada como montículo binario mínimo sobre un arreglo dinámico.
 * La raíz (posición 0) siempre contiene el elemento con menor prioridad numérica.
 * insertar y extraerMin son O(log n); verMin es O(1).
 */
public class MonticuloMin<T> {

    // Clase nodo interna: un elemento con su prioridad
    private static class NodoMonticulo<T> {
        private final T valor;
        private final double prioridad;

        NodoMonticulo(T valor, double prioridad) {
            this.valor = valor;
            this.prioridad = prioridad;
        }
    }

    // Atributos
    private final ArrayList<NodoMonticulo<T>> arreglo;
    private int operaciones; // contador para mostrar el trabajo realizado

    // Constructor
    public MonticuloMin() {
        arreglo = new ArrayList<>();
        operaciones = 0;
    }

    public boolean estaVacio() {
        return arreglo.isEmpty();
    }

    public int tamanio() {
        return arreglo.size();
    }

    public int getOperaciones() {
        return operaciones;
    }

    public void insertar(T valor, double prioridad) {
        arreglo.add(new NodoMonticulo<>(valor, prioridad));
        flotar(arreglo.size() - 1);
        operaciones++;
    }

    public T verMin() {
        if (estaVacio()) {
            return null;
        }
        return arreglo.get(0).valor;
    }

    public double prioridadMin() {
        if (estaVacio()) {
            return Double.POSITIVE_INFINITY;
        }
        return arreglo.get(0).prioridad;
    }

    public T extraerMin() {
        if (estaVacio()) {
            return null;
        }
        T minimo = arreglo.get(0).valor;
        NodoMonticulo<T> ultimo = arreglo.remove(arreglo.size() - 1);
        if (!estaVacio()) {
            arreglo.set(0, ultimo);
            hundir(0);
        }
        operaciones++;
        return minimo;
    }

    // Sube el nodo mientras sea menor que su padre
    private void flotar(int indice) {
        while (indice > 0) {
            int padre = (indice - 1) / 2;
            if (arreglo.get(indice).prioridad >= arreglo.get(padre).prioridad) {
                break;
            }
            intercambiar(indice, padre);
            indice = padre;
        }
    }

    // Baja el nodo mientras alguno de sus hijos sea menor
    private void hundir(int indice) {
        int n = arreglo.size();
        while (true) {
            int izquierdo = 2 * indice + 1;
            int derecho = 2 * indice + 2;
            int menor = indice;
            if (izquierdo < n && arreglo.get(izquierdo).prioridad < arreglo.get(menor).prioridad) {
                menor = izquierdo;
            }
            if (derecho < n && arreglo.get(derecho).prioridad < arreglo.get(menor).prioridad) {
                menor = derecho;
            }
            if (menor == indice) {
                break;
            }
            intercambiar(indice, menor);
            indice = menor;
        }
    }

    private void intercambiar(int i, int j) {
        NodoMonticulo<T> temporal = arreglo.get(i);
        arreglo.set(i, arreglo.get(j));
        arreglo.set(j, temporal);
    }
}
