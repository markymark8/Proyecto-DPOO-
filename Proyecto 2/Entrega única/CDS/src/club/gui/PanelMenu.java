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

import club.interfaz.comercio.PanelInventario;
import club.interfaz.comercio.PanelMensualidades;
import club.interfaz.comercio.PanelModuloComercio;
import club.interfaz.comercio.PanelRevisionSugerencias;
import club.interfaz.comercio.PanelRevisionTurnos;

import javax.swing.JTabbedPane;

import club.interfaz.comercio.PanelCafeteria;
import club.interfaz.comercio.PanelCodigoDescuento;
import club.interfaz.comercio.PanelComprasEmpleado;
import club.interfaz.comercio.PanelPuntos;
import club.interfaz.comercio.PanelTienda;
import javax.swing.JOptionPane;
import club.interfaz.comercio.PanelSolicitudTurno;
import club.gui.torneos.PanelTorneos;
import club.gui.individual.PanelEntrenamientos;
import club.gui.individual.PanelIndividual;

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
			agregarBoton("Mensualidades");

		} else if (usuario instanceof Socio) {

			agregarBoton("Deportes conjunto");
			agregarBoton("Deportes individuales");
			agregarBoton("Torneos");
			agregarBoton("Tienda y cafetería");
			agregarBoton("Mis visualizaciones");

		} else if (usuario instanceof Empleado) {

			agregarBoton("Tienda y cafetería");
			agregarBoton("Mi turno");
			agregarBoton("Torneos");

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
		} else if (modulo.equals("Torneos")) {
			ventana.mostrarModulo(modulo, new PanelTorneos(club, usuario, ventana));
		} else if (modulo.equals("Deportes individuales")) {
			ventana.mostrarModulo(modulo, new PanelIndividual(club, usuario, ventana));
		} else if (modulo.equals("Entrenamientos") && usuario instanceof Entrenador) {
			ventana.mostrarModulo(modulo, new PanelEntrenamientos(club, usuario, ventana));
		} else if (usuario instanceof Administrador administrador) {
			abrirModuloAdministrador(modulo, administrador);

		} else if (modulo.equals("Tienda y cafetería") && usuario instanceof Socio socio) {
			abrirComercioSocio(modulo, socio);
		} else if (modulo.equals("Tienda y cafetería") && usuario instanceof Empleado empleado) {
			ventana.mostrarModulo(modulo,
					new PanelModuloComercio(modulo, club, empleado, ventana, new PanelComprasEmpleado(club, empleado)));

		} else if (modulo.equals("Mi turno") && usuario instanceof Empleado empleado) {
			abrirMiTurno(empleado);

		} else {
			ventana.mostrarModulo(modulo, new PanelMarcadorDePosicion(modulo, club, usuario, ventana));
		}
	}

	private void abrirModuloAdministrador(String modulo, Administrador administrador) {
	    PanelModulo pantalla;

	    switch (modulo) {
	        case "Visualizaciones" ->
	            pantalla = new PanelVisualizacionesAdmin(club, administrador, ventana);

	        case "Gestión Inventario" ->
	            pantalla = new PanelModuloComercio(modulo, club, administrador, ventana,
	                    new PanelInventario(club));

	        case "Sugerencias" ->
	            pantalla = new PanelModuloComercio(modulo, club, administrador, ventana,
	                    new PanelRevisionSugerencias(club));

	        case "Cambio de turno" ->
	            pantalla = new PanelModuloComercio(modulo, club, administrador, ventana,
	                    new PanelRevisionTurnos(club, administrador));

	        case "Mensualidades" ->
	            pantalla = new PanelModuloComercio(modulo, club, administrador, ventana,
	                    new PanelMensualidades(club));
	            
	        case "Historial" ->
	        pantalla = new PanelHistorialAdmin(club, administrador, ventana);

	        default ->
	            pantalla = new PanelMarcadorDePosicion(modulo, club, administrador, ventana);
	    }

	    ventana.mostrarModulo(modulo, pantalla);
	}
	
	private void abrirComercioSocio(String modulo, Socio socio) {
	    PanelTienda tienda = new PanelTienda(club, socio);
	    PanelCafeteria cafeteria = new PanelCafeteria(club, socio);
	    PanelPuntos puntos = new PanelPuntos(club, socio);
	    PanelCodigoDescuento codigo = new PanelCodigoDescuento(socio);

	    JTabbedPane pestanas = new JTabbedPane();
	    pestanas.addTab("Tienda", tienda);
	    pestanas.addTab("Cafetería", cafeteria);
	    pestanas.addTab("Mis puntos", puntos);
	    pestanas.addTab("Mi código de descuento", codigo);

	    pestanas.addChangeListener(evento -> {
	        if (pestanas.getSelectedComponent() == puntos) {
	            puntos.actualizarSaldo();
	        }
	    });

	    ventana.mostrarModulo(modulo,
	            new PanelModuloComercio(modulo, club, socio, ventana, pestanas));
	}
	
	private void abrirMiTurno(Empleado empleado) {
	    Usuario responsable = club.buscarUsuario("admin");

	    if (responsable instanceof Administrador administrador) {
	        PanelSolicitudTurno solicitud = new PanelSolicitudTurno(empleado, administrador);

	        ventana.mostrarModulo("Mi turno",
	                new PanelModuloComercio("Mi turno", club, empleado, ventana, solicitud));
	    } else {
	        JOptionPane.showMessageDialog(this,
	                "No se encontró al administrador encargado de revisar los cambios de turno.",
	                "Mi turno",
	                JOptionPane.WARNING_MESSAGE);
	    }
	}
}