/** Destino buscable por nombre (por ejemplo, un comercio o un punto de interés). */
public class Lugar {

    private final String nombre;
    private final String interseccionId;

    public Lugar(String nombre, String interseccionId) {
        this.nombre = nombre;
        this.interseccionId = interseccionId;
    }

    public String getNombre() { return nombre; }
    public String getInterseccionId() { return interseccionId; }

    /** Clave de ordenamiento: nombre en minúsculas, sin tildes. */
    public String clave() {
        return normalizar(nombre);
    }

    public static String normalizar(String texto) {
        String t = texto.toLowerCase().trim();
        t = t.replace('á', 'a').replace('é', 'e').replace('í', 'i')
             .replace('ó', 'o').replace('ú', 'u').replace('ñ', 'n');
        return t;
    }
}
