/**
 * Punto almacenado en el índice espacial: puede ser una intersección,
 * el punto medio de un segmento o la posición de un conductor.
 */
public class PuntoMapa {

    public enum Tipo { INTERSECCION, SEGMENTO, CONDUCTOR }

    private final String referencia; // id del elemento al que apunta
    private final Tipo tipo;
    private final double x;
    private final double y;

    public PuntoMapa(String referencia, Tipo tipo, double x, double y) {
        this.referencia = referencia;
        this.tipo = tipo;
        this.x = x;
        this.y = y;
    }

    public String getReferencia() { return referencia; }
    public Tipo getTipo() { return tipo; }
    public double getX() { return x; }
    public double getY() { return y; }

    public double distanciaA(double px, double py) {
        return Math.sqrt((x - px) * (x - px) + (y - py) * (y - py));
    }
}
