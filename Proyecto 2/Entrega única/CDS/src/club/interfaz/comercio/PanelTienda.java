package club.interfaz.comercio;

import java.awt.BorderLayout;
import java.awt.Font;
import java.text.NumberFormat;
import java.util.Locale;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import java.awt.FlowLayout;
import java.text.ParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;

import javax.swing.JButton;
import javax.swing.JOptionPane;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;

import club.servicios.ClubSeneca;
import modelo.tienda.Articulo;

import java.util.Date;
import javax.swing.JTextField;

import club.modelo.usuarios.Comprador;
import club.servicios.ReglaDeNegocioException;
import modelo.ventas.VentaTienda;


public class PanelTienda extends JPanel {

    private final ClubSeneca club;
    private final Comprador comprador;
    private final DefaultTableModel modeloTabla;
    private final JTable tablaArticulos;
    private final JLabel mensaje;
    private final JSpinner selectorCantidad;
    private final ArrayList<Articulo> articulosVisibles = new ArrayList<>();
    private final LinkedHashMap<Articulo, Integer> carrito = new LinkedHashMap<>();

    public PanelTienda(ClubSeneca club, Comprador comprador) {
        this.club = club;
        this.comprador = comprador;

        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        JLabel titulo = new JLabel("Tienda deportiva");
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 22f));
        add(titulo, BorderLayout.NORTH);

        String[] columnas = {
            "Producto", "Categoría", "Precio", "Unidades disponibles"
        };

        modeloTabla = new DefaultTableModel(columnas, 0) {
            @Override
            public boolean isCellEditable(int fila, int columna) {
                return false;
            }
        };

        tablaArticulos = new JTable(modeloTabla);
        tablaArticulos.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tablaArticulos.setRowHeight(26);
        tablaArticulos.setFillsViewportHeight(true);

        add(new JScrollPane(tablaArticulos), BorderLayout.CENTER);

        mensaje = new JLabel();

        selectorCantidad = new JSpinner(
            new SpinnerNumberModel(1, 1, Integer.MAX_VALUE, 1)
        );

        JButton botonAgregar = new JButton("Agregar al carrito");
        botonAgregar.addActionListener(evento -> agregarAlCarrito());

        JPanel controles = new JPanel(new FlowLayout(FlowLayout.LEFT));
        controles.add(new JLabel("Cantidad"));
        controles.add(selectorCantidad);
        controles.add(botonAgregar);
        JButton botonVerCarrito = new JButton("Ver mi carrito");
        botonVerCarrito.addActionListener(evento -> mostrarCarrito());
        controles.add(botonVerCarrito);

        JPanel panelInferior = new JPanel(new BorderLayout());
        panelInferior.add(controles, BorderLayout.NORTH);
        panelInferior.add(mensaje, BorderLayout.SOUTH);

        add(panelInferior, BorderLayout.SOUTH);

        actualizarCatalogo();
    }

    public void actualizarCatalogo() {
        modeloTabla.setRowCount(0);

        NumberFormat formatoPesos = NumberFormat.getCurrencyInstance(
            Locale.forLanguageTag("es-CO")
        );
        formatoPesos.setMaximumFractionDigits(0);

        articulosVisibles.clear();
        articulosVisibles.addAll(club.getServicioComercio().getArticulos());

        for (Articulo articulo : articulosVisibles) {
            Object[] fila = {
                articulo.getNombre(),
                articulo.getCategoria(),
                formatoPesos.format(articulo.getPrecio()),
                articulo.getCantidadDisponible()
            };

            modeloTabla.addRow(fila);
        }

        if (modeloTabla.getRowCount() == 0) {
            mensaje.setText("No hay artículos registrados en la tienda.");
        } else {
            mensaje.setText("Seleccione el artículo que desea comprar.");
        }
    }
    
    private void agregarAlCarrito() {
        int filaSeleccionada = tablaArticulos.getSelectedRow();

        if (filaSeleccionada == -1) {
            JOptionPane.showMessageDialog(this, "Selecciona un artículo de la tabla.");
            return;
        }

        try {
            selectorCantidad.commitEdit();
        } catch (ParseException e) {
            JOptionPane.showMessageDialog(this, "Ingresa una cantidad entera positiva.");
            return;
        }

        int filaModelo = tablaArticulos.convertRowIndexToModel(filaSeleccionada);
        Articulo articulo = articulosVisibles.get(filaModelo);

        int cantidad = (Integer) selectorCantidad.getValue();
        int cantidadEnCarrito = carrito.getOrDefault(articulo, 0);
        int stock = articulo.getCantidadDisponible();

        if (cantidad <= 0 || cantidad > stock - cantidadEnCarrito) {
            JOptionPane.showMessageDialog(
                this,
                "Hay " + stock + " unidades disponibles de " + articulo.getNombre()
                    + " y ya tienes " + cantidadEnCarrito + " en el carrito."
            );
            return;
        }

        int nuevaCantidad = cantidadEnCarrito + cantidad;
        carrito.put(articulo, nuevaCantidad);

        mensaje.setText(
            "En el carrito: " + articulo.getNombre() + " × " + nuevaCantidad
        );
        selectorCantidad.setValue(1);
    }
    
    private void mostrarCarrito() {
        if (carrito.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Tu carrito está vacío.");
            return;
        }

        NumberFormat formatoPesos = NumberFormat.getCurrencyInstance(
            Locale.forLanguageTag("es-CO")
        );
        formatoPesos.setMaximumFractionDigits(0);

        String[] columnas = {
            "Producto", "Cantidad", "Precio unitario", "Importe"
        };

        DefaultTableModel modeloCarrito = new DefaultTableModel(columnas, 0) {
            @Override
            public boolean isCellEditable(int fila, int columna) {
                return false;
            }
        };

        double subtotal = 0;

        for (Map.Entry<Articulo, Integer> entrada : carrito.entrySet()) {
            Articulo articulo = entrada.getKey();
            int cantidad = entrada.getValue();
            double importe = articulo.getPrecio() * cantidad;

            modeloCarrito.addRow(new Object[] {
                articulo.getNombre(),
                cantidad,
                formatoPesos.format(articulo.getPrecio()),
                formatoPesos.format(importe)
            });

            subtotal += importe;
        }

        JTable tablaCarrito = new JTable(modeloCarrito);
        tablaCarrito.setRowHeight(26);
        tablaCarrito.getColumnModel().getColumn(0).setPreferredWidth(220);

        JScrollPane scrollCarrito = new JScrollPane(tablaCarrito);
        scrollCarrito.setPreferredSize(new java.awt.Dimension(560, 140));

        JLabel etiquetaSubtotal = new JLabel(
            "Subtotal antes de descuentos e IVA: " + formatoPesos.format(subtotal)
        );
        etiquetaSubtotal.setFont(
            etiquetaSubtotal.getFont().deriveFont(Font.BOLD)
        );

        JPanel resumen = new JPanel(new BorderLayout(10, 10));
        resumen.add(scrollCarrito, BorderLayout.CENTER);
        JTextField campoCodigo = new JTextField(10);
        JTextField campoPuntos = new JTextField("0", 6);
        JButton botonCalcular = new JButton("Calcular total");

        JPanel opciones = new JPanel(new FlowLayout(FlowLayout.LEFT));
        opciones.add(new JLabel("Código de descuento"));
        opciones.add(campoCodigo);
        opciones.add(new JLabel("Puntos a usar"));
        opciones.add(campoPuntos);
        opciones.add(botonCalcular);

        JLabel etiquetaSaldo = new JLabel(
            "Puntos disponibles: " + comprador.getPuntosFidelidad()
        );

        JPanel pieResumen = new JPanel(new BorderLayout(5, 5));
        pieResumen.add(etiquetaSubtotal, BorderLayout.NORTH);
        pieResumen.add(etiquetaSaldo, BorderLayout.CENTER);
        pieResumen.add(opciones, BorderLayout.SOUTH);

        resumen.add(pieResumen, BorderLayout.SOUTH);

        botonCalcular.addActionListener(evento -> {
            try {
                int puntos = Integer.parseInt(campoPuntos.getText().trim());
                String codigo = campoCodigo.getText().trim();

                boolean compraConfirmada = mostrarCotizacion(codigo, puntos);

                if (compraConfirmada) {
                    carrito.clear();
                    actualizarCatalogo();

                    mensaje.setText(
                        "Compra confirmada. Puntos disponibles: "
                        + comprador.getPuntosFidelidad()
                    );

                    java.awt.Window ventanaCarrito =
                        javax.swing.SwingUtilities.getWindowAncestor(resumen);

                    if (ventanaCarrito != null) {
                        ventanaCarrito.dispose();
                    }
                }

            } catch (NumberFormatException e) {
                JOptionPane.showMessageDialog(
                    this, "Ingresa una cantidad entera de puntos."
                );
            } catch (ReglaDeNegocioException e) {
                JOptionPane.showMessageDialog(this, e.getMessage());
            }
        });

        JOptionPane.showMessageDialog(
            this,
            resumen,
            "Mi carrito de tienda",
            JOptionPane.PLAIN_MESSAGE
        );
    }
    
    private boolean mostrarCotizacion(String codigo, int puntos) {
        VentaTienda venta = new VentaTienda(
            new Date(), 0, 0, 0, 0.19, null, null
        );

        for (Map.Entry<Articulo, Integer> entrada : carrito.entrySet()) {
            venta.agregarArticulo(entrada.getKey(), entrada.getValue());
        }

        var empleados = club.getEmpleados();

        double total = venta.calcularTotalFinal(
            comprador, codigo, empleados, puntos
        );

        double subtotal = venta.calcularSubtotal();
        double descuento = venta.calcularDescuento(
            comprador, codigo, empleados
        );

        double baseConDescuento = subtotal - descuento;
        double iva = total + puntos - baseConDescuento;

        NumberFormat pesos = NumberFormat.getCurrencyInstance(
            Locale.forLanguageTag("es-CO")
        );
        pesos.setMaximumFractionDigits(0);

        String detalle =
            "Subtotal: " + pesos.format(subtotal)
            + "\nDescuento: " + pesos.format(descuento)
            + "\nIVA (19 %): " + pesos.format(iva)
            + "\nPuntos a redimir: " + puntos
            + "\n\nTotal a pagar: " + pesos.format(total);

        String[] opciones = {"Confirmar compra", "Volver al carrito"};

        int respuesta = JOptionPane.showOptionDialog(
            this,
            detalle,
            "Resumen de compra en tienda",
            JOptionPane.DEFAULT_OPTION,
            JOptionPane.QUESTION_MESSAGE,
            null,
            opciones,
            opciones[1]
        );

        if (respuesta != 0) {
            return false;
        }

        club.getServicioComercio().realizarCompraTienda(
            venta, comprador, codigo, empleados, puntos
        );

        return true;

    }
}