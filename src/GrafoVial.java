import java.util.*;

/**
 * Red vial como grafo dirigido y ponderado, guardado en una lista de adyacencia (HashMap).
 * Vértices: intersecciones. Aristas: segmentos de calle con peso = tiempo estimado.
 */
public class GrafoVial {

    // Atributos
    private final Map<String, Interseccion> intersecciones;
    private final Map<String, List<Segmento>> listaAdyacencia;
    private final Map<Integer, Segmento> segmentosPorId;
    private int siguienteIdSegmento;

    // Estadísticas del último cálculo (para la traza)
    private int ultimasExtracciones;
    private int ultimasRelajaciones;

    public GrafoVial() {
        intersecciones = new HashMap<>();
        listaAdyacencia = new HashMap<>();
        segmentosPorId = new HashMap<>();
        siguienteIdSegmento = 1;
    }

    public void agregarInterseccion(Interseccion interseccion) {
        intersecciones.putIfAbsent(interseccion.getId(), interseccion);
        listaAdyacencia.putIfAbsent(interseccion.getId(), new ArrayList<>());
    }

    /** Agrega un segmento de una sola vía. */
    public Segmento agregarSegmento(String origen, String destino, String calle, double velocidadLibre) {
        if (!intersecciones.containsKey(origen) || !intersecciones.containsKey(destino)) {
            throw new IllegalArgumentException("Las intersecciones deben existir antes de unirlas");
        }
        Interseccion a = intersecciones.get(origen);
        Interseccion b = intersecciones.get(destino);
        double longitud = Math.hypot(a.getX() - b.getX(), a.getY() - b.getY()) * 1.2; // factor de curvatura
        Segmento s = new Segmento(siguienteIdSegmento++, origen, destino, calle, longitud, velocidadLibre);
        listaAdyacencia.get(origen).add(s);
        segmentosPorId.put(s.getId(), s);
        return s;
    }

    /** Una calle de doble vía son dos aristas dirigidas independientes. */
    public void agregarCalleDobleVia(String a, String b, String calle, double velocidadLibre) {
        agregarSegmento(a, b, calle, velocidadLibre);
        agregarSegmento(b, a, calle, velocidadLibre);
    }

    /**
     * Dijkstra con montículo mínimo. Devuelve la ruta más rápida para la franja horaria dada,
     * o null si el destino es inalcanzable. Los segmentos en "excluidos" se ignoran
     * (se usa para generar rutas alternativas).
     */
    public Ruta rutaMasRapida(String origen, String destino, int franja, Set<Integer> excluidos) {
        Map<String, Double> tiempos = new HashMap<>();
        Map<String, Segmento> llegoPor = new HashMap<>();
        Set<String> visitados = new HashSet<>();
        MonticuloMin<String> monticulo = new MonticuloMin<>();
        ultimasExtracciones = 0;
        ultimasRelajaciones = 0;

        for (String id : listaAdyacencia.keySet()) {
            tiempos.put(id, Double.POSITIVE_INFINITY);
        }
        tiempos.put(origen, 0.0);
        monticulo.insertar(origen, 0.0);

        while (!monticulo.estaVacio()) {
            String actual = monticulo.extraerMin();
            ultimasExtracciones++;
            if (!visitados.add(actual)) {
                continue; // entrada vieja del montículo
            }
            if (actual.equals(destino)) {
                break; // el destino ya tiene su tiempo definitivo
            }
            for (Segmento s : listaAdyacencia.get(actual)) {
                if (excluidos != null && excluidos.contains(s.getId())) {
                    continue;
                }
                double peso = s.tiempoMinutos(franja);
                if (Double.isInfinite(peso)) {
                    continue; // segmento cerrado
                }
                double nuevoTiempo = tiempos.get(actual) + peso;
                if (nuevoTiempo < tiempos.get(s.getDestino())) {
                    tiempos.put(s.getDestino(), nuevoTiempo);
                    llegoPor.put(s.getDestino(), s);
                    monticulo.insertar(s.getDestino(), nuevoTiempo);
                    ultimasRelajaciones++;
                }
            }
        }

        if (Double.isInfinite(tiempos.get(destino))) {
            return null;
        }
        return reconstruirRuta(origen, destino, llegoPor, tiempos.get(destino));
    }

    /** Recorre los predecesores desde el destino usando una pila y entrega la ruta en orden. */
    private Ruta reconstruirRuta(String origen, String destino, Map<String, Segmento> llegoPor, double minutos) {
        Pila<Segmento> pila = new Pila<>();
        String actual = destino;
        while (!actual.equals(origen)) {
            Segmento s = llegoPor.get(actual);
            pila.push(s);
            actual = s.getOrigen();
        }
        List<String> nodos = new ArrayList<>();
        List<Integer> segmentos = new ArrayList<>();
        double km = 0;
        nodos.add(origen);
        while (!pila.estaVacia()) {
            Segmento s = pila.pop();
            segmentos.add(s.getId());
            nodos.add(s.getDestino());
            km += s.getLongitudKm();
        }
        return new Ruta(nodos, segmentos, minutos, km);
    }

    /**
     * Genera hasta "cantidad" rutas distintas: la óptima y variantes que evitan
     * uno de sus segmentos. Se ordenan por tiempo con ordenamiento por inserción.
     */
    public List<Ruta> rutasAlternativas(String origen, String destino, int franja, int cantidad) {
        List<Ruta> rutas = new ArrayList<>();
        Ruta mejor = rutaMasRapida(origen, destino, franja, null);
        if (mejor == null) {
            return rutas;
        }
        rutas.add(mejor);
        for (int segmentoId : mejor.getSegmentos()) {
            Set<Integer> excluir = new HashSet<>();
            excluir.add(segmentoId);
            Ruta alterna = rutaMasRapida(origen, destino, franja, excluir);
            boolean repetida = false;
            for (Ruta r : rutas) {
                if (r.mismaRuta(alterna)) {
                    repetida = true;
                    break;
                }
            }
            if (alterna != null && !repetida) {
                rutas.add(alterna);
            }
        }
        ordenarPorInsercion(rutas);
        return rutas.subList(0, Math.min(cantidad, rutas.size()));
    }

    /** Ordenamiento por inserción (ascendente por minutos), como se vio en clase. */
    public static void ordenarPorInsercion(List<Ruta> rutas) {
        for (int i = 1; i < rutas.size(); i++) {
            Ruta actual = rutas.get(i);
            int j = i - 1;
            while (j >= 0 && rutas.get(j).getMinutos() > actual.getMinutos()) {
                rutas.set(j + 1, rutas.get(j));
                j--;
            }
            rutas.set(j + 1, actual);
        }
    }

    public void mostrarGrafo() {
        List<String> ids = new ArrayList<>(listaAdyacencia.keySet());
        Collections.sort(ids);
        for (String id : ids) {
            System.out.print("  " + intersecciones.get(id) + " -> ");
            for (Segmento s : listaAdyacencia.get(id)) {
                System.out.print("[S" + s.getId() + " a " + s.getDestino()
                        + (s.isCerrado() ? " CERRADO" : "") + "] ");
            }
            System.out.println();
        }
    }

    public Interseccion getInterseccion(String id) { return intersecciones.get(id); }
    public Collection<Interseccion> getIntersecciones() { return intersecciones.values(); }
    public Segmento getSegmento(int id) { return segmentosPorId.get(id); }
    public Collection<Segmento> getSegmentos() { return segmentosPorId.values(); }
    public int getUltimasExtracciones() { return ultimasExtracciones; }
    public int getUltimasRelajaciones() { return ultimasRelajaciones; }
}
