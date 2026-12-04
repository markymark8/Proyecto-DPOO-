package club.interfaz.comercio;

import java.awt.BorderLayout;
import java.awt.Font;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Locale;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;

import club.servicios.ClubSeneca;
import modelo.cafeteria.Bebida;
import modelo.cafeteria.ProductoCafeteria;
import modelo.cafeteria.Snack;

import java.awt.FlowLayout;
import java.text.ParseException;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;

import javax.swing.JButton;
import javax.swing.JOptionPane;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;

import modelo.ventas.VentaCafeteria;
import javax.swing.JCheckBox;
import javax.swing.JTextField;

import club.modelo.usuarios.Comprador;


public class PanelCafeteria extends JPanel {

    private final ClubSeneca club;
    private final Comprador comprador;
    private final DefaultTableModel modeloTabla;
    private final JTable tablaProductos;
    private final JLabel informacionProducto;
    private final ArrayList<ProductoCafeteria> productosVisibles;
    private final JSpinner selectorCantidad;
    private final LinkedHashMap<ProductoCafeteria, Integer> carrito =
        new LinkedHashMap<>();

    public PanelCafeteria(ClubSeneca club, Comprador comprador) {
        this.club = club;
        this.comprador = comprador;
        this.productosVisibles = new ArrayList<>();

        setLayout(new BorderLayout(10, 10));

        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        JLabel titulo = new JLabel("Cafetería");
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 22f));
        add(titulo, BorderLayout.NORTH);

        String[] columnas = {
            "Producto", "Precio", "Unidades disponibles"
        };

        modeloTabla = new DefaultTableModel(columnas, 0) {
            @Override
            public boolean isCellEditable(int fila, int columna) {
                return false;
            }
        };

        tablaProductos = new JTable(modeloTabla);
        tablaProductos.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tablaProductos.setRowHeight(26);
        tablaProductos.setFillsViewportHeight(true);
        add(new JScrollPane(tablaProductos), BorderLayout.CENTER);

        informacionProducto = new JLabel();

        selectorCantidad = new JSpinner(
            new SpinnerNumberModel(1, 1, Integer.MAX_VALUE, 1)
        );

        JButton botonAgregar = new JButton("Agregar al carrito");
        botonAgregar.addActionListener(evento -> agregarAlCarrito());

        JButton botonVerCarrito = new JButton("Ver mi carrito");
        botonVerCarrito.addActionListener(evento -> mostrarCarrito());

        JPanel controles = new JPanel(new FlowLayout(FlowLayout.LEFT));
        controles.add(new JLabel("Cantidad"));
        controles.add(selectorCantidad);
        controles.add(botonAgregar);
        controles.add(botonVerCarrito);

        JPanel panelInferior = new JPanel(new BorderLayout(5, 5));
        panelInferior.add(informacionProducto, BorderLayout.NORTH);
        panelInferior.add(controles, BorderLayout.SOUTH);

        add(panelInferior, BorderLayout.SOUTH);

        tablaProductos.getSelectionModel().addListSelectionListener(evento -> {
            if (!evento.getValueIsAdjusting()) {
                mostrarInformacionProducto();
            }
        });

        actualizarCatalogo();
    }

    public void actualizarCatalogo() {
        tablaProductos.clearSelection();
        modeloTabla.setRowCount(0);

        productosVisibles.clear();
        productosVisibles.addAll(
            club.getServicioComercio().getProductosCafeteria()
        );

        NumberFormat pesos = NumberFormat.getCurrencyInstance(
            Locale.forLanguageTag("es-CO")
        );
        pesos.setMaximumFractionDigits(0);

        for (ProductoCafeteria producto : productosVisibles) {
            modeloTabla.addRow(new Object[] {
                producto.getNombre(),
                pesos.format(producto.getPrecio()),
                producto.getCantidadDisponible()
            });
        }

        mostrarInformacionProducto();
    }

    private void mostrarInformacionProducto() {
        int fila = tablaProductos.getSelectedRow();

        if (fila == -1) {
            if (productosVisibles.isEmpty()) {
                informacionProducto.setText("No hay productos de cafetería registrados.");
            } else {
                informacionProducto.setText("Selecciona un producto para ver su información.");
            }
            return;
        }

        int indice = tablaProductos.convertRowIndexToModel(fila);
        ProductoCafeteria producto = productosVisibles.get(indice);

        if (producto instanceof Snack snack) {
            informacionProducto.setText("Alérgenos: " + snack.getAlergenos());
        } else if (producto instanceof Bebida bebida) {
            informacionProducto.setText("Temperatura: " + bebida.getTemperatura());
        } else {
            informacionProducto.setText(producto.getNombre());
        }
    }
    
    private void agregarAlCarrito() {
        int fila = tablaProductos.getSelectedRow();

        if (fila == -1) {
            JOptionPane.showMessageDialog(this, "Selecciona un producto de cafetería.");
            return;
        }

        try {
            selectorCantidad.commitEdit();
        } catch (ParseException e) {
            JOptionPane.showMessageDialog(this, "Ingresa una cantidad entera positiva.");
            return;
        }

        int indice = tablaProductos.convertRowIndexToModel(fila);
        ProductoCafeteria producto = productosVisibles.get(indice);

        int cantidad = (Integer) selectorCantidad.getValue();
        int cantidadEnCarrito = carrito.getOrDefault(producto, 0);
        int stock = producto.getCantidadDisponible();

        if (cantidad <= 0 || cantidad > stock - cantidadEnCarrito) {
            JOptionPane.showMessageDialog(
                this,
                "Hay " + stock + " unidades disponibles de " + producto.getNombre()
                    + " y ya tienes " + cantidadEnCarrito + " en el carrito."
            );
            return;
        }

        int nuevaCantidad = cantidadEnCarrito + cantidad;
        carrito.put(producto, nuevaCantidad);
        selectorCantidad.setValue(1);

    }

    private VentaCafeteria crearVentaDelCarrito() {
        VentaCafeteria venta = new VentaCafeteria(
            new Date(), 0, 0, 0, 0.08, 0.10, null, null
        );

        for (Map.Entry<ProductoCafeteria, Integer> entrada : carrito.entrySet()) {
            venta.agregarProducto(entrada.getKey(), entrada.getValue());
        }

        return venta;
    }

    private void mostrarCarrito() {
        if (carrito.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Tu carrito de cafetería está vacío.");
            return;
        }

        try {
            VentaCafeteria venta = crearVentaDelCarrito();

            NumberFormat pesos = NumberFormat.getCurrencyInstance(
                Locale.forLanguageTag("es-CO")
            );
            pesos.setMaximumFractionDigits(0);

            StringBuilder detalle = new StringBuilder();

            for (Map.Entry<ProductoCafeteria, Integer> entrada : carrito.entrySet()) {
                ProductoCafeteria producto = entrada.getKey();
                int cantidad = entrada.getValue();

                detalle.append(producto.getNombre())
                       .append(" × ").append(cantidad)
                       .append("   ").append(pesos.format(producto.getPrecio() * cantidad))
                       .append("\n");
            }

            detalle.append("\nSubtotal: ")
                   .append(pesos.format(venta.calcularSubtotal()));

            String alergenos = venta.consultarAlergenos().trim();

            if (!alergenos.isEmpty()) {
                detalle.append("\n\nAlérgenos de los snacks:\n")
                       .append(alergenos);
            }

            revisarCompra(venta, detalle.toString(), alergenos, pesos);

        } catch (club.servicios.ReglaDeNegocioException e) {
            JOptionPane.showMessageDialog(this, e.getMessage());
        }
    }
    
    private void revisarCompra(VentaCafeteria venta, String detalle,
            String alergenos, NumberFormat pesos) {

String propinaSugerida = java.math.BigDecimal
.valueOf(venta.calcularPropina())
.stripTrailingZeros()
.toPlainString();

JTextField campoPropina = new JTextField(propinaSugerida, 10);

JCheckBox aceptarAlergenos = new JCheckBox(
"Confirmo que recibí la información de alérgenos."
);

JPanel filaPropina = new JPanel(new FlowLayout(FlowLayout.LEFT));
filaPropina.add(new JLabel("Propina en pesos (sugerida 10 %):"));
filaPropina.add(campoPropina);

JPanel opciones = new JPanel(new BorderLayout());
opciones.add(filaPropina, BorderLayout.NORTH);

JTextField campoPuntos = new JTextField("0", 8);

JPanel filaPuntos = new JPanel(new FlowLayout(FlowLayout.LEFT));
filaPuntos.add(new JLabel(
    "Puntos a usar (disponibles: " + comprador.getPuntosFidelidad() + "):"
));
filaPuntos.add(campoPuntos);

opciones.add(filaPuntos, BorderLayout.CENTER);

if (!alergenos.isEmpty()) {
opciones.add(aceptarAlergenos, BorderLayout.SOUTH);
}

Object[] contenido = {detalle, opciones};
String[] botones = {"Calcular total", "Volver al catálogo"};

while (true) {
int respuesta = JOptionPane.showOptionDialog(
this,
contenido,
"Resumen de compra de cafetería",
JOptionPane.DEFAULT_OPTION,
JOptionPane.PLAIN_MESSAGE,
null,
botones,
botones[0]
);

if (respuesta != 0) {
return;
}

if (!alergenos.isEmpty() && !aceptarAlergenos.isSelected()) {
JOptionPane.showMessageDialog(
 this, "Debes aceptar la información de alérgenos del snack."
);
} else {
try {
 double propina = Double.parseDouble(campoPropina.getText().trim());
 venta.fijarPropinaEnPesos(propina);

 if (!alergenos.isEmpty()) {
     venta.confirmarInformacionAlergenos();
 }

 int puntosUsar = Integer.parseInt(campoPuntos.getText().trim());
 double totalFinal = venta.calcularTotalFinal(comprador, puntosUsar);

 String resumen =
     "Subtotal: " + pesos.format(venta.calcularSubtotal())
     + "\nImpuesto al consumo (8 %): "
     + pesos.format(venta.calcularImpuestoConsumo())
     + "\nPropina: " + pesos.format(venta.calcularPropina())
     + "\nPuntos a redimir: " + puntosUsar
     + "\n\nTotal a pagar: " + pesos.format(totalFinal);

 String[] acciones = {"Confirmar compra", "Volver al resumen"};

 int decision = JOptionPane.showOptionDialog(
     this,
     resumen,
     "Confirmar compra de cafetería",
     JOptionPane.DEFAULT_OPTION,
     JOptionPane.QUESTION_MESSAGE,
     null,
     acciones,
     acciones[1]
 );

 if (decision == 0) {
     club.getServicioComercio().realizarCompraCafeteria(
         venta, comprador, puntosUsar
     );

     carrito.clear();
     actualizarCatalogo();

     informacionProducto.setText(
         "Compra confirmada. Total pagado: " + pesos.format(venta.getTotal())
         + " | Puntos disponibles: " + comprador.getPuntosFidelidad()
     );

     return;
 }

} catch (NumberFormatException e) {
	JOptionPane.showMessageDialog(
		    this,
		    "Revisa la propina y los puntos. Escribe los valores sin $ ni "
		    + "separadores de miles y usa un número entero para los puntos."
		);
} catch (club.servicios.ReglaDeNegocioException e) {
 JOptionPane.showMessageDialog(this, e.getMessage());
}
}
}
}
}