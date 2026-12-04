package club.interfaz.comercio;

import javax.swing.JTabbedPane;

import club.modelo.usuarios.Empleado;
import club.servicios.ClubSeneca;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.FlowLayout;

public class PanelComprasEmpleado extends JTabbedPane {

    private static final long serialVersionUID = 1L;

    public PanelComprasEmpleado(ClubSeneca club, Empleado empleado) {
        PanelTienda tienda = new PanelTienda(club, empleado);
        PanelCafeteria cafeteria = new PanelCafeteria(club, empleado);

        addTab("Tienda", tienda);
        addTab("Cafetería", cafeteria);
        addTab("Mi código de descuento", crearPanelCodigo(empleado));
        addTab("Sugerir producto", new PanelSugerirProducto(empleado));
    }
    
    private JPanel crearPanelCodigo(Empleado empleado) {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        JLabel instruccion = new JLabel(
                "Comparte este código con un socio para que obtenga el 8 % de descuento."
        );
        panel.add(instruccion);

        JTextField campoCodigo = new JTextField(empleado.getCodigoDescuento(), 12);
        campoCodigo.setEditable(false);
        campoCodigo.setHorizontalAlignment(JTextField.CENTER);
        panel.add(campoCodigo);

        return panel;
    }
}