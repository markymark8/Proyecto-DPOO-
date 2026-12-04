package club.gui;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;

import club.modelo.usuarios.Usuario;
import club.servicios.ClubSeneca;

public abstract class PanelModulo extends JPanel {

	protected final ClubSeneca club;
	protected final Usuario usuario;
	protected final VentanaPrincipal ventana;

	protected PanelModulo(String titulo, ClubSeneca club, Usuario usuario, VentanaPrincipal ventana) {

		this.club = club;
		this.usuario = usuario;
		this.ventana = ventana;

		setLayout(new BorderLayout());

		JButton volver = new JButton("Volver al menú");

		volver.addActionListener(new ActionListener() {

			@Override
			public void actionPerformed(ActionEvent e) {
				ventana.mostrarMenu();
			}
		});

		JButton cerrar = new JButton("Cerrar sesión");

		cerrar.addActionListener(new ActionListener() {

			@Override
			public void actionPerformed(ActionEvent e) {
				ventana.cerrarSesion();
			}
		});

		JPanel panelDerecho = new JPanel(new GridLayout(2, 1));

		JLabel etiquetaUsuario = new JLabel(usuario.getLogin(), JLabel.CENTER);

		panelDerecho.add(cerrar);
		panelDerecho.add(etiquetaUsuario);

		JPanel encabezado = new JPanel(new BorderLayout());

		encabezado.add(volver, BorderLayout.WEST);
		encabezado.add(new JLabel(titulo, JLabel.CENTER), BorderLayout.CENTER);
		encabezado.add(panelDerecho, BorderLayout.EAST);

		add(encabezado, BorderLayout.NORTH);
	}

	protected void setContenido(JComponent contenido) {
		add(contenido, BorderLayout.CENTER);
	}
}