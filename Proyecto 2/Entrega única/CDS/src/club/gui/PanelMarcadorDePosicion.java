package club.gui;

import javax.swing.JLabel;
import club.modelo.usuarios.Usuario;
import club.servicios.ClubSeneca;

public class PanelMarcadorDePosicion extends PanelModulo {

	public PanelMarcadorDePosicion(String titulo, ClubSeneca club, Usuario usuario, VentanaPrincipal ventana) {
		super(titulo, club, usuario, ventana);
		setContenido(new JLabel("En construcción", JLabel.CENTER));
	}

}
