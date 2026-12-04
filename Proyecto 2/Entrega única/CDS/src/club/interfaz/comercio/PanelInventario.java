package club.interfaz.comercio;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.text.ParseException;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerNumberModel;
import javax.swing.table.DefaultTableModel;

import club.servicios.ClubSeneca;
import club.servicios.ReglaDeNegocioException;
import club.servicios.ServicioComercio;
import modelo.cafeteria.ProductoCafeteria;
import modelo.tienda.Articulo;

public class PanelInventario extends JPanel {

    private static final long serialVersionUID = 1L;

    private final ServicioComercio comercio;
    private final DefaultTableModel modeloTabla;
    private final JTable tabla;
    private final JSpinner selectorCantidad;
    private final JLabel mensajeEstado;

    private List<Articulo> articulos;
    private List<ProductoCafeteria> productosCafeteria;

    public PanelInventario(ClubSeneca club) {
        comercio = club.getServicioComercio();

        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        JLabel titulo = new JLabel("Inventario de tienda y cafetería");
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 22f));
        add(titulo, BorderLayout.NORTH);

        String[] columnas = {"Sección", "Producto", "Unidades disponibles"};
        modeloTabla = new DefaultTableModel(columnas, 0) {
            @Override
            public boolean isCellEditable(int fila, int columna) {
                return false;
            }
        };

        tabla = new JTable(modeloTabla);
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.setRowHeight(24);
        add(new JScrollPane(tabla), BorderLayout.CENTER);

        selectorCantidad = new JSpinner(
                new SpinnerNumberModel(1, 1, Integer.MAX_VALUE, 1)
        );

        JButton botonReabastecer = new JButton("Reabastecer");
        botonReabastecer.addActionListener(evento -> reabastecerSeleccionado());

        JPanel controles = new JPanel(new FlowLayout(FlowLayout.LEFT));
        controles.add(new JLabel("Unidades que ingresan"));
        controles.add(selectorCantidad);
        controles.add(botonReabastecer);

        mensajeEstado = new JLabel("Selecciona el producto que vas a reabastecer.");

        JPanel inferior = new JPanel(new BorderLayout());
        inferior.add(controles, BorderLayout.NORTH);
        inferior.add(mensajeEstado, BorderLayout.SOUTH);
        add(inferior, BorderLayout.SOUTH);

        actualizarInventario();
    }

    public void actualizarInventario() {
        articulos = comercio.getArticulos();
        productosCafeteria = comercio.getProductosCafeteria();
        modeloTabla.setRowCount(0);

        for (Articulo articulo : articulos) {
            modeloTabla.addRow(new Object[] {
                    "Tienda", articulo.getNombre(), articulo.getCantidadDisponible()
            });
        }

        for (ProductoCafeteria producto : productosCafeteria) {
            modeloTabla.addRow(new Object[] {
                    "Cafetería", producto.getNombre(), producto.getCantidadDisponible()
            });
        }
    }

    private void reabastecerSeleccionado() {
        int filaSeleccionada = tabla.getSelectedRow();

        if (filaSeleccionada == -1) {
            mensajeEstado.setText("Selecciona primero un producto de la tabla.");
            return;
        }

        try {
            selectorCantidad.commitEdit();
        } catch (ParseException e) {
            mensajeEstado.setText("Escribe una cantidad entera mayor que cero.");
            return;
        }

        int fila = tabla.convertRowIndexToModel(filaSeleccionada);
        int cantidad = (Integer) selectorCantidad.getValue();
        String nombre;
        int nuevoStock;

        try {
            if (fila < articulos.size()) {
                Articulo articulo = articulos.get(fila);
                comercio.reabastecerArticulo(articulo, cantidad);
                nombre = articulo.getNombre();
                nuevoStock = articulo.getCantidadDisponible();
            } else {
                int indiceCafeteria = fila - articulos.size();
                ProductoCafeteria producto = productosCafeteria.get(indiceCafeteria);
                comercio.reabastecerProductoCafeteria(producto, cantidad);
                nombre = producto.getNombre();
                nuevoStock = producto.getCantidadDisponible();
            }

            modeloTabla.setValueAt(nuevoStock, fila, 2);
            selectorCantidad.setValue(1);
            mensajeEstado.setText(nombre + " · Unidades disponibles: " + nuevoStock);

        } catch (ReglaDeNegocioException | IllegalArgumentException e) {
            JOptionPane.showMessageDialog(
                    this, e.getMessage(), "Reabastecimiento", JOptionPane.WARNING_MESSAGE
            );
        }
    }
}