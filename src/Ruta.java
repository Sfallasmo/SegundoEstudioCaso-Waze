import java.util.List;

/** Resultado de un cálculo de ruta: secuencia de segmentos y su costo. */
public class Ruta {

    private final List<String> intersecciones;
    private final List<Integer> segmentos;
    private final double minutos;
    private final double kilometros;

    public Ruta(List<String> intersecciones, List<Integer> segmentos, double minutos, double kilometros) {
        this.intersecciones = intersecciones;
        this.segmentos = segmentos;
        this.minutos = minutos;
        this.kilometros = kilometros;
    }

    public List<String> getIntersecciones() { return intersecciones; }
    public List<Integer> getSegmentos() { return segmentos; }
    public double getMinutos() { return minutos; }
    public double getKilometros() { return kilometros; }

    public boolean mismaRuta(Ruta otra) {
        return otra != null && segmentos.equals(otra.segmentos);
    }

    @Override
    public String toString() {
        return String.join(" -> ", intersecciones)
                + String.format("  |  %.1f min, %.1f km", minutos, kilometros);
    }
}
