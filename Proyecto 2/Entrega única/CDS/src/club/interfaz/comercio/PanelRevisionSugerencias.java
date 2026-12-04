package club.interfaz.comercio;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.ArrayList;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;

import club.modelo.usuarios.Empleado;
import club.modelo.usuarios.SugerenciaProducto;
import club.servicios.ClubSeneca;
import club.servicios.ReglaDeNegocioException;

public class PanelRevisionSugerencias extends JPanel {

    private static final long serialVersionUID = 1L;

    private final ClubSeneca club;
    private final ArrayList<SugerenciaProducto> sugerencias = new ArrayList<>();
    private final DefaultTableModel modelo;
    private final JTable tabla;
    private final JTextArea motivo;
    private final JButton botonAprobar;
    private final JButton botonRechazar;
    private final JLabel mensaje;

    public PanelRevisionSugerencias(ClubSeneca club) {
        this.club = club;

        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        String[] columnas = {"Producto", "Área", "Tipo", "Empleado", "Estado"};
        modelo = new DefaultTableModel(columnas, 0) {
            @Override
            public boolean isCellEditable(int fila, int columna) {
                return false;
            }
        };

        tabla = new JTable(modelo);
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.setRowHeight(24);
        add(new JScrollPane(tabla), BorderLayout.CENTER);

        motivo = new JTextArea(2, 30);
        motivo.setEditable(false);
        motivo.setLineWrap(true);
        motivo.setWrapStyleWord(true);

        JPanel detalle = new JPanel(new BorderLayout(4, 4));
        detalle.add(new JLabel("Motivo de la sugerencia"), BorderLayout.NORTH);
        detalle.add(new JScrollPane(motivo), BorderLayout.CENTER);

        botonAprobar = new JButton("Aprobar");
        botonRechazar = new JButton("Rechazar");
        botonAprobar.addActionListener(evento -> resolverSeleccion(true));
        botonRechazar.addActionListener(evento -> resolverSeleccion(false));

        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        botones.add(botonRechazar);
        botones.add(botonAprobar);

        mensaje = new JLabel(" ");
        JPanel inferior = new JPanel(new BorderLayout(4, 4));
        inferior.add(detalle, BorderLayout.NORTH);
        inferior.add(mensaje, BorderLayout.CENTER);
        inferior.add(botones, BorderLayout.SOUTH);
        add(inferior, BorderLayout.SOUTH);

        tabla.getSelectionModel().addListSelectionListener(evento -> {
            if (!evento.getValueIsAdjusting()) {
                mostrarDetalle();
            }
        });

        actualizarSugerencias();
    }

    public void actualizarSugerencias() {
        tabla.clearSelection();
        modelo.setRowCount(0);
        sugerencias.clear();

        for (Empleado empleado : club.getEmpleados()) {
            for (SugerenciaProducto sugerencia : empleado.getSugerenciasProducto()) {
                sugerencias.add(sugerencia);
                modelo.addRow(new Object[] {
                        sugerencia.getNombre(),
                        sugerencia.getArea(),
                        sugerencia.getTipo(),
                        empleado.getNombre(),
                        sugerencia.getEstado()
                });
            }
        }

        mostrarDetalle();
        if (sugerencias.isEmpty()) {
            mensaje.setText("Todavía no hay sugerencias registradas.");
        } else {
            mensaje.setText("Selecciona una sugerencia para ver su motivo.");
        }
    }

    private void mostrarDetalle() {
        int fila = tabla.getSelectedRow();
        boolean pendiente = false;

        if (fila >= 0) {
            int indice = tabla.convertRowIndexToModel(fila);
            SugerenciaProducto sugerencia = sugerencias.get(indice);
            motivo.setText(sugerencia.getMotivo());
            motivo.setCaretPosition(0);
            pendiente = "Pendiente".equals(sugerencia.getEstado());
        } else {
            motivo.setText("");
        }

        botonAprobar.setEnabled(pendiente);
        botonRechazar.setEnabled(pendiente);
    }

    private void resolverSeleccion(boolean aprobar) {
        int fila = tabla.getSelectedRow();
        if (fila < 0) {
            return;
        }

        int indice = tabla.convertRowIndexToModel(fila);
        SugerenciaProducto sugerencia = sugerencias.get(indice);

        try {
            sugerencia.resolver(aprobar);
            mensaje.setText(sugerencia.getNombre() + ": " + sugerencia.getEstado());
        } catch (ReglaDeNegocioException e) {
            mensaje.setText(e.getMessage());
        }

        modelo.setValueAt(sugerencia.getEstado(), indice, 4);
        mostrarDetalle();
    }
}