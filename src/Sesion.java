import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Estado de navegación de un conductor conectado. Se guarda en una tabla hash
 * indexada por un token aleatorio, de forma similar a un almacén clave-valor en memoria.
 */
public class Sesion {

    private final String usuarioId;
    private final String aliasAnonimo;
    private double x;
    private double y;
    private List<Integer> rutaActiva;          // segmentos en orden
    private final Set<Integer> segmentosRuta;  // conjunto hash para consultas O(1)
    private String destino;
    private long ventanaInicioMs;
    private int reportesEnVentana;

    public Sesion(String usuarioId, String aliasAnonimo, double x, double y) {
        this.usuarioId = usuarioId;
        this.aliasAnonimo = aliasAnonimo;
        this.x = x;
        this.y = y;
        this.segmentosRuta = new HashSet<>();
    }

    public void asignarRuta(List<Integer> ruta, String destino) {
        this.rutaActiva = ruta;
        this.destino = destino;
        segmentosRuta.clear();
        segmentosRuta.addAll(ruta);
    }

    public boolean rutaUsaSegmento(int segmentoId) {
        return segmentosRuta.contains(segmentoId);
    }

    /** Límite de frecuencia: máximo de reportes por minuto para frenar scripts automatizados. */
    public boolean puedeReportar(long ahoraMs, int maximoPorMinuto) {
        if (ahoraMs - ventanaInicioMs > 60_000) {
            ventanaInicioMs = ahoraMs;
            reportesEnVentana = 0;
        }
        if (reportesEnVentana >= maximoPorMinuto) {
            return false;
        }
        reportesEnVentana++;
        return true;
    }

    public String getUsuarioId() { return usuarioId; }
    public String getAliasAnonimo() { return aliasAnonimo; }
    public double getX() { return x; }
    public double getY() { return y; }
    public void moverA(double x, double y) { this.x = x; this.y = y; }
    public List<Integer> getRutaActiva() { return rutaActiva; }
    public String getDestino() { return destino; }
}
