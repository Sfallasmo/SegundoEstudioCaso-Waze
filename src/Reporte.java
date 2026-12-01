/**
 * Reporte de un conductor (alerta). Su confianza sube con las confirmaciones
 * ("pulgar arriba") y baja con los "ya no está".
 */
public class Reporte {

    public enum Tipo { ACCIDENTE, EMBOTELLAMIENTO, PELIGRO, CIERRE }
    public enum Estado { EN_COLA, ACTIVO, ELIMINADO, RECHAZADO }

    private final int id;
    private final Tipo tipo;
    private final String usuarioAnonimo; // alias seudonimizado, nunca el id real
    private final double x;
    private final double y;
    private final long marcaTiempo;
    private int segmentoId;
    private int pulgaresArriba;
    private int noEsta;
    private Estado estado;

    public Reporte(int id, Tipo tipo, String usuarioAnonimo, double x, double y, long marcaTiempo) {
        this.id = id;
        this.tipo = tipo;
        this.usuarioAnonimo = usuarioAnonimo;
        this.x = x;
        this.y = y;
        this.marcaTiempo = marcaTiempo;
        this.segmentoId = -1;
        this.estado = Estado.EN_COLA;
    }

    /** Minutos que el incidente agrega al tiempo de recorrido del segmento. */
    public double penalizacionMin() {
        switch (tipo) {
            case ACCIDENTE: return 15.0;
            case EMBOTELLAMIENTO: return 5.0;
            case PELIGRO: return 2.0;
            default: return 0.0; // el cierre bloquea el segmento
        }
    }

    /** Confianza simplificada entre -1 y 5 según las reacciones de otros conductores. */
    public int confianza() {
        if (noEsta >= 2 && pulgaresArriba == 0) {
            return -1;
        }
        return Math.max(0, Math.min(5, pulgaresArriba - noEsta));
    }

    public void confirmar() { pulgaresArriba++; }
    public void negar() { noEsta++; }

    public int getId() { return id; }
    public Tipo getTipo() { return tipo; }
    public String getUsuarioAnonimo() { return usuarioAnonimo; }
    public double getX() { return x; }
    public double getY() { return y; }
    public long getMarcaTiempo() { return marcaTiempo; }
    public int getSegmentoId() { return segmentoId; }
    public void setSegmentoId(int segmentoId) { this.segmentoId = segmentoId; }
    public Estado getEstado() { return estado; }
    public void setEstado(Estado estado) { this.estado = estado; }

    @Override
    public String toString() {
        return "R" + id + " " + tipo + " en S" + segmentoId + " por " + usuarioAnonimo
                + " [confianza " + confianza() + ", " + estado + "]";
    }
}
