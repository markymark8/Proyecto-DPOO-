package club.interfaz.comercio;

import javax.swing.JComponent;

import club.gui.PanelModulo;
import club.gui.VentanaPrincipal;
import club.modelo.usuarios.Usuario;
import club.servicios.ClubSeneca;

public class PanelModuloComercio extends PanelModulo {

    private static final long serialVersionUID = 1L;

    public PanelModuloComercio(String titulo, ClubSeneca club, Usuario usuario,
                               VentanaPrincipal ventana, JComponent contenido) {
        super(titulo, club, usuario, ventana);
        setContenido(contenido);
    }
}