package club.pruebas;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;

import org.junit.jupiter.api.Test;

import club.modelo.usuarios.Socio;
import club.modelo.usuarios.Usuario;
import club.servicios.ClubSeneca;
import club.servicios.IngresoDiario;
import club.servicios.ServicioComercio;
import modelo.ventas.Mensualidad;
import modelo.ventas.venta;

import java.nio.file.Path;

import org.junit.jupiter.api.io.TempDir;

import club.persistencia.RepositorioMensualidades;
import club.persistencia.RepositorioUsuarios;
import club.persistencia.RepositorioVentas;

class IngresosComercioTest {

    private static final double TOLERANCIA = 0.01;

    @Test
    void calculaCincoDiasConLosTresRubrosYExcluyeVentasFueraDelRango() {
        ClubSeneca club = new ClubSeneca();
        ServicioComercio comercio = club.getServicioComercio();
        LocalDate inicio = LocalDate.of(2026, 12, 1);

        Socio socio = new Socio(
                "socio-prueba", "Socio de prueba",
                Usuario.hash("1234"), LocalDate.of(2000, 1, 1)
        );
        club.registrarUsuario(socio);

        // $100.000 en productos menos $10.000 de descuento.
        // Sobre $90.000 se cobran $17.100 de IVA.
        registrarVenta(comercio, socio, inicio, "Tienda",
                100000, 10000, 17100, 0, 0, 107100);

        // $50.000 en productos, $4.000 de impuesto y $5.000 de propina.
        // Los puntos cubren la mitad del cobro de $59.000.
        registrarVenta(comercio, socio, inicio, "Cafetería",
                50000, 0, 4000, 5000, 29500, 29500);

        // La mensualidad corresponde a noviembre y se paga el 1 de diciembre.
        comercio.registrarMensualidad(new Mensualidad(
                socio, YearMonth.of(2026, 11), inicio, 110000, 10000
        ));

        // El quinto día sí pertenece al rango.
        registrarVenta(comercio, socio, inicio.plusDays(4), "Tienda",
                20000, 0, 3800, 0, 0, 23800);

        // El sexto día queda fuera del rango.
        registrarVenta(comercio, socio, inicio.plusDays(5), "Tienda",
                30000, 0, 5700, 0, 0, 35700);

        List<IngresoDiario> dias = comercio.calcularIngresosCincoDias(inicio);

        assertEquals(5, dias.size());

        for (int indice = 0; indice < dias.size(); indice++) {
            assertEquals(inicio.plusDays(indice), dias.get(indice).fecha());
        }

        verificarImportes(dias.get(0), 90000, 25000, 100000);
        verificarImportes(dias.get(1), 0, 0, 0);
        verificarImportes(dias.get(2), 0, 0, 0);
        verificarImportes(dias.get(3), 0, 0, 0);
        verificarImportes(dias.get(4), 20000, 0, 0);
    }
    
    @Test
    void recuperaLosIngresosDesdeLosArchivosCsv(@TempDir Path carpetaDatos) {
        LocalDate fecha = LocalDate.of(2026, 12, 3);

        ClubSeneca original = new ClubSeneca();
        ServicioComercio comercio = original.getServicioComercio();

        Socio socio = new Socio(
                "socio-prueba", "Socio de prueba",
                Usuario.hash("1234"), LocalDate.of(2000, 1, 1)
        );
        original.registrarUsuario(socio);

        // Productos por $50.000, impuesto de $4.000 y propina de $5.000.
        // Los puntos cubren la mitad del cobro de $59.000.
        registrarVenta(comercio, socio, fecha, "Cafetería",
                50000, 0, 4000, 5000, 29500, 29500);

        comercio.registrarMensualidad(new Mensualidad(
                socio, YearMonth.of(2026, 11), fecha, 110000, 10000
        ));

        RepositorioUsuarios.guardar(carpetaDatos, original);
        RepositorioVentas.guardar(carpetaDatos, original);
        RepositorioMensualidades.guardar(carpetaDatos, original);

        ClubSeneca recuperado = new ClubSeneca();
        RepositorioUsuarios.cargar(carpetaDatos, recuperado);
        RepositorioVentas.cargar(carpetaDatos, recuperado);
        RepositorioMensualidades.cargar(carpetaDatos, recuperado);

        ServicioComercio comercioRecuperado = recuperado.getServicioComercio();
        assertEquals(1, comercioRecuperado.getVentas().size());
        assertEquals(1, comercioRecuperado.getMensualidades().size());

        IngresoDiario dia = comercioRecuperado
                .calcularIngresosCincoDias(fecha).get(0);

        assertEquals(fecha, dia.fecha());
        verificarImportes(dia, 0, 25000, 100000);
    }

    private void registrarVenta(ServicioComercio comercio, Socio socio,
                                LocalDate dia, String seccion, double subtotal,
                                double descuento, double impuesto, double propina,
                                int puntosRedimidos, double totalPagado) {
        Date fecha = Date.from(
                dia.atStartOfDay(ZoneId.systemDefault()).toInstant()
        );

        venta.ResumenCobro resumen = new venta.ResumenCobro(
                seccion, subtotal, impuesto, propina, puntosRedimidos
        );

        venta compra = venta.restaurar(
                fecha, totalPagado, descuento, 0, socio, null, resumen
        );

        comercio.registrarVenta(compra);
    }

    private void verificarImportes(IngresoDiario dia, double tienda,
                                   double cafeteria, double mensualidades) {
        assertEquals(tienda, dia.tienda(), TOLERANCIA, "Tienda " + dia.fecha());
        assertEquals(cafeteria, dia.cafeteria(), TOLERANCIA, "Cafetería " + dia.fecha());
        assertEquals(mensualidades, dia.mensualidades(), TOLERANCIA,
                "Mensualidades " + dia.fecha());
    }
}