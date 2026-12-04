
package club.servicios;

import java.util.ArrayList;

import modelo.tienda.Articulo;
import modelo.cafeteria.ProductoCafeteria;
import modelo.ventas.venta;
import modelo.ventas.VentaTienda;
import modelo.ventas.VentaCafeteria;

import club.modelo.usuarios.Comprador;
import club.modelo.usuarios.Empleado;
import club.modelo.usuarios.Socio;
import modelo.ventas.Mensualidad;
import java.time.LocalDate;
import java.time.ZoneId;

public class ServicioComercio {

    private ArrayList<Articulo> articulos;
    private ArrayList<ProductoCafeteria> productosCafeteria;
    private ArrayList<venta> ventas;
    private final ArrayList<Mensualidad> mensualidades = new ArrayList<>();

    public ServicioComercio() {
        this.articulos = new ArrayList<>();
        this.productosCafeteria = new ArrayList<>();
        this.ventas = new ArrayList<>();
    }

    public void registrarArticulo(Articulo articulo) {
        if (articulo == null) {
            throw new ReglaDeNegocioException(
                "El articulo no puede ser nulo");
        }

        articulos.add(articulo);
    }

    public void registrarProductoCafeteria(
            ProductoCafeteria producto) {

        if (producto == null) {
            throw new ReglaDeNegocioException(
                "El producto no puede ser nulo");
        }

        productosCafeteria.add(producto);
    }

    public ArrayList<Articulo> getArticulos() {
        return new ArrayList<>(articulos);
    }

    public ArrayList<ProductoCafeteria> getProductosCafeteria() {
        return new ArrayList<>(productosCafeteria);
    }

    public ArrayList<venta> getVentas() {
        return new ArrayList<>(ventas);
    }

    public void registrarVenta(venta nuevaVenta) {
        if (nuevaVenta == null) {
            throw new ReglaDeNegocioException(
                "La venta no puede ser nula");
        }

        if (ventas.contains(nuevaVenta)) {
            throw new ReglaDeNegocioException(
                "Esta venta ya fue registrada");
        }
        

        ventas.add(nuevaVenta);
    }

    public void realizarCompraTienda(
            VentaTienda ventaTienda,
            Comprador comprador,
            String codigoDescuento,
            ArrayList<Empleado> empleados,
            int puntosUsar) {

        if (ventaTienda == null) {
            throw new ReglaDeNegocioException(
                "La venta de tienda no puede ser nula");
        }

        if (ventas.contains(ventaTienda)) {
            throw new ReglaDeNegocioException(
                "Esta venta ya fue registrada");
        }

        ventaTienda.confirmarVenta(
            comprador, codigoDescuento, empleados, puntosUsar
        );

        registrarVenta(ventaTienda);
    }

    public void realizarCompraCafeteria(
            VentaCafeteria ventaCafeteria,
            Comprador comprador,
            int puntosUsar) {

        if (ventaCafeteria == null) {
            throw new ReglaDeNegocioException(
                "La venta de cafeteria no puede ser nula");
        }

        if (ventas.contains(ventaCafeteria)) {
            throw new ReglaDeNegocioException(
                "Esta venta ya fue registrada");
        }

        ventaCafeteria.confirmarVenta(comprador, puntosUsar);
        
        if (comprador instanceof Socio) {
            Socio socio = (Socio) comprador;

            if (ventaCafeteria.contieneBebidaCaliente()) {
                socio.marcarBebidaCaliente(true);
            }
        }

        registrarVenta(ventaCafeteria);
    }
    
    public void reabastecerArticulo(Articulo articulo, int cantidad) {
        if (articulo == null || !articulos.contains(articulo)) {
            throw new ReglaDeNegocioException(
                "Selecciona un artículo registrado en la tienda."
            );
        }

        validarReabastecimiento(articulo.getCantidadDisponible(), cantidad);
        articulo.aumentarStock(cantidad);
    }

    public void reabastecerProductoCafeteria(
            ProductoCafeteria producto, int cantidad) {

        if (producto == null || !productosCafeteria.contains(producto)) {
            throw new ReglaDeNegocioException(
                "Selecciona un producto registrado en la cafetería."
            );
        }

        validarReabastecimiento(producto.getCantidadDisponible(), cantidad);
        producto.aumentarStock(cantidad);
    }
    
    private void validarReabastecimiento(int stockActual, int cantidad) {
        if (cantidad <= 0) {
            throw new ReglaDeNegocioException(
                "La cantidad a agregar debe ser mayor que cero."
            );
        }

        if (cantidad > Integer.MAX_VALUE - stockActual) {
            throw new ReglaDeNegocioException(
                "La cantidad supera el máximo que admite el inventario."
            );
        }
    }
    
    public void registrarMensualidad(Mensualidad pago) {
        if (pago == null) {
            throw new ReglaDeNegocioException("La mensualidad no puede ser nula.");
        }

        for (Mensualidad registrada : mensualidades) {
            boolean mismoSocio = registrada.getSocio().getLogin()
                    .equals(pago.getSocio().getLogin());
            boolean mismoPeriodo = registrada.getPeriodo().equals(pago.getPeriodo());

            if (mismoSocio && mismoPeriodo) {
                throw new ReglaDeNegocioException(
                        "Este socio ya tiene un pago registrado para ese período."
                );
            }
        }

        mensualidades.add(pago);
    }

    public ArrayList<Mensualidad> getMensualidades() {
        return new ArrayList<>(mensualidades);
    }
    public void reemplazarMensualidades(ArrayList<Mensualidad> pagos) {
        java.util.HashSet<java.time.YearMonth> periodos;
        java.util.HashMap<String, java.util.HashSet<java.time.YearMonth>> periodosPorSocio =
                new java.util.HashMap<>();

        for (Mensualidad pago : pagos) {
            String login = pago.getSocio().getLogin();
            periodos = periodosPorSocio.computeIfAbsent(
                    login, clave -> new java.util.HashSet<>()
            );

            if (!periodos.add(pago.getPeriodo())) {
                throw new ReglaDeNegocioException(
                        "Mensualidad repetida en el archivo para "
                                + login + " en " + pago.getPeriodo() + "."
                );
            }
        }

        mensualidades.clear();
        mensualidades.addAll(pagos);
    }
    
    public double calcularIngresoMensualidades(LocalDate fecha) {
        if (fecha == null) {
            throw new ReglaDeNegocioException("Indica la fecha que deseas consultar.");
        }

        double ingreso = 0;

        for (Mensualidad pago : mensualidades) {
            if (fecha.equals(pago.getFechaPago())) {
                ingreso += pago.calcularIngresoNeto();
            }
        }

        return ingreso;
    }
    
    public ArrayList<IngresoDiario> calcularIngresosCincoDias(LocalDate inicio) {
        if (inicio == null) {
            throw new ReglaDeNegocioException("Selecciona la fecha inicial.");
        }

        ArrayList<IngresoDiario> resultado = new ArrayList<>();
        ZoneId zona = ZoneId.systemDefault();

        for (int i = 0; i < 5; i++) {
            LocalDate dia = inicio.plusDays(i);
            double tienda = 0;
            double cafeteria = 0;

            for (venta compra : ventas) {
                LocalDate diaCompra = compra.getFecha().toInstant()
                        .atZone(zona).toLocalDate();

                if (diaCompra.equals(dia)) {
                    double ingreso = compra.calcularIngresoNeto();
                    String seccion = compra.getResumenCobro().seccion();

                    switch (seccion) {
                        case "Tienda" -> tienda += ingreso;
                        case "Cafetería" -> cafeteria += ingreso;
                        default -> throw new IllegalStateException(
                                "Sección de venta desconocida: " + seccion
                        );
                    }
                }
            }

            double mensualidadesDelDia = calcularIngresoMensualidades(dia);
            resultado.add(new IngresoDiario(dia, tienda, cafeteria, mensualidadesDelDia));
        }

        return resultado;
    }
}
