package club.persistencia;

import java.nio.file.Path;
import java.util.ArrayList;

import club.modelo.usuarios.Usuario;
import club.servicios.ClubSeneca;
import modelo.ventas.venta;
import java.util.Date;
import club.modelo.usuarios.Socio;
import club.modelo.usuarios.Empleado;

public class RepositorioVentas {

    private static final String ARCHIVO = "ventas.csv";

    private static final String[] ENCABEZADO = {
        "loginComprador",
        "fechaMilisegundos",
        "seccion",
        "subtotal",
        "descuento",
        "impuesto",
        "propina",
        "puntosRedimidos",
        "totalPagado",
        "puntosGanados"
    };

    private RepositorioVentas() {
    }

    public static void guardar(Path carpeta, ClubSeneca club) {
        ArrayList<String[]> filas = new ArrayList<>();

        for (venta compra : club.getServicioComercio().getVentas()) {
            filas.add(crearFila(compra));
        }

        Csv.escribir(carpeta.resolve(ARCHIVO), ENCABEZADO, filas);
    }
    
    public static void cargar(Path carpeta, ClubSeneca club) {
        ArrayList<venta> ventasLeidas = new ArrayList<>();
        int numeroFila = 2; // La fila 1 contiene el encabezado.

        for (String[] fila : Csv.leer(carpeta.resolve(ARCHIVO))) {
            try {
                ventasLeidas.add(leerVenta(fila, club));
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException(
                    "Error en ventas.csv, fila " + numeroFila + ": " + e.getMessage(),
                    e
                );
            }

            numeroFila++;
        }

        for (venta compra : ventasLeidas) {
            club.getServicioComercio().registrarVenta(compra);

            if (compra.getSocio() != null) {
                compra.getSocio().agregarVenta(compra);
            } else {
                compra.getEmpleado().agregarVenta(compra);
            }
        }
    }

    private static venta leerVenta(String[] fila, ClubSeneca club) {
        if (fila.length != ENCABEZADO.length) {
            throw new IllegalArgumentException(
                "Se esperaban " + ENCABEZADO.length + " columnas."
            );
        }

        Usuario usuario = club.buscarUsuario(fila[0]);
        Socio socio = null;
        Empleado empleado = null;

        if (usuario instanceof Socio socioEncontrado) {
            socio = socioEncontrado;
        } else if (usuario instanceof Empleado empleadoEncontrado) {
            empleado = empleadoEncontrado;
        } else {
            throw new IllegalArgumentException(
                "No se encontró al comprador con login " + fila[0] + "."
            );
        }

        String seccion = fila[2];

        if (!seccion.equals("Tienda") && !seccion.equals("Cafetería")) {
            throw new IllegalArgumentException("Sección desconocida: " + seccion);
        }

        Date fecha = new Date(Long.parseLong(fila[1]));
        double subtotal = Double.parseDouble(fila[3]);
        double descuento = Double.parseDouble(fila[4]);
        double impuesto = Double.parseDouble(fila[5]);
        double propina = Double.parseDouble(fila[6]);
        int puntosRedimidos = Integer.parseInt(fila[7]);
        double totalPagado = Double.parseDouble(fila[8]);
        int puntosGanados = Integer.parseInt(fila[9]);

        venta.ResumenCobro resumen = new venta.ResumenCobro(
            seccion, subtotal, impuesto, propina, puntosRedimidos
        );

        return venta.restaurar(
            fecha, totalPagado, descuento, puntosGanados,
            socio, empleado, resumen
        );
    }

    private static String[] crearFila(venta compra) {
        venta.ResumenCobro resumen = compra.getResumenCobro();

        if (resumen == null) {
            throw new IllegalStateException(
                "La venta registrada no tiene resumen de cobro."
            );
        }

        Usuario comprador = compra.getSocio();

        if (comprador == null) {
            comprador = compra.getEmpleado();
        }

        if (comprador == null) {
            throw new IllegalStateException(
                "La venta registrada no tiene comprador."
            );
        }

        return new String[] {
            comprador.getLogin(),
            String.valueOf(compra.getFecha().getTime()),
            resumen.seccion(),
            String.valueOf(resumen.subtotal()),
            String.valueOf(compra.getDescuento()),
            String.valueOf(resumen.impuesto()),
            String.valueOf(resumen.propina()),
            String.valueOf(resumen.puntosRedimidos()),
            String.valueOf(compra.getTotal()),
            String.valueOf((int) compra.getPuntos())
        };
    }
}