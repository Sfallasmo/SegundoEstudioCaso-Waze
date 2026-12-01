import java.util.ArrayList;
import java.util.List;

/**
 * Índice espacial jerárquico (quadtree). Cada nodo cubre un rectángulo del mapa;
 * cuando se llena, se divide en cuatro cuadrantes (NO, NE, SO, SE).
 * Permite responder "¿qué hay cerca de este punto?" sin recorrer todo el mapa,
 * de forma análoga a las celdas jerárquicas que usan los sistemas de mapas.
 */
public class ArbolCuadruple {

    private static final int CAPACIDAD = 4;

    // Atributos del nodo
    private final double minX, minY, maxX, maxY;
    private final List<PuntoMapa> puntos;
    private ArbolCuadruple noroeste, noreste, suroeste, sureste;
    private boolean dividido;

    public ArbolCuadruple(double minX, double minY, double maxX, double maxY) {
        this.minX = minX;
        this.minY = minY;
        this.maxX = maxX;
        this.maxY = maxY;
        this.puntos = new ArrayList<>();
        this.dividido = false;
    }

    private boolean contiene(double x, double y) {
        return x >= minX && x <= maxX && y >= minY && y <= maxY;
    }

    public boolean insertar(PuntoMapa punto) {
        if (!contiene(punto.getX(), punto.getY())) {
            return false;
        }
        if (!dividido && puntos.size() < CAPACIDAD) {
            puntos.add(punto);
            return true;
        }
        if (!dividido) {
            dividir();
        }
        return noroeste.insertar(punto) || noreste.insertar(punto)
                || suroeste.insertar(punto) || sureste.insertar(punto);
    }

    public boolean eliminar(String referencia, PuntoMapa.Tipo tipo) {
        for (int i = 0; i < puntos.size(); i++) {
            PuntoMapa p = puntos.get(i);
            if (p.getReferencia().equals(referencia) && p.getTipo() == tipo) {
                puntos.remove(i);
                return true;
            }
        }
        if (dividido) {
            return noroeste.eliminar(referencia, tipo) || noreste.eliminar(referencia, tipo)
                    || suroeste.eliminar(referencia, tipo) || sureste.eliminar(referencia, tipo);
        }
        return false;
    }

    private void dividir() {
        double medioX = (minX + maxX) / 2;
        double medioY = (minY + maxY) / 2;
        noroeste = new ArbolCuadruple(minX, medioY, medioX, maxY);
        noreste = new ArbolCuadruple(medioX, medioY, maxX, maxY);
        suroeste = new ArbolCuadruple(minX, minY, medioX, medioY);
        sureste = new ArbolCuadruple(medioX, minY, maxX, medioY);
        dividido = true;
        // Los puntos existentes se redistribuyen en los hijos
        for (PuntoMapa p : puntos) {
            if (!(noroeste.insertar(p) || noreste.insertar(p) || suroeste.insertar(p) || sureste.insertar(p))) {
                throw new IllegalStateException("Punto fuera de los límites");
            }
        }
        puntos.clear();
    }

    // ¿El círculo de búsqueda toca el rectángulo de este nodo?
    private boolean intersecaCirculo(double cx, double cy, double radio) {
        double dx = Math.max(minX - cx, Math.max(0, cx - maxX));
        double dy = Math.max(minY - cy, Math.max(0, cy - maxY));
        return dx * dx + dy * dy <= radio * radio;
    }

    /** Devuelve los puntos de un tipo dentro de un radio; descarta cuadrantes completos que no tocan el círculo. */
    public List<PuntoMapa> buscarEnRadio(double cx, double cy, double radio, PuntoMapa.Tipo tipo) {
        List<PuntoMapa> encontrados = new ArrayList<>();
        buscarEnRadio(cx, cy, radio, tipo, encontrados);
        return encontrados;
    }

    private void buscarEnRadio(double cx, double cy, double radio, PuntoMapa.Tipo tipo, List<PuntoMapa> salida) {
        if (!intersecaCirculo(cx, cy, radio)) {
            return;
        }
        for (PuntoMapa p : puntos) {
            if (p.getTipo() == tipo && p.distanciaA(cx, cy) <= radio) {
                salida.add(p);
            }
        }
        if (dividido) {
            noroeste.buscarEnRadio(cx, cy, radio, tipo, salida);
            noreste.buscarEnRadio(cx, cy, radio, tipo, salida);
            suroeste.buscarEnRadio(cx, cy, radio, tipo, salida);
            sureste.buscarEnRadio(cx, cy, radio, tipo, salida);
        }
    }

    /** Punto más cercano de un tipo: amplía el radio hasta encontrar candidatos. */
    public PuntoMapa masCercano(double cx, double cy, PuntoMapa.Tipo tipo, double radioMaximo) {
        for (double radio = 0.25; radio <= radioMaximo; radio *= 2) {
            List<PuntoMapa> candidatos = buscarEnRadio(cx, cy, radio, tipo);
            if (!candidatos.isEmpty()) {
                PuntoMapa mejor = candidatos.get(0);
                for (PuntoMapa p : candidatos) {
                    if (p.distanciaA(cx, cy) < mejor.distanciaA(cx, cy)) {
                        mejor = p;
                    }
                }
                return mejor;
            }
        }
        return null;
    }
}
