package club.persistencia;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Date;

import club.modelo.usuarios.Administrador;
import club.modelo.usuarios.Empleado;
import club.modelo.usuarios.Turno;
import club.modelo.usuarios.Usuario;
import club.modelo.usuarios.cambioTurno;
import club.servicios.ClubSeneca;

public class RepositorioCambiosTurno {

    private static final String ARCHIVO = "cambios_turno.csv";

    private static final String[] ENCABEZADO = {
            "loginEmpleado", "loginAdministrador", "indiceTurno",
            "fechaSolicitudMs", "nuevaFechaMs", "nuevaHoraInicio",
            "nuevaHoraFinal", "estado"
    };

    private RepositorioCambiosTurno() {
    }

    public static void guardar(Path carpeta, ClubSeneca club) {
        ArrayList<String[]> filas = new ArrayList<>();

        for (Empleado empleado : club.getEmpleados()) {
            for (cambioTurno solicitud : empleado.getCambiosTurno()) {
                int indice = empleado.getTurnos().indexOf(solicitud.getTurno());

                if (indice < 0) {
                    throw new IllegalStateException(
                            "No se encontró el turno de la solicitud de "
                                    + empleado.getLogin()
                    );
                }

                filas.add(new String[] {
                        empleado.getLogin(),
                        solicitud.getAdministrador().getLogin(),
                        Integer.toString(indice),
                        Long.toString(solicitud.getFecha().getTime()),
                        Long.toString(solicitud.getNuevaFecha().getTime()),
                        solicitud.getNuevaHoraInicio(),
                        solicitud.getNuevaHoraFinal(),
                        solicitud.getEstado()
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
                    throw new IllegalArgumentException("Se esperaban ocho columnas.");
                }

                Usuario solicitante = club.buscarUsuario(fila[0]);
                Usuario responsable = club.buscarUsuario(fila[1]);

                if (!(solicitante instanceof Empleado empleado)) {
                    throw new IllegalArgumentException("Empleado desconocido: " + fila[0]);
                }

                if (!(responsable instanceof Administrador administrador)) {
                    throw new IllegalArgumentException(
                            "Administrador desconocido: " + fila[1]
                    );
                }

                int indice = Integer.parseInt(fila[2]);
                if (indice < 0 || indice >= empleado.getTurnos().size()) {
                    throw new IllegalArgumentException(
                            "No se encontró el turno indicado para " + empleado.getLogin()
                    );
                }

                Turno turno = empleado.getTurnos().get(indice);
                Date fechaSolicitud = new Date(Long.parseLong(fila[3]));
                Date nuevaFecha = new Date(Long.parseLong(fila[4]));

                cambioTurno solicitud = new cambioTurno(
                        fechaSolicitud, turno, administrador, nuevaFecha, fila[5], fila[6]
                );

                if (!"Pendiente".equals(fila[7])) {
                    solicitud.setEstado(fila[7]);
                }

                empleado.agregarCambioTurno(solicitud);
                administrador.agregarCambioTurno(solicitud);

            } catch (RuntimeException e) {
                throw new IllegalArgumentException(
                        "Error en " + ARCHIVO + ", fila " + numeroFila
                                + ": " + e.getMessage(), e
                );
            }
        }
    }
}