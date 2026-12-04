package club.persistencia;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;

import club.modelo.usuarios.Socio;
import club.servicios.ClubSeneca;
import modelo.ventas.Mensualidad;

public class RepositorioMensualidades {

    private static final String ARCHIVO = "mensualidades.csv";

    private static final String[] ENCABEZADO = {
            "loginSocio", "periodo", "fechaPago", "totalPagado", "valorImpuesto"
    };

    private RepositorioMensualidades() {
    }

    public static void guardar(Path carpeta, ClubSeneca club) {
        ArrayList<String[]> filas = new ArrayList<>();

        for (Mensualidad pago : club.getServicioComercio().getMensualidades()) {
            filas.add(new String[] {
                    pago.getSocio().getLogin(),
                    pago.getPeriodo().toString(),
                    pago.getFechaPago().toString(),
                    Double.toString(pago.getTotalPagado()),
                    Double.toString(pago.getValorImpuesto())
            });
        }

        Csv.escribir(carpeta.resolve(ARCHIVO), ENCABEZADO, filas);
    }

    public static void cargar(Path carpeta, ClubSeneca club) {
        Path archivo = carpeta.resolve(ARCHIVO);
        ArrayList<Mensualidad> pagos = new ArrayList<>();
        int numeroFila = 1;

        for (String[] fila : Csv.leer(archivo)) {
            numeroFila++;

            try {
                if (fila.length != ENCABEZADO.length) {
                    throw new IllegalArgumentException("Se esperaban cinco columnas.");
                }

                Socio socio = club.getSocio(fila[0]);
                if (socio == null) {
                    throw new IllegalArgumentException("Socio desconocido: " + fila[0]);
                }

                Mensualidad pago = new Mensualidad(
                        socio,
                        YearMonth.parse(fila[1]),
                        LocalDate.parse(fila[2]),
                        Double.parseDouble(fila[3]),
                        Double.parseDouble(fila[4])
                );

                pagos.add(pago);

            } catch (RuntimeException e) {
                throw new IllegalArgumentException(
                        "Error en " + archivo + ", fila " + numeroFila
                                + ": " + e.getMessage(), e
                );
            }
        }

        club.getServicioComercio().reemplazarMensualidades(pagos);
    }
}