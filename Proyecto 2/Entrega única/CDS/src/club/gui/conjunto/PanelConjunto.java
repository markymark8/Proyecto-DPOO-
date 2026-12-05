package club.gui.conjunto;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;

import club.gui.PanelModulo;
import club.gui.VentanaPrincipal;
import club.modelo.usuarios.Administrador;
import club.modelo.usuarios.Usuario;
import club.servicios.ClubSeneca;
import club.modelo.usuarios.Socio;

public class PanelConjunto extends PanelModulo implements ActionListener {

	private final JPanel barraPestanas = new JPanel(new FlowLayout());

	private final JPanel zonaContenido = new JPanel(new BorderLayout());

	public PanelConjunto(ClubSeneca club, Usuario usuario, VentanaPrincipal ventana) {

		super("DEPORTES CONJUNTO", club, usuario, ventana);

		JPanel cuerpo = new JPanel(new BorderLayout());

		cuerpo.add(barraPestanas, BorderLayout.NORTH);
		cuerpo.add(zonaContenido, BorderLayout.CENTER);

		setContenido(cuerpo);

		if (usuario instanceof Administrador) {

			agregarPestana("Equipos");
			agregarPestana("Partidos");
			agregarPestana("Competencias");
			agregarPestana("Estadísticas");

			mostrarPestana("Equipos");

		} else {

			agregarPestana("Mis equipos");
			agregarPestana("Mis partidos");
			agregarPestana("Competencias");
			agregarPestana("Mis estadísticas");

			mostrarPestana("Mis equipos");
		}
	}

	private void agregarPestana(String texto) {

		JButton boton = new JButton(texto);

		boton.setActionCommand(texto);
		boton.addActionListener(this);

		barraPestanas.add(boton);
	}

	@Override
	public void actionPerformed(ActionEvent e) {

		mostrarPestana(e.getActionCommand());
	}

	private void mostrarPestana(String nombre) {

		JPanel panel;

		if (nombre.equals("Equipos") && usuario instanceof Administrador) {

			panel = new PanelEquipos(club);

		} else if (nombre.equals("Partidos") && usuario instanceof Administrador) {

			panel = new PanelPartidos(club);

		}

		else if (nombre.equals("Competencias")) {

			panel = new PanelCompetencias(club, usuario);

		} else if (nombre.equals("Estadísticas") && usuario instanceof Administrador) {

			panel = new PanelEstadisticas(club);

		} else if (nombre.equals("Mis equipos") && usuario instanceof Socio) {

			panel = new PanelMisEquipos(club, (Socio) usuario);

		} else if (nombre.equals("Mis partidos") && usuario instanceof Socio) {

			panel = new PanelMisPartidos(club, (Socio) usuario);

		} else if (nombre.equals("Mis estadísticas") && usuario instanceof Socio) {

			panel = new PanelMisEstadisticas(club, (Socio) usuario);

		}

		else {

			panel = new JPanel(new BorderLayout());

			panel.add(new JLabel(nombre + " - En construcción", JLabel.CENTER), BorderLayout.CENTER);
		}

		zonaContenido.removeAll();
		zonaContenido.add(panel, BorderLayout.CENTER);
		zonaContenido.revalidate();
		zonaContenido.repaint();
	}
}