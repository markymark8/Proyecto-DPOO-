package club.interfaz.comercio;

import java.awt.BorderLayout;
import java.awt.Font;
import java.text.DateFormat;
import java.text.NumberFormat;
import java.util.Locale;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

import club.modelo.usuarios.Comprador;
import club.servicios.ClubSeneca;
import modelo.ventas.VentaCafeteria;
import modelo.ventas.VentaTienda;
import modelo.ventas.venta;

public class PanelPuntos extends JPanel {

    private final ClubSeneca club;
    private final Comprador comprador;
    private final JLabel saldo;
    private final JLabel mensaje;
    private final DefaultTableModel modeloHistorial;

    public PanelPuntos(ClubSeneca club, Comprador comprador) {
        this.club = club;
        this.comprador = comprador;

        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        JLabel titulo = new JLabel("Mis puntos de fidelidad");
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 22f));

        saldo = new JLabel();
        saldo.setFont(saldo.getFont().deriveFont(Font.BOLD, 18f));

        JPanel encabezado = new JPanel(new BorderLayout(5, 8));
        encabezado.add(titulo, BorderLayout.NORTH);
        encabezado.add(saldo, BorderLayout.CENTER);
        encabezado.add(new JLabel("Mis compras"), BorderLayout.SOUTH);
        add(encabezado, BorderLayout.NORTH);

        String[] columnas = {
            "Fecha", "Sección", "Total pagado", "Puntos ganados"
        };

        modeloHistorial = new DefaultTableModel(columnas, 0) {
            @Override
            public boolean isCellEditable(int fila, int columna) {
                return false;
            }
        };

        JTable tablaHistorial = new JTable(modeloHistorial);
        tablaHistorial.setRowHeight(26);
        tablaHistorial.setFillsViewportHeight(true);
        add(new JScrollPane(tablaHistorial), BorderLayout.CENTER);

        mensaje = new JLabel();
        add(mensaje, BorderLayout.SOUTH);

        actualizarSaldo();
    }

    public void actualizarSaldo() {
        saldo.setText(comprador.getPuntosFidelidad() + " puntos disponibles");
        modeloHistorial.setRowCount(0);

        Locale colombia = Locale.forLanguageTag("es-CO");
        NumberFormat pesos = NumberFormat.getCurrencyInstance(colombia);
        pesos.setMaximumFractionDigits(0);

        DateFormat formatoFecha = DateFormat.getDateTimeInstance(
            DateFormat.SHORT, DateFormat.SHORT, colombia
        );

        var ventas = club.getServicioComercio().getVentas();


        for (int i = ventas.size() - 1; i >= 0; i--) {
            venta compra = ventas.get(i);

            if (compra.getSocio() == comprador || compra.getEmpleado() == comprador) {
                modeloHistorial.addRow(new Object[] {
                    formatoFecha.format(compra.getFecha()),
                    obtenerSeccion(compra),
                    pesos.format(compra.getTotal()),
                    (int) compra.getPuntos()
                });
            }
        }

        if (modeloHistorial.getRowCount() == 0) {
            mensaje.setText("Aún no tienes compras registradas.");
        } else {
            mensaje.setText("Cada punto equivale a $1 en tus próximas compras.");
        }
    }

    private String obtenerSeccion(venta compra) {
        return compra.getResumenCobro().seccion();
    }
}