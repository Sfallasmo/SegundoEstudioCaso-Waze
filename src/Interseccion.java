/**
 * Vértice del grafo vial: representa un cruce (junction) del mapa.
 * Cada intersección tiene una llave única y una posición en el plano.
 */
public class Interseccion {

    // Atributos
    private final String id;
    private final String nombre;
    private final double x; // posición en km (eje este-oeste)
    private final double y; // posición en km (eje norte-sur)

    // Constructor
    public Interseccion(String id, String nombre, double x, double y) {
        this.id = id;
        this.nombre = nombre;
        this.x = x;
        this.y = y;
    }

    // Getters
    public String getId() { return id; }
    public String getNombre() { return nombre; }
    public double getX() { return x; }
    public double getY() { return y; }

    @Override
    public String toString() {
        return id + " (" + nombre + ")";
    }
}
