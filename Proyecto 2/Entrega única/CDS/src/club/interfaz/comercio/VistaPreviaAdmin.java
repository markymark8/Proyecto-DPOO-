package club.interfaz.comercio;

import javax.swing.JFrame;
import javax.swing.JTabbedPane;
import javax.swing.SwingUtilities;

import club.servicios.ClubSeneca;
import modelo.cafeteria.Snack;
import modelo.tienda.Articulo;

public class VistaPreviaAdmin {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(VistaPreviaAdmin::abrirVentana);
    }

    private static void abrirVentana() {
        ClubSeneca club = new ClubSeneca();

        Articulo raqueta = new Articulo("Raqueta de tenis", "Tenis", 200000, 20);
        Snack galleta = new Snack("Galleta", 5000, 8, "Gluten y leche");

        club.getServicioComercio().registrarArticulo(raqueta);
        club.getServicioComercio().registrarProductoCafeteria(galleta);

        JTabbedPane pestanas = new JTabbedPane();
        pestanas.addTab("Inventario", new PanelInventario(club));
        PanelRevisionSugerencias panelSugerencias = new PanelRevisionSugerencias(club);
        pestanas.addTab("Sugerencias", panelSugerencias);

        pestanas.addChangeListener(evento -> {
            if (pestanas.getSelectedComponent() == panelSugerencias) {
                panelSugerencias.actualizarSugerencias();
            }
        });

        JFrame ventana = new JFrame("Club Deportivo Séneca - Administración");
        ventana.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        ventana.setContentPane(pestanas);
        ventana.setSize(760, 420);
        ventana.setLocationRelativeTo(null);
        ventana.setVisible(true);
    }
}