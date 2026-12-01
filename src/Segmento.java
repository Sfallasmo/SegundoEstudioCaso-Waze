/**
 * Arista dirigida y ponderada del grafo vial: un tramo de calle entre dos intersecciones.
 * Guarda un arreglo de 96 velocidades históricas (una por cada franja de 15 minutos del día)
 * y, si existe, la velocidad en tiempo real reportada por los conductores.
 */
public class Segmento {

    public static final int FRANJAS_POR_DIA = 96; // 24 h x 4 franjas de 15 min

    // Atributos
    private final int id;
    private final String origen;
    private final String destino;
    private final String nombreCalle;
    private final double longitudKm;
    private final double[] velocidadHistorica; // km/h por franja
    private double velocidadTiempoReal;        // km/h, -1 si no hay dato
    private double penalizacionMin;            // minutos extra por incidentes
    private boolean cerrado;

    // Constructor
    public Segmento(int id, String origen, String destino, String nombreCalle,
                    double longitudKm, double velocidadLibre) {
        this.id = id;
        this.origen = origen;
        this.destino = destino;
        this.nombreCalle = nombreCalle;
        this.longitudKm = longitudKm;
        this.velocidadHistorica = new double[FRANJAS_POR_DIA];
        this.velocidadTiempoReal = -1;
        this.penalizacionMin = 0;
        this.cerrado = false;
        generarHistorico(velocidadLibre);
    }

    // Genera un patrón sencillo: horas pico (6:00-9:00 y 16:00-19:00) más lentas
    private void generarHistorico(double velocidadLibre) {
        for (int franja = 0; franja < FRANJAS_POR_DIA; franja++) {
            int hora = franja / 4;
            double factor = 1.0;
            if ((hora >= 6 && hora < 9) || (hora >= 16 && hora < 19)) {
                factor = 0.45;
            } else if (hora >= 9 && hora < 16) {
                factor = 0.75;
            }
            velocidadHistorica[franja] = velocidadLibre * factor;
        }
    }

    /**
     * Peso de la arista: tiempo estimado en minutos para la franja indicada.
     * Se prefiere la velocidad en tiempo real sobre la histórica.
     */
    public double tiempoMinutos(int franja) {
        if (cerrado) {
            return Double.POSITIVE_INFINITY;
        }
        double velocidad = (velocidadTiempoReal > 0) ? velocidadTiempoReal
                : velocidadHistorica[franja % FRANJAS_POR_DIA];
        return (longitudKm / velocidad) * 60.0 + penalizacionMin;
    }

    // Getters y setters
    public int getId() { return id; }
    public String getOrigen() { return origen; }
    public String getDestino() { return destino; }
    public String getNombreCalle() { return nombreCalle; }
    public double getLongitudKm() { return longitudKm; }
    public boolean isCerrado() { return cerrado; }
    public void setCerrado(boolean cerrado) { this.cerrado = cerrado; }
    public double getPenalizacionMin() { return penalizacionMin; }
    public void sumarPenalizacion(double minutos) { this.penalizacionMin += minutos; }
    public void restarPenalizacion(double minutos) { this.penalizacionMin = Math.max(0, penalizacionMin - minutos); }
    public void setVelocidadTiempoReal(double velocidad) { this.velocidadTiempoReal = velocidad; }
    public double getVelocidadTiempoReal() { return velocidadTiempoReal; }

    @Override
    public String toString() {
        return "S" + id + " " + origen + "->" + destino + " (" + nombreCalle + ", "
                + String.format("%.1f", longitudKm) + " km)";
    }
}
