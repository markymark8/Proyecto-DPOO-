package club.persistencia;

import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;

import club.modelo.usuarios.Empleado;
import club.modelo.usuarios.SugerenciaProducto;
import club.modelo.usuarios.Usuario;
import club.servicios.ClubSeneca;

public class RepositorioSugerencias {

    private static final String ARCHIVO = "sugerencias.csv";

    private static final String[] ENCABEZADO = {
            "loginEmpleado", "nombreCodificado", "area",
            "tipo", "motivoCodificado", "estado"
    };

    private RepositorioSugerencias() {
    }

    public static void guardar(Path carpeta, ClubSeneca club) {
        ArrayList<String[]> filas = new ArrayList<>();

        for (Empleado empleado : club.getEmpleados()) {
            for (SugerenciaProducto sugerencia : empleado.getSugerenciasProducto()) {
                filas.add(new String[] {
                        empleado.getLogin(),
                        URLEncoder.encode(sugerencia.getNombre(), StandardCharsets.UTF_8),
                        sugerencia.getArea(),
                        sugerencia.getTipo(),
                        URLEncoder.encode(sugerencia.getMotivo(), StandardCharsets.UTF_8),
                        sugerencia.getEstado()
                });
            }
        }

        Csv.escribir(carpeta.resolve(ARCHIVO), ENCABEZADO, filas);
    }

    public static void cargar(Path carpeta, ClubSeneca club) {
        int numeroFila = 1;

        for (String[] fila : Csv.leer(carpeta.resolve(ARCHIVO))) {
            numeroFila++;

            try {
                if (fila.length != ENCABEZADO.length) {
                    throw new IllegalArgumentException("Se esperaban seis columnas.");
                }

                Usuario usuario = club.buscarUsuario(fila[0]);
                if (!(usuario instanceof Empleado empleado)) {
                    throw new IllegalArgumentException(
                            "Empleado desconocido: " + fila[0]
                    );
                }

                String nombre = URLDecoder.decode(fila[1], StandardCharsets.UTF_8);
                String motivo = URLDecoder.decode(fila[4], StandardCharsets.UTF_8);

                SugerenciaProducto sugerencia = new SugerenciaProducto(
                        empleado, nombre, fila[2], fila[3], motivo
                );

                switch (fila[5]) {
                    case "Aprobada" -> sugerencia.resolver(true);
                    case "Rechazada" -> sugerencia.resolver(false);
                    case "Pendiente" -> {
                        // El constructor ya deja la sugerencia pendiente.
                    }
                    default -> throw new IllegalArgumentException(
                            "Estado de sugerencia desconocido: " + fila[5]
                    );
                }

                empleado.agregarSugerenciaProducto(sugerencia);

            } catch (RuntimeException e) {
                throw new IllegalArgumentException(
                        "Error en " + ARCHIVO + ", fila " + numeroFila
                                + ": " + e.getMessage(), e
                );
            }
        }
    }
}