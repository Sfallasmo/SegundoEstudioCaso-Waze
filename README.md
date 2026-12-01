# Segundo estudio de caso: estructuras de datos en Waze

**Curso:** SOFT-10 Estructuras de Datos, sección SCV4 (Universidad CENFOTEC, C3-2026)
**Docente:** Romario Salas Cerdas
**Estudiante:** Stacy Sofía Fallas Morales

Simulación simplificada en Java de las estructuras de datos que intervienen en Waze. El programa acompaña al documento del estudio de caso y reproduce las dos operaciones representadas gráficamente en él:

1. **Calcular una ruta**: tabla hash de sesiones → árbol cuádruple (ajuste de la posición GPS) → arreglo ordenado con búsqueda binaria (destino) → grafo vial con Dijkstra y montículo mínimo → pila (reconstrucción) → ordenamiento por inserción (rutas alternativas) → índice invertido segmento → conductores.
2. **Reportar un incidente**: tabla hash de sesiones (validación) → árbol cuádruple (segmento más cercano) → cola FIFO de reportes → tabla hash de reportes por segmento → actualización del peso de la arista → índice invertido y recálculo de la ruta de los conductores afectados.

Los datos del mapa (intersecciones de San José, distancias y velocidades) son ilustrativos. El funcionamiento interno real de Waze no es público; el modelo se basa en la documentación disponible de la plataforma y en el material del curso.

## Estructura del proyecto

| Archivo | Estructura de datos | Rol |
|---|---|---|
| `GrafoVial.java` | Grafo dirigido y ponderado (lista de adyacencia con `HashMap`) | Red vial; Dijkstra y rutas alternativas |
| `Interseccion.java` | Vértice | Cruce del mapa |
| `Segmento.java` | Arista + arreglo de 96 velocidades históricas | Tramo de calle; peso = tiempo estimado |
| `MonticuloMin.java` | Montículo binario mínimo (cola de prioridad) | Siguiente intersección a explorar en Dijkstra |
| `Pila.java` | Pila dinámica | Reconstrucción de la ruta destino → origen |
| `Cola.java` | Cola dinámica FIFO | Búfer de reportes entrantes |
| `ArbolCuadruple.java` | Árbol cuádruple (quadtree) | Índice espacial: punto más cercano y búsqueda por radio |
| `ServidorWaze.java` | Tablas hash (sesiones, reportes, índice invertido) y arreglo ordenado | Orquesta las operaciones y los controles de seguridad |
| `Sesion.java`, `Reporte.java`, `Lugar.java`, `Ruta.java`, `PuntoMapa.java` | Clases de datos | Información de cada entidad |
| `Main.java` | — | Menú y demostración |

## Ejecución

```bash
javac -d out src/*.java
java -cp out Main            # menú interactivo
java -cp out Main --demo     # demostración automática de las dos operaciones
```

En Windows, si las tildes no se muestran bien en la consola, ejecute `chcp 65001` antes o use `java -Dstdout.encoding=UTF-8 -cp out Main`.

## Controles de seguridad simulados

- Token de sesión aleatorio (`SecureRandom`); las solicitudes con un token inexistente se rechazan.
- Alias seudonimizado con SHA-256 y una sal secreta: los reportes no exponen el identificador real.
- Límite de 3 reportes por minuto por conductor.
- Un reporte solo se acepta si el conductor está a menos de 600 m de un segmento.
- Validación comunitaria: con dos "ya no está" y ningún "sigue ahí", el reporte se elimina y el peso de la arista se restaura.
