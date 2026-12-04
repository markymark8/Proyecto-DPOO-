package club.interfaz.comercio;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;

import club.modelo.usuarios.Administrador;
import club.modelo.usuarios.Empleado;
import club.modelo.usuarios.Turno;
import club.modelo.usuarios.cambioTurno;
import club.servicios.ClubSeneca;
import club.servicios.ReglaDeNegocioException;

public class PanelRevisionTurnos extends JPanel {

    private static final long serialVersionUID = 1L;

    private final ClubSeneca club;
    private final Administrador administrador;
    private final ArrayList<cambioTurno> pendientes = new ArrayList<>();
    private final SimpleDateFormat formatoFecha = new SimpleDateFormat("dd/MM/yyyy");

    private final DefaultTableModel modelo;
    private final JTable tabla;
    private final JLabel mensaje = new JLabel(" ");
    private final JButton aprobar = new JButton("Aprobar");
    private final JButton rechazar = new JButton("Rechazar");

    public PanelRevisionTurnos(ClubSeneca club, Administrador administrador) {
        this.club = club;
        this.administrador = administrador;

        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        add(new JLabel("Solicitudes de cambio de turno pendientes"), BorderLayout.NORTH);

        String[] columnas = {"Empleado", "Turno actual", "Turno solicitado"};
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

        tabla.getSelectionModel().addListSelectionListener(evento -> {
            boolean haySeleccion = tabla.getSelectedRow() >= 0;
            aprobar.setEnabled(haySeleccion);
            rechazar.setEnabled(haySeleccion);
        });

        aprobar.addActionListener(evento -> resolverSeleccion(true));
        rechazar.addActionListener(evento -> resolverSeleccion(false));

        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        botones.add(rechazar);
        botones.add(aprobar);

        JPanel inferior = new JPanel(new BorderLayout());
        inferior.add(mensaje, BorderLayout.CENTER);
        inferior.add(botones, BorderLayout.SOUTH);
        add(inferior, BorderLayout.SOUTH);

        actualizarSolicitudes();
    }

    public void actualizarSolicitudes() {
        tabla.clearSelection();
        modelo.setRowCount(0);
        pendientes.clear();
        aprobar.setEnabled(false);
        rechazar.setEnabled(false);

        for (cambioTurno solicitud : administrador.getCambiosTurno()) {
            if ("Pendiente".equals(solicitud.getEstado())) {
                Turno actual = solicitud.getTurno();
                pendientes.add(solicitud);

                modelo.addRow(new Object[] {
                        nombreSolicitante(solicitud),
                        describirTurno(actual.getFecha(),
                                actual.getHoraInicio(), actual.getHoraFinal()),
                        describirTurno(solicitud.getNuevaFecha(),
                                solicitud.getNuevaHoraInicio(), solicitud.getNuevaHoraFinal())
                });
            }
        }

        if (pendientes.isEmpty()) {
            mensaje.setText("No hay solicitudes pendientes.");
        } else {
            mensaje.setText("Selecciona la solicitud que deseas revisar.");
        }
    }

    private String nombreSolicitante(cambioTurno solicitud) {
        for (Empleado empleado : club.getEmpleados()) {
            if (empleado.getCambiosTurno().contains(solicitud)) {
                return empleado.getNombre();
            }
        }
        return "Empleado sin identificar";
    }

    private String describirTurno(Date fecha, String inicio, String fin) {
        return formatoFecha.format(fecha) + "  " + inicio + " a " + fin;
    }

    private void resolverSeleccion(boolean aceptar) {
        int fila = tabla.getSelectedRow();
        if (fila < 0) {
            return;
        }

        int indice = tabla.convertRowIndexToModel(fila);
        cambioTurno solicitud = pendientes.get(indice);

        try {
            if (aceptar) {
                administrador.aprobarCambioTurno(solicitud, club.getEmpleados());
            } else {
                administrador.rechazarCambioTurno(solicitud);
            }

            actualizarSolicitudes();
            mensaje.setText("Solicitud procesada. Estado: " + solicitud.getEstado());
        } catch (ReglaDeNegocioException e) {
            mensaje.setText(e.getMessage());
        }
    }
}