/**
 * Pila dinámica genérica (LIFO) basada en nodos enlazados.
 * Se usa para reconstruir la ruta desde el destino hacia el origen y
 * entregarla en el orden correcto (origen -> destino).
 */
public class Pila<T> {

    private static class Nodo<T> {
        private final T dato;
        private Nodo<T> siguiente;

        Nodo(T dato) {
            this.dato = dato;
        }
    }

    // Atributos
    private Nodo<T> cima;
    private int tamanio;

    public boolean estaVacia() {
        return cima == null;
    }

    public int getTamanio() {
        return tamanio;
    }

    public void push(T dato) {
        Nodo<T> nuevo = new Nodo<>(dato);
        nuevo.siguiente = cima;
        cima = nuevo;
        tamanio++;
    }

    public T pop() {
        if (estaVacia()) {
            return null;
        }
        T dato = cima.dato;
        cima = cima.siguiente;
        tamanio--;
        return dato;
    }

    public T peek() {
        return estaVacia() ? null : cima.dato;
    }
}
