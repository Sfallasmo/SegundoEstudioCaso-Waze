import java.util.*;

/**
 * Simulación simplificada de las estructuras de datos de Waze.
 * Segundo estudio de caso - SOFT-10 Estructuras de Datos (Universidad CENFOTEC).
 * Los datos del mapa son ilustrativos; no corresponden a mediciones reales.
 */
public class Main {

    private static final Scanner entrada = new Scanner(System.in);
    private static final List<String> nombresConductores = new ArrayList<>();
    private static final List<String> tokens = new ArrayList<>();

    public static void main(String[] args) {
        ServidorWaze servidor = crearServidor();
        iniciarConductores(servidor);

        if (args.length > 0 && args[0].equals("--demo")) {
            demostracion(servidor);
            return;
        }

        int opcion;
        do {
            mostrarMenu();
            opcion = leerEntero("Seleccione una opción: ");
            switch (opcion) {
                case 1 -> servidor.getGrafo().mostrarGrafo();
                case 2 -> {
                    int c = elegirConductor();
                    System.out.print("Destino (puede escribir solo el inicio del nombre): ");
                    String destino = entrada.nextLine();
                    int franja = leerFranja();
                    imprimirRutas(servidor.calcularRuta(tokens.get(c), destino, franja));
                }
                case 3 -> {
                    int c = elegirConductor();
                    System.out.println("Tipo: 1) Accidente 2) Embotellamiento 3) Peligro 4) Cierre");
                    int t = leerEntero("Tipo: ");
                    if (t < 1 || t > 4) {
                        System.out.println("Tipo no válido.");
                        break;
                    }
                    Reporte r = servidor.reportarIncidente(tokens.get(c), Reporte.Tipo.values()[t - 1],
                            System.currentTimeMillis());
                    System.out.println(r == null ? "Reporte rechazado." : "Reporte en cola: " + r);
                }
                case 4 -> servidor.procesarReportes(leerFranja());
                case 5 -> {
                    int c = elegirConductor();
                    int id = leerEntero("Número de reporte: ");
                    int v = leerEntero("1) Sigue ahí  2) Ya no está: ");
                    servidor.reaccionar(tokens.get(c), id, v == 1);
                }
                case 6 -> {
                    System.out.print("Texto a buscar: ");
                    for (Lugar l : servidor.buscarLugares(entrada.nextLine())) {
                        System.out.println("  - " + l.getNombre());
                    }
                }
                case 7 -> servidor.mostrarReportes();
                case 8 -> servidor.listarLugares();
                case 9 -> demostracion(servidor);
                case 0 -> System.out.println("Saliendo del sistema...");
                default -> System.out.println("Opción no válida.");
            }
        } while (opcion != 0);
    }

    private static ServidorWaze crearServidor() {
        GrafoVial g = new GrafoVial();
        g.agregarInterseccion(new Interseccion("A", "La Sabana", 1.0, 4.0));
        g.agregarInterseccion(new Interseccion("B", "Paseo Colón", 2.5, 4.2));
        g.agregarInterseccion(new Interseccion("C", "Plaza de la Cultura", 4.0, 4.0));
        g.agregarInterseccion(new Interseccion("D", "Barrio Escalante", 5.5, 4.3));
        g.agregarInterseccion(new Interseccion("E", "Rotonda de la Hispanidad", 6.6, 3.7));
        g.agregarInterseccion(new Interseccion("F", "San Pedro", 8.0, 4.0));
        g.agregarInterseccion(new Interseccion("G", "Zapote", 6.0, 2.4));
        g.agregarInterseccion(new Interseccion("H", "Curridabat", 9.2, 2.4));
        g.agregarInterseccion(new Interseccion("I", "Barrio Amón", 4.2, 5.2));
        g.agregarInterseccion(new Interseccion("J", "Guadalupe", 6.2, 6.0));

        g.agregarCalleDobleVia("A", "B", "Paseo Colón", 40);
        g.agregarCalleDobleVia("B", "C", "Avenida Segunda", 30);
        g.agregarCalleDobleVia("C", "D", "Avenida Central", 30);
        g.agregarCalleDobleVia("D", "E", "Calle 33", 30);
        g.agregarCalleDobleVia("E", "F", "Avenida Central", 35);
        g.agregarCalleDobleVia("F", "H", "Calle Central", 35);
        g.agregarCalleDobleVia("E", "G", "Circunvalación", 50);
        g.agregarCalleDobleVia("G", "H", "Circunvalación", 50);
        g.agregarCalleDobleVia("A", "G", "Circunvalación", 60);
        g.agregarCalleDobleVia("C", "G", "Calle 7", 30);
        g.agregarCalleDobleVia("C", "I", "Calle 3", 25);
        g.agregarCalleDobleVia("I", "J", "Calle Blancos", 35);
        g.agregarCalleDobleVia("J", "F", "Ruta 202", 40);
        g.agregarCalleDobleVia("D", "J", "Calle 35", 30);
        g.agregarSegmento("B", "I", "Avenida 7 (una vía)", 35);

        ServidorWaze s = new ServidorWaze(g, 12, 8);
        s.agregarLugar(new Lugar("Universidad de Costa Rica", "F"));
        s.agregarLugar(new Lugar("Teatro Nacional", "C"));
        s.agregarLugar(new Lugar("Estadio Nacional", "A"));
        s.agregarLugar(new Lugar("Mall San Pedro", "E"));
        s.agregarLugar(new Lugar("Terra Mall", "H"));
        s.agregarLugar(new Lugar("Hospital Calderón Guardia", "D"));
        s.agregarLugar(new Lugar("Mercado Central", "B"));
        s.agregarLugar(new Lugar("Museo de los Niños", "I"));
        s.agregarLugar(new Lugar("Universidad Latina", "F"));
        s.agregarLugar(new Lugar("Mall Paseo Metrópoli", "H"));
        return s;
    }

    private static void iniciarConductores(ServidorWaze s) {
        s.setTraza(false);
        agregarConductor(s, "stacy.fallas", 1.1, 4.1);   // en La Sabana
        agregarConductor(s, "conductor.dos", 6.35, 3.03);    // Circunvalación, sentido Zapote -> Hispanidad
        agregarConductor(s, "conductor.tres", 6.40, 3.10);   // cerca del mismo tramo
        agregarConductor(s, "conductor.cuatro", 6.30, 2.95); // cerca del mismo tramo
        s.setTraza(true);
    }

    private static void agregarConductor(ServidorWaze s, String usuario, double x, double y) {
        nombresConductores.add(usuario);
        tokens.add(s.iniciarSesion(usuario, x, y));
    }

    /** Recorrido automático de las dos operaciones descritas en el documento. */
    private static void demostracion(ServidorWaze s) {
        long ahora = System.currentTimeMillis();
        int franja = 30; // 07:30, hora pico

        System.out.println("\n===== OPERACIÓN 1: CALCULAR RUTA =====");
        imprimirRutas(s.calcularRuta(tokens.get(0), "universidad de c", franja));

        System.out.println("\n===== OPERACIÓN 2: REPORTAR UN INCIDENTE =====");
        Reporte r = s.reportarIncidente(tokens.get(1), Reporte.Tipo.ACCIDENTE, ahora);
        System.out.println("   Reporte creado: " + r);
        s.procesarReportes(franja);

        System.out.println("\n===== CONTROLES DE SEGURIDAD =====");
        System.out.println(" Token falso:");
        s.reportarIncidente("token-inventado-por-un-script", Reporte.Tipo.CIERRE, ahora);
        System.out.println(" Reporte lejos de cualquier calle (posible GPS falsificado):");
        s.moverConductor(tokens.get(3), 11.5, 7.5);
        s.reportarIncidente(tokens.get(3), Reporte.Tipo.CIERRE, ahora);
        s.moverConductor(tokens.get(3), 6.30, 2.95);
        System.out.println(" Exceso de reportes del mismo conductor:");
        s.moverConductor(tokens.get(2), 4.15, 4.6); // se traslada a la Calle 3
        s.setTraza(false);
        s.reportarIncidente(tokens.get(2), Reporte.Tipo.PELIGRO, ahora);
        s.reportarIncidente(tokens.get(2), Reporte.Tipo.PELIGRO, ahora);
        s.reportarIncidente(tokens.get(2), Reporte.Tipo.PELIGRO, ahora);
        s.setTraza(true);
        s.reportarIncidente(tokens.get(2), Reporte.Tipo.PELIGRO, ahora);
        s.setTraza(false);
        s.procesarReportes(franja);
        s.moverConductor(tokens.get(2), 6.40, 3.10);
        s.setTraza(true);

        System.out.println("\n===== VALIDACIÓN COMUNITARIA DEL REPORTE R1 =====");
        s.reaccionar(tokens.get(2), 1, false);
        s.reaccionar(tokens.get(3), 1, false);
        System.out.println(" Ruta recalculada sin el accidente:");
        s.setTraza(false);
        imprimirRutas(s.calcularRuta(tokens.get(0), "Universidad de Costa Rica", franja));
        s.setTraza(true);
    }

    private static void imprimirRutas(List<Ruta> rutas) {
        for (int i = 0; i < rutas.size(); i++) {
            System.out.println("   " + (i == 0 ? "Ruta sugerida: " : "Alternativa " + i + ":  ") + rutas.get(i));
        }
    }

    private static void mostrarMenu() {
        System.out.println("\n===== SIMULADOR DE ESTRUCTURAS DE DATOS DE WAZE =====");
        System.out.println("1. Mostrar grafo vial (lista de adyacencia)");
        System.out.println("2. Calcular ruta");
        System.out.println("3. Reportar incidente");
        System.out.println("4. Procesar cola de reportes");
        System.out.println("5. Confirmar o negar un reporte");
        System.out.println("6. Buscar lugar (búsqueda binaria)");
        System.out.println("7. Ver reportes");
        System.out.println("8. Ver lugares ordenados");
        System.out.println("9. Ejecutar demostración");
        System.out.println("0. Salir");
    }

    private static int elegirConductor() {
        for (int i = 0; i < nombresConductores.size(); i++) {
            System.out.println("  " + (i + 1) + ") " + nombresConductores.get(i));
        }
        int c;
        do {
            c = leerEntero("Conductor: ") - 1;
        } while (c < 0 || c >= nombresConductores.size());
        return c;
    }

    private static int leerFranja() {
        while (true) {
            System.out.print("Hora de salida (HH:MM): ");
            String texto = entrada.nextLine().trim();
            try {
                String[] partes = texto.split(":");
                int h = Integer.parseInt(partes[0]);
                int m = (partes.length > 1) ? Integer.parseInt(partes[1]) : 0;
                if (h >= 0 && h < 24 && m >= 0 && m < 60) {
                    return h * 4 + m / 15;
                }
            } catch (NumberFormatException e) {
                // se vuelve a pedir
            }
            System.out.println("Hora no válida.");
        }
    }

    private static int leerEntero(String mensaje) {
        while (true) {
            System.out.print(mensaje);
            String texto = entrada.nextLine().trim();
            try {
                return Integer.parseInt(texto);
            } catch (NumberFormatException e) {
                System.out.println("Debe ingresar un número entero.");
            }
        }
    }
}
