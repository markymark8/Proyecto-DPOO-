package club.gui;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;

import club.modelo.usuarios.Administrador;
import club.modelo.usuarios.Empleado;
import club.modelo.usuarios.Entrenador;
import club.modelo.usuarios.Socio;
import club.modelo.usuarios.Usuario;
import club.servicios.ClubSeneca;
import club.gui.conjunto.PanelConjunto;

public class PanelMenu extends JPanel implements ActionListener {

	private final ClubSeneca club;
	private final Usuario usuario;
	private final VentanaPrincipal ventana;

	private final JPanel panelBotones = new JPanel(new GridLayout(0, 2, 20, 20));

	public PanelMenu(ClubSeneca club, Usuario usuario, VentanaPrincipal ventana) {

		this.club = club;
		this.usuario = usuario;
		this.ventana = ventana;

		setLayout(new BorderLayout());

		add(new JLabel("CLUB DEPORTIVO SÉNECA", JLabel.CENTER), BorderLayout.NORTH);

		panelBotones.setBorder(BorderFactory.createEmptyBorder(40, 150, 40, 150));

		add(panelBotones, BorderLayout.CENTER);

		JButton botonCerrar = new JButton("Cerrar sesión");
		botonCerrar.setActionCommand("CERRAR");
		botonCerrar.addActionListener(this);

		JPanel panelInferior = new JPanel();
		panelInferior.add(botonCerrar);

		add(panelInferior, BorderLayout.SOUTH);

		construirBotones();
	}

	private void construirBotones() {

		if (usuario instanceof Administrador) {

			agregarBoton("Deportes conjunto");
			agregarBoton("Deportes individuales");
			agregarBoton("Cambio de turno");
			agregarBoton("Torneos");
			agregarBoton("Historial");
			agregarBoton("Visualizaciones");
			agregarBoton("Sugerencias");
			agregarBoton("Gestión Inventario");

		} else if (usuario instanceof Socio) {

			agregarBoton("Deportes conjunto");
			agregarBoton("Deportes individuales");
			agregarBoton("Torneos");
			agregarBoton("Tienda y cafetería");
			agregarBoton("Mis visualizaciones");

		} else if (usuario instanceof Empleado) {

			agregarBoton("Tienda y cafetería");
			agregarBoton("Mi turno");

			if (usuario instanceof Entrenador) {
				agregarBoton("Entrenamientos");
			}
		}
	}

	private void agregarBoton(String texto) {

		JButton boton = new JButton(texto);

		boton.setActionCommand(texto);
		boton.addActionListener(this);

		panelBotones.add(boton);
	}

	@Override
	public void actionPerformed(ActionEvent e) {

		String modulo = e.getActionCommand();

		if (modulo.equals("CERRAR")) {

			ventana.cerrarSesion();

		} else if (modulo.equals("Deportes conjunto")) {

			ventana.mostrarModulo(modulo, new PanelConjunto(club, usuario, ventana));

		} else {

			ventana.mostrarModulo(modulo, new PanelMarcadorDePosicion(modulo, club, usuario, ventana));
		}
	}
}