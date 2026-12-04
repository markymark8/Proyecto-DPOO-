package club.gui.conjunto;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.util.ArrayList;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

import club.modelo.conjunto.Categoria;
import club.modelo.conjunto.Deporte;
import club.modelo.conjunto.Equipo;
import club.modelo.conjunto.IntegranteEquipo;
import club.modelo.conjunto.Posicion;
import club.modelo.usuarios.Socio;
import club.modelo.usuarios.Usuario;
import club.servicios.ClubSeneca;
import club.servicios.ReglaDeNegocioException;
import club.servicios.ServicioConjunto;

public class PanelEquipos extends JPanel implements ActionListener {

	private final ClubSeneca club;
	private final ServicioConjunto servicio;

	private final DefaultTableModel modeloEquipos = modeloNoEditable("Nombre", "Deporte", "Categoría", "Estado",
			"Integrantes");

	private final DefaultTableModel modeloIntegrantes = modeloNoEditable("Jugador", "Posición", "Camiseta", "Estado");

	private final JTable tablaEquipos = new JTable(modeloEquipos);
	private final JTable tablaIntegrantes = new JTable(modeloIntegrantes);

	public PanelEquipos(ClubSeneca club) {

		this.club = club;
		this.servicio = club.getServicioConjunto();

		setLayout(new BorderLayout());

		construirTablas();
		construirBotones();

		tablaEquipos.addMouseListener(new MouseListener() {

			@Override
			public void mouseClicked(MouseEvent e) {
				mostrarIntegrantes();
			}

			@Override
			public void mousePressed(MouseEvent e) {
			}

			@Override
			public void mouseReleased(MouseEvent e) {
			}

			@Override
			public void mouseEntered(MouseEvent e) {
			}

			@Override
			public void mouseExited(MouseEvent e) {
			}
		});

		refrescar();
	}

	private static DefaultTableModel modeloNoEditable(String... columnas) {

		return new DefaultTableModel(columnas, 0) {

			@Override
			public boolean isCellEditable(int fila, int columna) {
				return false;
			}
		};
	}

	private void construirTablas() {

		JPanel panelTablas = new JPanel(new GridLayout(2, 1, 10, 10));

		// EQUIPOS
		JPanel panelEquipos = new JPanel(new BorderLayout());

		panelEquipos.add(new JLabel("Equipos"), BorderLayout.NORTH);

		panelEquipos.add(new JScrollPane(tablaEquipos), BorderLayout.CENTER);

		// INTEGRANTES
		JPanel panelIntegrantes = new JPanel(new BorderLayout());

		panelIntegrantes.add(new JLabel("Integrantes del equipo seleccionado"), BorderLayout.NORTH);

		panelIntegrantes.add(new JScrollPane(tablaIntegrantes), BorderLayout.CENTER);

		panelTablas.add(panelEquipos);
		panelTablas.add(panelIntegrantes);

		add(panelTablas, BorderLayout.CENTER);
	}

	private void construirBotones() {

		JPanel panelBotones = new JPanel(new FlowLayout());

		agregarBoton(panelBotones, "Crear equipo", "CREAR");
		agregarBoton(panelBotones, "Agregar integrante", "AGREGAR");
		agregarBoton(panelBotones, "Retirar integrante", "RETIRAR");
		agregarBoton(panelBotones, "Dar de baja equipo", "BAJA");

		add(panelBotones, BorderLayout.SOUTH);
	}

	private void agregarBoton(JPanel panel, String texto, String comando) {

		JButton boton = new JButton(texto);

		boton.setActionCommand(comando);
		boton.addActionListener(this);

		panel.add(boton);
	}

	private void refrescar() {

		int seleccion = tablaEquipos.getSelectedRow();

		if (seleccion != -1) {
			seleccion = tablaEquipos.convertRowIndexToModel(seleccion);
		}

		modeloEquipos.setRowCount(0);

		for (Equipo e : servicio.getEquipos()) {

			modeloEquipos.addRow(new Object[] { e.getNombre(), e.getDeporte().getNombre(), e.getCategoria(),
					e.isActivo() ? "Activo" : "Inactivo", e.getIntegrantesActivos().size() });
		}
		if (seleccion != -1 && seleccion < modeloEquipos.getRowCount()) {
			tablaEquipos.setRowSelectionInterval(seleccion, seleccion);
		}

		mostrarIntegrantes();
	}

	private void mostrarIntegrantes() {

		Equipo equipo = equipoSeleccionadoSinMensaje();

		modeloIntegrantes.setRowCount(0);

		if (equipo == null) {
			return;
		}

		for (IntegranteEquipo i : equipo.getIntegrantesActivos()) {

			modeloIntegrantes.addRow(new Object[] { i.getSocio().getLogin(), i.getPosicion(), i.getNumeroCamiseta(),
					i.isActivo() ? "Activo" : "Inactivo" });
		}
	}

	private Equipo equipoSeleccionado() {

		Equipo equipo = equipoSeleccionadoSinMensaje();

		if (equipo == null) {

			JOptionPane.showMessageDialog(this, "Selecciona un equipo.", "Equipo no seleccionado",
					JOptionPane.WARNING_MESSAGE);
		}

		return equipo;
	}

	private Equipo equipoSeleccionadoSinMensaje() {

		int fila = tablaEquipos.getSelectedRow();

		if (fila == -1) {
			return null;
		}

		fila = tablaEquipos.convertRowIndexToModel(fila);

		return servicio.getEquipos().get(fila);
	}

	@Override
	public void actionPerformed(ActionEvent e) {

		String comando = e.getActionCommand();

		try {

			if (comando.equals("CREAR")) {

				crearEquipo();

			} else if (comando.equals("AGREGAR")) {

				agregarIntegrante();

			} else if (comando.equals("RETIRAR")) {

				retirarIntegrante();

			} else if (comando.equals("BAJA")) {

				darDeBajaEquipo();
			}

		} catch (ReglaDeNegocioException ex) {

			JOptionPane.showMessageDialog(this, ex.getMessage(), "Error de negocio", JOptionPane.ERROR_MESSAGE);
		}
	}

	private void crearEquipo() {

		String nombre = JOptionPane.showInputDialog(this, "Nombre del equipo:");

		if (nombre == null || nombre.trim().isEmpty()) {
			return;
		}

		List<Deporte> deportes = servicio.getDeportes();

		if (deportes.isEmpty()) {

			JOptionPane.showMessageDialog(this, "No hay deportes registrados.");

			return;
		}

		String[] nombresDeportes = new String[deportes.size()];

		for (int i = 0; i < deportes.size(); i++) {
			nombresDeportes[i] = deportes.get(i).getNombre();
		}

		String deporteElegido = (String) JOptionPane.showInputDialog(this, "Selecciona el deporte:", "Crear equipo",
				JOptionPane.QUESTION_MESSAGE, null, nombresDeportes, nombresDeportes[0]);

		if (deporteElegido == null) {
			return;
		}

		Deporte deporte = servicio.getDeporte(deporteElegido);

		Categoria[] categorias = Categoria.values();

		Categoria categoria = (Categoria) JOptionPane.showInputDialog(this, "Selecciona la categoría:", "Crear equipo",
				JOptionPane.QUESTION_MESSAGE, null, categorias, categorias[0]);

		if (categoria == null) {
			return;
		}

		String cupoTexto = JOptionPane.showInputDialog(this, "Cupo máximo:");

		if (cupoTexto == null) {
			return;
		}

		int cupo;

		try {
			cupo = Integer.parseInt(cupoTexto);
		} catch (NumberFormatException ex) {

			JOptionPane.showMessageDialog(this, "El cupo debe ser un número entero.");

			return;
		}

		servicio.crearEquipo(nombre.trim(), deporte, categoria, cupo);

		refrescar();

		JOptionPane.showMessageDialog(this, "Equipo creado correctamente.");
	}


	private void agregarIntegrante() {

		Equipo equipo = equipoSeleccionado();

		if (equipo == null) {
			return;
		}

		ArrayList<Socio> socios = club.getSocios();

		if (socios.isEmpty()) {

			JOptionPane.showMessageDialog(this, "No hay socios registrados.");

			return;
		}

		String[] logins = new String[socios.size()];

		for (int i = 0; i < socios.size(); i++) {
			logins[i] = socios.get(i).getLogin();
		}

		String login = (String) JOptionPane.showInputDialog(this, "Selecciona el socio que deseas agregar:",
				"Agregar integrante", JOptionPane.QUESTION_MESSAGE, null, logins, logins[0]);

		if (login == null) {
			return;
		}

		Socio socio = club.getSocio(login);

		List<Posicion> posiciones = new ArrayList<>();

		for (Posicion p : Posicion.values()) {

			if (equipo.getDeporte().validaPosicion(p)) {
				posiciones.add(p);
			}
		}

		if (posiciones.isEmpty()) {

			JOptionPane.showMessageDialog(this, "No hay posiciones disponibles para este deporte.");

			return;
		}

		Posicion[] opciones = posiciones.toArray(new Posicion[posiciones.size()]);

		Posicion posicion = (Posicion) JOptionPane.showInputDialog(this, "Selecciona la posición:",
				"Agregar integrante", JOptionPane.QUESTION_MESSAGE, null, opciones, opciones[0]);

		if (posicion == null) {
			return;
		}

		String camisetaTexto = JOptionPane.showInputDialog(this, "Número de camiseta:");

		if (camisetaTexto == null) {
			return;
		}

		int camiseta;

		try {

			camiseta = Integer.parseInt(camisetaTexto);

		} catch (NumberFormatException ex) {

			JOptionPane.showMessageDialog(this, "El número de camiseta debe ser entero.");

			return;
		}

		servicio.inscribirJugador(equipo, socio, posicion, camiseta);

		refrescar();

		JOptionPane.showMessageDialog(this, "Integrante agregado correctamente.");
	}

	private void retirarIntegrante() {

		Equipo equipo = equipoSeleccionado();

		if (equipo == null) {
			return;
		}

		int fila = tablaIntegrantes.getSelectedRow();

		if (fila == -1) {

			JOptionPane.showMessageDialog(this, "Selecciona un integrante de la tabla.");

			return;
		}

		fila = tablaIntegrantes.convertRowIndexToModel(fila);

		IntegranteEquipo integrante = equipo.getIntegrantesActivos().get(fila);

		int confirmacion = JOptionPane.showConfirmDialog(this,
				"¿Deseas retirar a " + integrante.getSocio().getLogin() + "?", "Confirmar retiro",
				JOptionPane.YES_NO_OPTION);

		if (confirmacion != JOptionPane.YES_OPTION) {
			return;
		}

		servicio.retirarJugador(equipo, integrante.getSocio());

		refrescar();
	}

	private void darDeBajaEquipo() {

		Equipo equipo = equipoSeleccionado();

		if (equipo == null) {
			return;
		}

		int confirmacion = JOptionPane.showConfirmDialog(this,
				"¿Deseas dar de baja el equipo " + equipo.getNombre() + "?", "Confirmar baja",
				JOptionPane.YES_NO_OPTION);

		if (confirmacion != JOptionPane.YES_OPTION) {
			return;
		}

		servicio.darDeBajaEquipo(equipo);

		refrescar();

		JOptionPane.showMessageDialog(this, "Equipo dado de baja correctamente.");
	}
}