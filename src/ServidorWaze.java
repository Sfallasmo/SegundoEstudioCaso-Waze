import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.*;

/**
 * Orquestador simplificado de la plataforma. Conecta las estructuras de datos:
 *  - TablaSesiones (HashMap token -> Sesion)
 *  - Grafo vial (lista de adyacencia) + montículo para Dijkstra
 *  - Árbol cuádruple para búsquedas espaciales
 *  - Cola FIFO de reportes entrantes
 *  - Tablas hash de reportes por id y por segmento
 *  - Arreglo ordenado de lugares con búsqueda binaria
 */
public class ServidorWaze {

    private static final int MAX_REPORTES_POR_MINUTO = 3;
    private static final double DISTANCIA_MAX_REPORTE_KM = 0.6;
    private static final double RADIO_NOTIFICACION_KM = 4.0;

    // Estructuras principales
    private final GrafoVial grafo;
    private final ArbolCuadruple indiceEspacial;
    private final Map<String, Sesion> tablaSesiones;
    private final Cola<Reporte> colaReportes;
    private final Map<Integer, Reporte> reportesPorId;
    private final Map<Integer, List<Reporte>> reportesPorSegmento;
    private final Map<Integer, Set<String>> conductoresPorSegmento; // índice invertido segmento -> tokens
    private Lugar[] lugares;
    private int cantidadLugares;

    private final SecureRandom aleatorio;
    private final String sal; // sal secreta para seudonimizar usuarios
    private int siguienteIdReporte;
    private boolean traza;

    public ServidorWaze(GrafoVial grafo, double ancho, double alto) {
        this.grafo = grafo;
        this.indiceEspacial = new ArbolCuadruple(0, 0, ancho, alto);
        this.tablaSesiones = new HashMap<>();
        this.colaReportes = new Cola<>();
        this.reportesPorId = new HashMap<>();
        this.reportesPorSegmento = new HashMap<>();
        this.conductoresPorSegmento = new HashMap<>();
        this.lugares = new Lugar[4];
        this.cantidadLugares = 0;
        this.aleatorio = new SecureRandom();
        this.sal = Long.toHexString(aleatorio.nextLong());
        this.siguienteIdReporte = 1;
        this.traza = true;
        indexarMapa();
    }

    public void setTraza(boolean traza) { this.traza = traza; }

    private void log(String estructura, String mensaje) {
        if (traza) {
            System.out.println("   [" + estructura + "] " + mensaje);
        }
    }

    // Inserta intersecciones y puntos medios de segmentos en el índice espacial
    private void indexarMapa() {
        for (Interseccion i : grafo.getIntersecciones()) {
            indiceEspacial.insertar(new PuntoMapa(i.getId(), PuntoMapa.Tipo.INTERSECCION, i.getX(), i.getY()));
        }
        for (Segmento s : grafo.getSegmentos()) {
            Interseccion a = grafo.getInterseccion(s.getOrigen());
            Interseccion b = grafo.getInterseccion(s.getDestino());
            // Punto medio desplazado 50 m a la derecha del sentido de circulación:
            // así cada sentido de una calle de doble vía tiene su propio punto.
            double dx = b.getX() - a.getX();
            double dy = b.getY() - a.getY();
            double largo = Math.hypot(dx, dy);
            double desplazamiento = 0.05;
            indiceEspacial.insertar(new PuntoMapa(String.valueOf(s.getId()), PuntoMapa.Tipo.SEGMENTO,
                    (a.getX() + b.getX()) / 2 + dy / largo * desplazamiento,
                    (a.getY() + b.getY()) / 2 - dx / largo * desplazamiento));
        }
    }

    // ---------------- Sesiones (tabla hash) ----------------

    public String iniciarSesion(String usuarioId, double x, double y) {
        byte[] bytes = new byte[16];
        aleatorio.nextBytes(bytes);
        StringBuilder token = new StringBuilder();
        for (byte b : bytes) {
            token.append(String.format("%02x", b));
        }
        Sesion sesion = new Sesion(usuarioId, seudonimo(usuarioId), x, y);
        tablaSesiones.put(token.toString(), sesion);
        indiceEspacial.insertar(new PuntoMapa(token.toString(), PuntoMapa.Tipo.CONDUCTOR, x, y));
        return token.toString();
    }

    /** Alias estable derivado con SHA-256 + sal: los reportes nunca exponen el id real. */
    private String seudonimo(String usuarioId) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest((sal + usuarioId).getBytes(StandardCharsets.UTF_8));
            return String.format("Wazer-%02x%02x", hash[0], hash[1]);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private Sesion validarToken(String token) {
        Sesion sesion = (token == null) ? null : tablaSesiones.get(token);
        log("TablaSesiones", "get(token " + abreviar(token) + ") -> "
                + (sesion == null ? "NO EXISTE: solicitud rechazada" : "sesión de " + sesion.getAliasAnonimo()));
        return sesion;
    }

    public void moverConductor(String token, double x, double y) {
        Sesion s = tablaSesiones.get(token);
        if (s == null) return;
        indiceEspacial.eliminar(token, PuntoMapa.Tipo.CONDUCTOR);
        s.moverA(x, y);
        indiceEspacial.insertar(new PuntoMapa(token, PuntoMapa.Tipo.CONDUCTOR, x, y));
    }

    // ---------------- Lugares (arreglo ordenado + búsqueda binaria) ----------------

    /** Inserta manteniendo el arreglo ordenado alfabéticamente (inserción). */
    public void agregarLugar(Lugar lugar) {
        if (cantidadLugares == lugares.length) {
            lugares = Arrays.copyOf(lugares, lugares.length * 2);
        }
        int j = cantidadLugares - 1;
        while (j >= 0 && lugares[j].clave().compareTo(lugar.clave()) > 0) {
            lugares[j + 1] = lugares[j];
            j--;
        }
        lugares[j + 1] = lugar;
        cantidadLugares++;
    }

    /** Búsqueda binaria del primer lugar cuyo nombre empieza con el texto dado. */
    public List<Lugar> buscarLugares(String texto) {
        String prefijo = Lugar.normalizar(texto);
        int bajo = 0, alto = cantidadLugares - 1, primero = cantidadLugares, pasos = 0;
        while (bajo <= alto) {
            int medio = (bajo + alto) / 2;
            pasos++;
            if (lugares[medio].clave().compareTo(prefijo) >= 0) {
                primero = medio;
                alto = medio - 1;
            } else {
                bajo = medio + 1;
            }
        }
        List<Lugar> resultado = new ArrayList<>();
        for (int i = primero; i < cantidadLugares && lugares[i].clave().startsWith(prefijo); i++) {
            resultado.add(lugares[i]);
        }
        log("ArregloLugares", "búsqueda binaria de \"" + texto + "\": " + pasos + " comparaciones sobre "
                + cantidadLugares + " lugares -> " + resultado.size() + " coincidencia(s)");
        return resultado;
    }

    public void listarLugares() {
        for (int i = 0; i < cantidadLugares; i++) {
            System.out.println("  " + (i + 1) + ". " + lugares[i].getNombre()
                    + " (" + grafo.getInterseccion(lugares[i].getInterseccionId()).getNombre() + ")");
        }
    }

    // ---------------- Operación 1: calcular ruta ----------------

    public List<Ruta> calcularRuta(String token, String textoDestino, int franja) {
        if (traza) System.out.println(" >> Operación: calcular ruta (franja " + franja + ", " + horaDeFranja(franja) + ")");
        Sesion sesion = validarToken(token);
        if (sesion == null) {
            return Collections.emptyList();
        }
        PuntoMapa origen = indiceEspacial.masCercano(sesion.getX(), sesion.getY(), PuntoMapa.Tipo.INTERSECCION, 8);
        log("ArbolCuadruple", String.format("posición GPS (%.2f, %.2f) ajustada a la intersección %s",
                sesion.getX(), sesion.getY(), grafo.getInterseccion(origen.getReferencia())));
        List<Lugar> coincidencias = buscarLugares(textoDestino);
        if (coincidencias.isEmpty()) {
            System.out.println("   No se encontró el destino \"" + textoDestino + "\".");
            return Collections.emptyList();
        }
        Lugar destino = coincidencias.get(0);
        List<Ruta> rutas = grafo.rutasAlternativas(origen.getReferencia(), destino.getInterseccionId(), franja, 3);
        if (rutas.isEmpty()) {
            System.out.println("   No existe ruta disponible hacia " + destino.getNombre());
            return rutas;
        }
        grafo.rutaMasRapida(origen.getReferencia(), destino.getInterseccionId(), franja, null);
        log("GrafoVial+MonticuloMin", "Dijkstra: " + grafo.getUltimasExtracciones() + " extracciones del montículo, "
                + grafo.getUltimasRelajaciones() + " relajaciones de aristas");
        log("Pila", "ruta reconstruida desde el destino hacia el origen (" + rutas.get(0).getSegmentos().size()
                + " segmentos)");
        log("Ordenamiento", "rutas alternativas ordenadas por tiempo con inserción: " + rutas.size());
        if (sesion.getRutaActiva() != null) {
            for (int id : sesion.getRutaActiva()) {
                conductoresPorSegmento.getOrDefault(id, new HashSet<>()).remove(token);
            }
        }
        sesion.asignarRuta(rutas.get(0).getSegmentos(), destino.getNombre());
        for (int id : rutas.get(0).getSegmentos()) {
            conductoresPorSegmento.computeIfAbsent(id, k -> new HashSet<>()).add(token);
        }
        log("TablaSesiones", "put: ruta activa guardada en la sesión " + rutas.get(0).getSegmentos());
        log("IndiceInvertido", "el conductor queda suscrito a los segmentos " + rutas.get(0).getSegmentos());
        return rutas;
    }

    // ---------------- Operación 2: reportar incidente ----------------

    public Reporte reportarIncidente(String token, Reporte.Tipo tipo, long ahoraMs) {
        if (traza) System.out.println(" >> Operación: reportar " + tipo);
        Sesion sesion = validarToken(token);
        if (sesion == null) {
            return null;
        }
        if (!sesion.puedeReportar(ahoraMs, MAX_REPORTES_POR_MINUTO)) {
            log("Seguridad", "límite de " + MAX_REPORTES_POR_MINUTO + " reportes por minuto superado: rechazado");
            return null;
        }
        PuntoMapa seg = indiceEspacial.masCercano(sesion.getX(), sesion.getY(), PuntoMapa.Tipo.SEGMENTO, 2);
        if (seg == null || seg.distanciaA(sesion.getX(), sesion.getY()) > DISTANCIA_MAX_REPORTE_KM) {
            log("ArbolCuadruple", "no hay un segmento a menos de " + DISTANCIA_MAX_REPORTE_KM + " km: rechazado");
            return null;
        }
        Reporte r = new Reporte(siguienteIdReporte++, tipo, sesion.getAliasAnonimo(),
                sesion.getX(), sesion.getY(), ahoraMs);
        r.setSegmentoId(Integer.parseInt(seg.getReferencia()));
        log("ArbolCuadruple", "segmento más cercano: " + grafo.getSegmento(r.getSegmentoId()));
        colaReportes.encolar(r);
        log("Cola", "encolar R" + r.getId() + " (reportes pendientes: " + colaReportes.getTamanio() + ")");
        return r;
    }

    /** Procesa en orden FIFO los reportes pendientes, actualiza el grafo y avisa a conductores afectados. */
    public void procesarReportes(int franja) {
        if (traza) System.out.println(" >> Operación: procesar cola de reportes (" + colaReportes.getTamanio() + " pendientes)");
        while (!colaReportes.estaVacia()) {
            Reporte r = colaReportes.desencolar();
            log("Cola", "desencolar R" + r.getId());
            r.setEstado(Reporte.Estado.ACTIVO);
            reportesPorId.put(r.getId(), r);
            reportesPorSegmento.computeIfAbsent(r.getSegmentoId(), k -> new ArrayList<>()).add(r);
            log("TablaReportes", "put R" + r.getId() + " en la lista del segmento S" + r.getSegmentoId());

            Segmento s = grafo.getSegmento(r.getSegmentoId());
            if (r.getTipo() == Reporte.Tipo.CIERRE) {
                s.setCerrado(true);
            } else {
                s.sumarPenalizacion(r.penalizacionMin());
            }
            log("GrafoVial", "peso de S" + s.getId() + " actualizado: "
                    + (s.isCerrado() ? "segmento cerrado" : String.format("%.1f min", s.tiempoMinutos(franja))));
            notificarAfectados(r, franja);
        }
    }

    private void notificarAfectados(Reporte r, int franja) {
        // 1) Conductores cercanos: ven el ícono del incidente en su mapa
        List<PuntoMapa> cercanos = indiceEspacial.buscarEnRadio(r.getX(), r.getY(), RADIO_NOTIFICACION_KM,
                PuntoMapa.Tipo.CONDUCTOR);
        log("ArbolCuadruple", cercanos.size() + " conductor(es) a menos de " + RADIO_NOTIFICACION_KM
                + " km reciben el ícono del incidente");
        // 2) Conductores cuya ruta pasa por el segmento: se recalcula su ruta
        Set<String> afectados = conductoresPorSegmento.getOrDefault(r.getSegmentoId(), new HashSet<>());
        log("IndiceInvertido", "get(S" + r.getSegmentoId() + ") -> " + afectados.size()
                + " conductor(es) con ese segmento en su ruta");
        for (String token : new ArrayList<>(afectados)) {
            Sesion s = tablaSesiones.get(token);
            if (s == null) {
                continue;
            }
            System.out.println("   Alerta para " + s.getAliasAnonimo() + ": " + r.getTipo() + " en su ruta. Recalculando...");
            List<Ruta> nuevas = calcularRutaSilenciosa(token, s, franja);
            if (!nuevas.isEmpty()) {
                System.out.println("   Nueva ruta: " + nuevas.get(0));
            }
        }
    }

    private List<Ruta> calcularRutaSilenciosa(String token, Sesion s, int franja) {
        boolean anterior = traza;
        traza = false;
        List<Ruta> rutas = calcularRuta(token, s.getDestino(), franja);
        traza = anterior;
        return rutas;
    }

    /** Reacción de otro conductor: confirma o niega el reporte. Con confianza -1 se elimina. */
    public void reaccionar(String token, int reporteId, boolean confirma) {
        Sesion sesion = validarToken(token);
        Reporte r = reportesPorId.get(reporteId);
        if (sesion == null || r == null || r.getEstado() != Reporte.Estado.ACTIVO) {
            System.out.println("   Reporte no disponible.");
            return;
        }
        if (sesion.getAliasAnonimo().equals(r.getUsuarioAnonimo())) {
            System.out.println("   Un conductor no puede votar su propio reporte.");
            return;
        }
        if (confirma) r.confirmar(); else r.negar();
        log("TablaReportes", "get R" + reporteId + " -> confianza " + r.confianza());
        if (r.confianza() == -1) {
            r.setEstado(Reporte.Estado.ELIMINADO);
            Segmento s = grafo.getSegmento(r.getSegmentoId());
            if (r.getTipo() == Reporte.Tipo.CIERRE) s.setCerrado(false); else s.restarPenalizacion(r.penalizacionMin());
            reportesPorSegmento.get(r.getSegmentoId()).remove(r);
            System.out.println("   R" + reporteId + " eliminado: dos conductores indicaron que ya no está.");
        }
    }

    public void mostrarReportes() {
        if (reportesPorId.isEmpty()) {
            System.out.println("  No hay reportes procesados.");
        }
        for (Reporte r : reportesPorId.values()) {
            System.out.println("  " + r);
        }
        System.out.println("  Pendientes en la cola: " + colaReportes.getTamanio());
    }

    public static String horaDeFranja(int franja) {
        return String.format("%02d:%02d", franja / 4, (franja % 4) * 15);
    }

    private static String abreviar(String token) {
        return (token == null || token.length() < 8) ? String.valueOf(token) : token.substring(0, 8) + "...";
    }

    public GrafoVial getGrafo() { return grafo; }
}
