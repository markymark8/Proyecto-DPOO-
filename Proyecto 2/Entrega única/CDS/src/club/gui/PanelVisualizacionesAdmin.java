package club.gui;

import javax.swing.JTabbedPane;

import club.gui.conjunto.PanelEstadisticas;
import club.interfaz.comercio.PanelIngresos;
import club.modelo.usuarios.Administrador;
import club.servicios.ClubSeneca;

public class PanelVisualizacionesAdmin extends PanelModulo {

    private static final long serialVersionUID = 1L;

    public PanelVisualizacionesAdmin(ClubSeneca club, Administrador administrador,
                                     VentanaPrincipal ventana) {
        super("Visualizaciones", club, administrador, ventana);

        JTabbedPane pestanas = new JTabbedPane();
        pestanas.addTab("Ingresos", new PanelIngresos(club));
        pestanas.addTab("Deportes de conjunto", new PanelEstadisticas(club));
        setContenido(pestanas);
    }
}