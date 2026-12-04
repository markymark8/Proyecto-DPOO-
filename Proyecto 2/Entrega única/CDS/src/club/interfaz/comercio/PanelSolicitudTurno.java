package club.interfaz.comercio;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;

import club.modelo.usuarios.Administrador;
import club.modelo.usuarios.Empleado;
import club.modelo.usuarios.Turno;
import club.servicios.ReglaDeNegocioException;

public class PanelSolicitudTurno extends JPanel {

    private static final long serialVersionUID = 1L;

    private final Empleado empleado;
    private final Administrador administrador;
    private final ArrayList<Turno> turnos;

    private final JComboBox<String> selectorTurno = new JComboBox<>();
    private final JTextField campoFecha = new JTextField();
    private final JTextField campoInicio = new JTextField();
    private final JTextField campoFin = new JTextField();
    private final JLabel mensaje = new JLabel(" ");
    private final SimpleDateFormat formatoFecha = new SimpleDateFormat("yyyy-MM-dd");

    public PanelSolicitudTurno(Empleado empleado, Administrador administrador) {
        this.empleado = empleado;
        this.administrador = administrador;
        this.turnos = new ArrayList<>(empleado.getTurnos());

        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        for (Turno turno : turnos) {
            String descripcion = formatoFecha.format(turno.getFecha())
                    + "   " + turno.getHoraInicio() + " a " + turno.getHoraFinal();
            selectorTurno.addItem(descripcion);
        }

        JPanel campos = new JPanel(new GridLayout(4, 2, 8, 8));
        campos.add(new JLabel("Turno actual"));
        campos.add(selectorTurno);
        campos.add(new JLabel("Nueva fecha (AAAA-MM-DD)"));
        campos.add(campoFecha);
        campos.add(new JLabel("Hora de inicio (HH:mm)"));
        campos.add(campoInicio);
        campos.add(new JLabel("Hora de finalización (HH:mm)"));
        campos.add(campoFin);
        add(campos, BorderLayout.NORTH);

        JButton botonEnviar = new JButton("Enviar solicitud");
        botonEnviar.addActionListener(evento -> enviarSolicitud());

        JPanel inferior = new JPanel(new BorderLayout(8, 8));
        inferior.add(mensaje, BorderLayout.CENTER);
        inferior.add(botonEnviar, BorderLayout.SOUTH);
        add(inferior, BorderLayout.SOUTH);

        selectorTurno.addActionListener(evento -> mostrarTurnoActual());

        if (turnos.isEmpty()) {
            botonEnviar.setEnabled(false);
            mensaje.setText("No tienes turnos asignados.");
        } else {
            mostrarTurnoActual();
        }
    }

    private void mostrarTurnoActual() {
        int indice = selectorTurno.getSelectedIndex();
        if (indice >= 0) {
            Turno turno = turnos.get(indice);
            campoFecha.setText(formatoFecha.format(turno.getFecha()));
            campoInicio.setText(turno.getHoraInicio());
            campoFin.setText(turno.getHoraFinal());
            mensaje.setText("Modifica la fecha o el horario que deseas solicitar.");
        }
    }

    private void enviarSolicitud() {
        int indice = selectorTurno.getSelectedIndex();
        if (indice < 0) {
            return;
        }

        try {
            LocalDate fecha = LocalDate.parse(campoFecha.getText().strip());
            LocalTime inicio = leerHora(campoInicio.getText());
            LocalTime fin = leerHora(campoFin.getText());

            empleado.solicitarCambioTurno(
                    turnos.get(indice), administrador, fecha, inicio, fin
            );

            mostrarTurnoActual();
            mensaje.setText("Solicitud enviada. Estado: Pendiente de aprobación.");
        } catch (DateTimeParseException e) {
            mensaje.setText("Revisa la fecha (AAAA-MM-DD) y las horas (HH:mm).");
        } catch (ReglaDeNegocioException e) {
            mensaje.setText(e.getMessage());
        }
    }

    private LocalTime leerHora(String texto) {
        String hora = texto.strip();
        if (!hora.matches("[0-9]{2}:[0-9]{2}")) {
            throw new DateTimeParseException("Formato de hora incorrecto", hora, 0);
        }
        return LocalTime.parse(hora);
    }
}