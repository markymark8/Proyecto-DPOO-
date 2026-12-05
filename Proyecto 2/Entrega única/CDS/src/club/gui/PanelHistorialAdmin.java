package club.gui;

import java.util.List;
import java.util.stream.Collectors;

import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

import club.modelo.individual.PartidoPractica;
import club.modelo.individual.Reserva;
import club.modelo.individual.SesionEntrenamiento;
import club.modelo.usuarios.Administrador;
import club.modelo.usuarios.Socio;
import club.servicios.ClubSeneca;
import club.servicios.ServicioIndividual;

public class PanelHistorialAdmin extends PanelModulo {

    private static final long serialVersionUID = 1L;

    public PanelHistorialAdmin(ClubSeneca club, Administrador administrador,
                               VentanaPrincipal ventana) {
        super("Historial del club", club, administrador, ventana);

        ServicioIndividual servicio = club.getServicioIndividual();
        JTabbedPane pestanas = new JTabbedPane();

        pestanas.addTab("Reservas", crearTablaReservas(servicio));
        pestanas.addTab("Partidos de práctica", crearTablaPartidos(servicio));
        pestanas.addTab("Entrenamientos", crearTablaSesiones(servicio));

        setContenido(pestanas);
    }

    private JScrollPane crearTablaReservas(ServicioIndividual servicio) {
        DefaultTableModel modelo = crearModelo(
                "ID", "Responsable", "Instalación", "Fecha", "Horario", "Estado"
        );

        for (Reserva reserva : servicio.getHistorialReservas()) {
            modelo.addRow(new Object[] {
                    reserva.getId(),
                    reserva.getResponsable().getNombre(),
                    reserva.getInstalacion().getNombre(),
                    reserva.getBloque().getFecha(),
                    horario(reserva),
                    reserva.getEstado()
            });
        }

        return crearTabla(modelo);
    }

    private JScrollPane crearTablaPartidos(ServicioIndividual servicio) {
        DefaultTableModel modelo = crearModelo(
                "ID", "Deporte", "Lado A", "Lado B", "Fecha", "Estado", "Resultado"
        );

        for (PartidoPractica partido : servicio.getHistorialPartidosPractica()) {
            String resultado = partido.getEstadisticas().stream()
                    .map(estadistica -> estadistica.getSocio().getNombre()
                            + ": " + estadistica.getSetsGanados() + " sets")
                    .collect(Collectors.joining(", "));

            if (resultado.isEmpty()) {
                resultado = "Sin resultado registrado";
            }

            modelo.addRow(new Object[] {
                    partido.getId(),
                    partido.getInstalacion().getDisciplina(),
                    nombres(partido.getLadoA()),
                    nombres(partido.getLadoB()),
                    partido.getBloque().getFecha(),
                    partido.getEstado(),
                    resultado
            });
        }

        return crearTabla(modelo);
    }

    private JScrollPane crearTablaSesiones(ServicioIndividual servicio) {
        DefaultTableModel modelo = crearModelo(
                "ID", "Entrenador", "Tipo", "Fecha", "Horario", "Convocados", "Estado"
        );

        for (SesionEntrenamiento sesion : servicio.getHistorialSesiones()) {
            modelo.addRow(new Object[] {
                    sesion.getId(),
                    sesion.getEntrenador().getNombre(),
                    sesion.getTipo(),
                    sesion.getBloque().getFecha(),
                    horario(sesion),
                    nombres(sesion.getConvocados()),
                    sesion.getEstado()
            });
        }

        return crearTabla(modelo);
    }

    private String horario(Reserva reserva) {
        return reserva.getBloque().getHoraInicio()
                + " a " + reserva.getBloque().getHoraFin();
    }

    private String nombres(List<Socio> socios) {
        return socios.stream()
                .map(Socio::getNombre)
                .collect(Collectors.joining(", "));
    }

    private DefaultTableModel crearModelo(String... columnas) {
        return new DefaultTableModel(columnas, 0) {
            @Override
            public boolean isCellEditable(int fila, int columna) {
                return false;
            }
        };
    }

    private JScrollPane crearTabla(DefaultTableModel modelo) {
        JTable tabla = new JTable(modelo);
        tabla.setRowHeight(24);
        tabla.setFillsViewportHeight(true);
        return new JScrollPane(tabla);
    }
}