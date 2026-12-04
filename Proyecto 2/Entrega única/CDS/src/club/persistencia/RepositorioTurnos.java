package club.persistencia;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;

import club.modelo.usuarios.Empleado;
import club.modelo.usuarios.Turno;
import club.modelo.usuarios.Usuario;
import club.servicios.ClubSeneca;

public class RepositorioTurnos {

    private static final String ARCHIVO = "turnos.csv";
    private static final String[] ENCABEZADO = {
            "loginEmpleado", "fecha", "horaInicio", "horaFinal"
    };

    private RepositorioTurnos() {
    }

    public static void cargar(Path carpeta, ClubSeneca club) {
        Path archivo = carpeta.resolve(ARCHIVO);
        if (Files.notExists(archivo)) {
            return;
        }

        int numeroFila = 1;
        for (String[] fila : Csv.leer(archivo)) {
            numeroFila++;

            try {
                if (fila.length != ENCABEZADO.length) {
                    throw new IllegalArgumentException("Se esperaban cuatro columnas.");
                }

                Usuario usuario = club.buscarUsuario(fila[0]);
                if (!(usuario instanceof Empleado empleado)) {
                    throw new IllegalArgumentException("Empleado desconocido: " + fila[0]);
                }

                LocalDate dia = LocalDate.parse(fila[1]);
                LocalTime inicio = LocalTime.parse(fila[2]);
                LocalTime fin = LocalTime.parse(fila[3]);

                if (!inicio.isBefore(fin)) {
                    throw new IllegalArgumentException(
                            "La hora inicial debe ser anterior a la final."
                    );
                }

                Date fecha = Date.from(dia.atStartOfDay(ZoneId.systemDefault()).toInstant());
                empleado.agregarTurno(new Turno(fecha, fila[2], fila[3]));

            } catch (RuntimeException e) {
                throw new IllegalArgumentException(
                        "Error en turnos.csv, fila " + numeroFila + ": " + e.getMessage(), e
                );
            }
        }
    }

    public static void guardar(Path carpeta, ClubSeneca club) {
        ArrayList<String[]> filas = new ArrayList<>();

        for (Empleado empleado : club.getEmpleados()) {
            for (Turno turno : empleado.getTurnos()) {
                LocalDate dia = turno.getFecha().toInstant()
                        .atZone(ZoneId.systemDefault()).toLocalDate();

                filas.add(new String[] {
                        empleado.getLogin(),
                        dia.toString(),
                        turno.getHoraInicio(),
                        turno.getHoraFinal()
                });
            }
        }

        Csv.escribir(carpeta.resolve(ARCHIVO), ENCABEZADO, filas);
    }
}