package club.gui.torneos;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import club.gui.PanelModulo;
import club.gui.VentanaPrincipal;
import club.modelo.conjunto.Categoria;
import club.modelo.conjunto.Deporte;
import club.modelo.conjunto.Equipo;
import club.modelo.individual.Disciplina;
import club.modelo.individual.Nivel;
import club.modelo.torneos.EstadoTorneo;
import club.modelo.torneos.InscripcionEquipo;
import club.modelo.torneos.InscripcionTorneo;
import club.modelo.torneos.Modalidad;
import club.modelo.torneos.Torneo;
import club.modelo.torneos.TorneoCompetitivo;
import club.modelo.usuarios.Administrador;
import club.modelo.usuarios.Empleado;
import club.modelo.usuarios.Socio;
import club.modelo.usuarios.Usuario;
import club.servicios.ClubSeneca;
import club.servicios.ReglaDeNegocioException;
import club.servicios.ServicioConjunto;
import club.servicios.ServicioInscripcion;
import club.servicios.ServicioTorneos;

public class PanelTorneos extends PanelModulo implements ActionListener {

	private static final long serialVersionUID = 1L;

	private static final String TODOS = "Todos";

	private final ServicioTorneos servicioTorneos;
	private final ServicioInscripcion servicioInscripcion;
	private final ServicioConjunto servicioConjunto;
	private final boolean esAdmin;

	private final DefaultTableModel modeloTorneos;
	private final DefaultTableModel modeloInscripciones;
	private final JTable tablaTorneos;
	private final JTable tablaInscripciones;

	private final JComboBox<String> comboEstado = new JComboBox<>(
			new String[] { TODOS, "EN_INSCRIPCION", "EN_CURSO", "FINALIZADO" });
	private final JLabel etiquetaResumen = new JLabel("Seleccione un torneo para ver sus inscripciones");

	private final List<Torneo> torneosMostrados = new ArrayList<>();
	private final List<InscripcionTorneo> inscripcionesMostradas = new ArrayList<>();

	public PanelTorneos(ClubSeneca club, Usuario usuario, VentanaPrincipal ventana) {

		super("Torneos", club, usuario, ventana);

		this.servicioTorneos = club.getServicioTorneos();
		this.servicioInscripcion = club.getServicioInscripcion();
		this.servicioConjunto = club.getServicioConjunto();
		this.esAdmin = usuario instanceof Administrador;

		if (esAdmin) {
			modeloTorneos = modeloNoEditable("Id", "Nombre", "Tipo", "Modalidad", "Disciplina", "Categoría", "Fecha",
					"Inscritos", "Tarifa", "Estado");
		} else {
			modeloTorneos = modeloNoEditable("Id", "Nombre", "Tipo", "Modalidad", "Disciplina", "Categoría", "Fecha",
					"Inscritos", "Tarifa", "Estado", "Mi inscripción");
		}

		modeloInscripciones = modeloNoEditable("Inscripción", "Participantes", "Preferencial", "Ranking");

		tablaTorneos = new JTable(modeloTorneos);
		tablaInscripciones = new JTable(modeloInscripciones);

		setContenido(construirContenido());

		cargarTorneos();
	}

	// CONSTRUCCIÓN DE LA INTERFAZ

	private JPanel construirContenido() {

		JPanel contenido = new JPanel(new BorderLayout(8, 8));

		JPanel filtro = new JPanel(new FlowLayout(FlowLayout.LEFT));
		filtro.add(new JLabel("Estado:"));
		comboEstado.setActionCommand("FILTRAR");
		comboEstado.addActionListener(this);
		filtro.add(comboEstado);
		contenido.add(filtro, BorderLayout.NORTH);

		JPanel tablas = new JPanel(new GridLayout(2, 1, 8, 8));

		JPanel panelTorneos = new JPanel(new BorderLayout());
		panelTorneos.add(new JLabel("Torneos"), BorderLayout.NORTH);
		panelTorneos.add(new JScrollPane(tablaTorneos), BorderLayout.CENTER);

		JPanel panelInscripciones = new JPanel(new BorderLayout());
		panelInscripciones.add(new JLabel("Inscripciones del torneo seleccionado"), BorderLayout.NORTH);
		panelInscripciones.add(new JScrollPane(tablaInscripciones), BorderLayout.CENTER);
		panelInscripciones.add(etiquetaResumen, BorderLayout.SOUTH);

		tablas.add(panelTorneos);
		tablas.add(panelInscripciones);
		contenido.add(tablas, BorderLayout.CENTER);

		tablaTorneos.addMouseListener(new MouseListener() {

			@Override
			public void mouseClicked(MouseEvent e) {
				mostrarInscripciones();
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

		JPanel botones;

		if (esAdmin) {
			botones = new JPanel(new GridLayout(2, 3, 6, 6));
			agregarBoton(botones, "Crear torneo", "CREAR");
			agregarBoton(botones, "Iniciar torneo", "INICIAR");
			agregarBoton(botones, "Finalizar torneo", "FINALIZAR");
			agregarBoton(botones, "Liberar cupos preferenciales", "LIBERAR");
			agregarBoton(botones, "Inscribir participante", "INSCRIBIR");
			agregarBoton(botones, "Retirar inscripción", "RETIRAR");
		} else {
			botones = new JPanel(new GridLayout(1, 2, 6, 6));
			agregarBoton(botones, "Inscribirme", "INSCRIBIR");
			agregarBoton(botones, "Retirar mi inscripción", "RETIRAR");
		}

		contenido.add(botones, BorderLayout.SOUTH);

		return contenido;
	}

	private void agregarBoton(JPanel panel, String texto, String comando) {

		JButton boton = new JButton(texto);
		boton.setActionCommand(comando);
		boton.addActionListener(this);
		panel.add(boton);
	}

	private static DefaultTableModel modeloNoEditable(String... columnas) {

		return new DefaultTableModel(columnas, 0) {

			private static final long serialVersionUID = 1L;

			@Override
			public boolean isCellEditable(int fila, int columna) {
				return false;
			}
		};
	}

	// EVENTOS

	@Override
	public void actionPerformed(ActionEvent e) {

		String comando = e.getActionCommand();

		try {

			if (comando.equals("FILTRAR")) {
				cargarTorneos();
			} else if (comando.equals("CREAR")) {
				crearTorneo();
			} else if (comando.equals("INICIAR")) {
				iniciarTorneo();
			} else if (comando.equals("FINALIZAR")) {
				finalizarTorneo();
			} else if (comando.equals("LIBERAR")) {
				liberarPreferenciales();
			} else if (comando.equals("INSCRIBIR")) {
				inscribir();
			} else if (comando.equals("RETIRAR")) {
				retirar();
			}

		} catch (ReglaDeNegocioException ex) {

			JOptionPane.showMessageDialog(this, ex.getMessage(), "No se pudo completar la acción",
					JOptionPane.WARNING_MESSAGE);
		}
	}

	// CARGA DE TABLAS

	private void cargarTorneos() {

		String idSeleccionado = null;
		Torneo anterior = torneoSeleccionado();

		if (anterior != null) {
			idSeleccionado = anterior.getId();
		}

		String filtro = (String) comboEstado.getSelectedItem();

		modeloTorneos.setRowCount(0);
		torneosMostrados.clear();

		for (Torneo torneo : servicioTorneos.getTorneos()) {

			if (!filtro.equals(TODOS) && !torneo.getEstado().name().equals(filtro)) {
				continue;
			}

			torneosMostrados.add(torneo);

			String tipo = "Recreativo";
			if (torneo instanceof TorneoCompetitivo) {
				tipo = "Competitivo";
			}

			String tarifa = "Gratis";
			if (torneo.getTarifaInscripcion() > 0) {
				tarifa = "$" + torneo.getTarifaInscripcion();
			}

			String inscritos = torneo.getInscripciones().size() + "/" + torneo.getCupos();

			if (esAdmin) {
				modeloTorneos.addRow(new Object[] { torneo.getId(), torneo.getNombre(), tipo, torneo.getModalidad(),
						torneo.getDisciplina(), torneo.getCategoria(), torneo.getFecha(), inscritos, tarifa,
						torneo.getEstado() });
			} else {
				String mia = "No";
				if (inscripcionPropia(torneo) != null) {
					mia = "Sí";
				}

				modeloTorneos.addRow(new Object[] { torneo.getId(), torneo.getNombre(), tipo, torneo.getModalidad(),
						torneo.getDisciplina(), torneo.getCategoria(), torneo.getFecha(), inscritos, tarifa,
						torneo.getEstado(), mia });
			}
		}

		if (idSeleccionado != null) {
			for (int i = 0; i < torneosMostrados.size(); i++) {
				if (torneosMostrados.get(i).getId().equals(idSeleccionado)) {
					tablaTorneos.setRowSelectionInterval(i, i);
				}
			}
		}

		mostrarInscripciones();
	}

	private void mostrarInscripciones() {

		modeloInscripciones.setRowCount(0);
		inscripcionesMostradas.clear();

		Torneo torneo = torneoSeleccionado();

		if (torneo == null) {
			etiquetaResumen.setText("Seleccione un torneo para ver sus inscripciones");
			return;
		}

		for (InscripcionTorneo inscripcion : torneo.getInscripciones()) {

			inscripcionesMostradas.add(inscripcion);

			String preferencial = "No";
			if (inscripcion.isPreferencial()) {
				preferencial = "Sí";
			}

			modeloInscripciones.addRow(new Object[] { inscripcion.getNombre(), describirParticipantes(inscripcion),
					preferencial, inscripcion.getPuntajeRanking() });
		}

		String liberados = "No";
		if (torneo.isPreferencialesLiberados()) {
			liberados = "Sí";
		}

		etiquetaResumen.setText("Cupos: " + torneo.getCupos() + " (" + torneo.getCuposPreferenciales()
				+ " preferenciales, " + torneo.getCuposRegulares() + " regulares)  ·  Inscritos: "
				+ torneo.getInscripciones().size() + "  ·  Preferenciales liberados: " + liberados);
	}

	private String describirParticipantes(InscripcionTorneo inscripcion) {

		if (inscripcion instanceof InscripcionEquipo) {
			return inscripcion.getParticipantes().size() + " jugadores";
		}

		StringBuilder texto = new StringBuilder();

		for (Usuario participante : inscripcion.getParticipantes()) {

			if (texto.length() > 0) {
				texto.append(", ");
			}

			texto.append(participante.getLogin());
		}

		return texto.toString();
	}

	// SELECCIÓN

	private Torneo torneoSeleccionado() {

		int fila = tablaTorneos.getSelectedRow();

		if (fila < 0 || fila >= torneosMostrados.size()) {
			return null;
		}

		return torneosMostrados.get(fila);
	}

	private Torneo exigirTorneoSeleccionado() {

		Torneo torneo = torneoSeleccionado();

		if (torneo == null) {
			throw new ReglaDeNegocioException("Seleccione primero un torneo de la tabla");
		}

		return torneo;
	}

	private InscripcionTorneo inscripcionPropia(Torneo torneo) {

		for (InscripcionTorneo inscripcion : torneo.getInscripciones()) {
			for (Usuario participante : inscripcion.getParticipantes()) {
				if (participante.getLogin().equals(usuario.getLogin())) {
					return inscripcion;
				}
			}
		}

		return null;
	}

	// ACCIONES DEL ADMINISTRADOR

	private void crearTorneo() {

		JTextField campoNombre = new JTextField(20);
		JComboBox<String> comboTipo = new JComboBox<>(new String[] { "Recreativo", "Competitivo" });
		JComboBox<Modalidad> comboModalidad = new JComboBox<>(Modalidad.values());
		JComboBox<String> comboDisciplina = new JComboBox<>();
		JComboBox<String> comboCategoria = new JComboBox<>();
		JTextField campoCupos = new JTextField("8");
		JTextField campoFecha = new JTextField(LocalDate.now().plusDays(7).toString());
		JTextField campoTarifa = new JTextField("0");

		campoTarifa.setEnabled(false);
		llenarOpciones((Modalidad) comboModalidad.getSelectedItem(), comboDisciplina, comboCategoria);

		comboModalidad.setActionCommand("MODALIDAD");
		comboModalidad.addActionListener(new ActionListener() {

			@Override
			public void actionPerformed(ActionEvent e) {
				llenarOpciones((Modalidad) comboModalidad.getSelectedItem(), comboDisciplina, comboCategoria);
			}
		});

		comboTipo.setActionCommand("TIPO");
		comboTipo.addActionListener(new ActionListener() {

			@Override
			public void actionPerformed(ActionEvent e) {
				campoTarifa.setEnabled(comboTipo.getSelectedItem().equals("Competitivo"));
			}
		});

		JPanel formulario = new JPanel(new GridLayout(0, 2, 6, 6));
		formulario.add(new JLabel("Nombre:"));
		formulario.add(campoNombre);
		formulario.add(new JLabel("Tipo:"));
		formulario.add(comboTipo);
		formulario.add(new JLabel("Modalidad:"));
		formulario.add(comboModalidad);
		formulario.add(new JLabel("Disciplina:"));
		formulario.add(comboDisciplina);
		formulario.add(new JLabel("Categoría / nivel:"));
		formulario.add(comboCategoria);
		formulario.add(new JLabel("Cupos:"));
		formulario.add(campoCupos);
		formulario.add(new JLabel("Fecha (AAAA-MM-DD):"));
		formulario.add(campoFecha);
		formulario.add(new JLabel("Tarifa (solo competitivo):"));
		formulario.add(campoTarifa);

		int opcion = JOptionPane.showConfirmDialog(this, formulario, "Nuevo torneo", JOptionPane.OK_CANCEL_OPTION,
				JOptionPane.PLAIN_MESSAGE);

		if (opcion != JOptionPane.OK_OPTION) {
			return;
		}

		if (comboDisciplina.getSelectedItem() == null || comboCategoria.getSelectedItem() == null) {
			throw new ReglaDeNegocioException("No hay disciplinas disponibles para la modalidad elegida");
		}

		int cupos;
		LocalDate fecha;
		int tarifa = 0;

		try {
			cupos = Integer.parseInt(campoCupos.getText().trim());
		} catch (NumberFormatException ex) {
			throw new ReglaDeNegocioException("Los cupos deben ser un número entero");
		}

		try {
			fecha = LocalDate.parse(campoFecha.getText().trim());
		} catch (DateTimeParseException ex) {
			throw new ReglaDeNegocioException("La fecha debe tener el formato AAAA-MM-DD");
		}

		Modalidad modalidad = (Modalidad) comboModalidad.getSelectedItem();
		String disciplina = (String) comboDisciplina.getSelectedItem();
		String categoria = (String) comboCategoria.getSelectedItem();
		String nombre = campoNombre.getText();

		if (comboTipo.getSelectedItem().equals("Competitivo")) {

			try {
				tarifa = Integer.parseInt(campoTarifa.getText().trim());
			} catch (NumberFormatException ex) {
				throw new ReglaDeNegocioException("La tarifa debe ser un número entero");
			}

			servicioTorneos.crearTorneoCompetitivo(nombre, modalidad, disciplina, categoria, cupos, fecha, tarifa);

		} else {

			servicioTorneos.crearTorneoRecreativo(nombre, modalidad, disciplina, categoria, cupos, fecha);
		}

		JOptionPane.showMessageDialog(this, "Torneo creado correctamente", "Torneos", JOptionPane.INFORMATION_MESSAGE);

		cargarTorneos();
	}

	private void llenarOpciones(Modalidad modalidad, JComboBox<String> disciplinas, JComboBox<String> categorias) {

		disciplinas.removeAllItems();
		categorias.removeAllItems();

		if (modalidad == Modalidad.CONJUNTO) {

			for (Deporte deporte : servicioConjunto.getDeportes()) {
				disciplinas.addItem(deporte.getNombre());
			}

			for (Categoria categoria : Categoria.values()) {
				categorias.addItem(categoria.name());
			}

		} else {

			for (Disciplina disciplina : Disciplina.values()) {
				disciplinas.addItem(disciplina.name());
			}

			for (Nivel nivel : Nivel.values()) {
				categorias.addItem(nivel.name());
			}
		}
	}

	private void iniciarTorneo() {

		Torneo torneo = exigirTorneoSeleccionado();

		int opcion = JOptionPane.showConfirmDialog(this,
				"¿Iniciar el torneo " + torneo.getNombre()
						+ "? Se liberarán los cupos preferenciales y se cerrarán las inscripciones.",
				"Iniciar torneo", JOptionPane.YES_NO_OPTION);

		if (opcion != JOptionPane.YES_OPTION) {
			return;
		}

		servicioTorneos.iniciarTorneo(torneo.getId());
		cargarTorneos();
	}

	private void finalizarTorneo() {

		Torneo torneo = exigirTorneoSeleccionado();

		int opcion = JOptionPane.showConfirmDialog(this, "¿Finalizar el torneo " + torneo.getNombre() + "?",
				"Finalizar torneo", JOptionPane.YES_NO_OPTION);

		if (opcion != JOptionPane.YES_OPTION) {
			return;
		}

		servicioTorneos.finalizarTorneo(torneo.getId());
		cargarTorneos();
	}

	private void liberarPreferenciales() {

		Torneo torneo = exigirTorneoSeleccionado();

		servicioInscripcion.liberarCuposPreferenciales(torneo.getId());

		JOptionPane.showMessageDialog(this, "Los cupos preferenciales quedaron disponibles para todos", "Torneos",
				JOptionPane.INFORMATION_MESSAGE);

		cargarTorneos();
	}

	// INSCRIBIR (ADMIN ELIGE A QUIÉN; SOCIO/EMPLEADO SE INSCRIBE ÉL MISMO)

	private void inscribir() {

		Torneo torneo = exigirTorneoSeleccionado();

		if (torneo.getEstado() != EstadoTorneo.EN_INSCRIPCION) {
			throw new ReglaDeNegocioException("El torneo no está en periodo de inscripción");
		}

		if (torneo.getModalidad() == Modalidad.CONJUNTO) {
			inscribirEquipo(torneo);
		} else if (torneo.getModalidad() == Modalidad.INDIVIDUAL) {
			inscribirIndividual(torneo);
		} else {
			inscribirPareja(torneo);
		}

		cargarTorneos();
	}

	private void inscribirEquipo(Torneo torneo) {

		List<Equipo> candidatos = new ArrayList<>();
		List<Equipo> base;

		if (esAdmin) {
			base = servicioConjunto.getEquipos();
		} else if (usuario instanceof Socio) {
			base = servicioConjunto.getEquiposDe((Socio) usuario);
		} else {
			throw new ReglaDeNegocioException("Los empleados solo pueden participar en torneos individuales");
		}

		for (Equipo equipo : base) {

			boolean mismoDeporte = equipo.getDeporte().getNombre().equalsIgnoreCase(torneo.getDisciplina());
			boolean mismaCategoria = equipo.getCategoria().name().equalsIgnoreCase(torneo.getCategoria());

			if (equipo.isActivo() && mismoDeporte && mismaCategoria) {
				candidatos.add(equipo);
			}
		}

		if (candidatos.isEmpty()) {
			throw new ReglaDeNegocioException("No hay equipos activos de " + torneo.getDisciplina() + " categoría "
					+ torneo.getCategoria() + " disponibles para inscribir");
		}

		JComboBox<String> combo = new JComboBox<>();

		for (Equipo equipo : candidatos) {
			combo.addItem(equipo.getId() + " - " + equipo.getNombre());
		}

		if (!confirmar("Equipo a inscribir:", combo, torneo)) {
			return;
		}

		Equipo elegido = candidatos.get(combo.getSelectedIndex());

		servicioInscripcion.inscribirEquipo(torneo.getId(), elegido);

		avisarInscripcion();
	}

	private void inscribirIndividual(Torneo torneo) {

		if (esAdmin) {

			List<Usuario> candidatos = candidatosParticipantes(null);
			JComboBox<String> combo = comboUsuarios(candidatos);

			if (!confirmar("Participante:", combo, torneo)) {
				return;
			}

			servicioInscripcion.inscribirJugador(torneo.getId(), candidatos.get(combo.getSelectedIndex()));

		} else {

			int opcion = JOptionPane.showConfirmDialog(this,
					"¿Inscribirse en " + torneo.getNombre() + "?" + textoTarifa(torneo), "Inscripción",
					JOptionPane.YES_NO_OPTION);

			if (opcion != JOptionPane.YES_OPTION) {
				return;
			}

			servicioInscripcion.inscribirJugador(torneo.getId(), usuario);
		}

		avisarInscripcion();
	}

	private void inscribirPareja(Torneo torneo) {

		if (esAdmin) {

			List<Usuario> candidatos = candidatosParticipantes(null);
			JComboBox<String> primero = comboUsuarios(candidatos);
			JComboBox<String> segundo = comboUsuarios(candidatos);

			JPanel formulario = new JPanel(new GridLayout(0, 2, 6, 6));
			formulario.add(new JLabel("Participante 1:"));
			formulario.add(primero);
			formulario.add(new JLabel("Participante 2:"));
			formulario.add(segundo);

			int opcion = JOptionPane.showConfirmDialog(this, formulario, "Inscribir pareja",
					JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);

			if (opcion != JOptionPane.OK_OPTION) {
				return;
			}

			servicioInscripcion.inscribirPareja(torneo.getId(), candidatos.get(primero.getSelectedIndex()),
					candidatos.get(segundo.getSelectedIndex()));

		} else {

			List<Usuario> candidatos = candidatosParticipantes(usuario);
			JComboBox<String> combo = comboUsuarios(candidatos);

			if (!confirmar("Mi pareja:", combo, torneo)) {
				return;
			}

			servicioInscripcion.inscribirPareja(torneo.getId(), usuario, candidatos.get(combo.getSelectedIndex()));
		}

		avisarInscripcion();
	}

	private void retirar() {

		Torneo torneo = exigirTorneoSeleccionado();

		InscripcionTorneo inscripcion;

		if (esAdmin) {

			int fila = tablaInscripciones.getSelectedRow();

			if (fila < 0 || fila >= inscripcionesMostradas.size()) {
				throw new ReglaDeNegocioException("Seleccione la inscripción que desea retirar");
			}

			inscripcion = inscripcionesMostradas.get(fila);

		} else {

			inscripcion = inscripcionPropia(torneo);

			if (inscripcion == null) {
				throw new ReglaDeNegocioException("Usted no está inscrito en este torneo");
			}
		}

		int opcion = JOptionPane.showConfirmDialog(this,
				"¿Retirar la inscripción de " + inscripcion.getNombre() + " del torneo " + torneo.getNombre() + "?",
				"Retirar inscripción", JOptionPane.YES_NO_OPTION);

		if (opcion != JOptionPane.YES_OPTION) {
			return;
		}

		servicioInscripcion.retirarInscripcion(torneo.getId(), inscripcion.getIdentificador());

		JOptionPane.showMessageDialog(this, "Inscripción retirada", "Torneos", JOptionPane.INFORMATION_MESSAGE);

		cargarTorneos();
	}

	// AUXILIARES DE DIÁLOGOS

	private boolean confirmar(String etiqueta, JComboBox<String> combo, Torneo torneo) {

		JPanel formulario = new JPanel(new GridLayout(0, 1, 6, 6));
		formulario.add(new JLabel(etiqueta));
		formulario.add(combo);

		String tarifa = textoTarifa(torneo).trim();

		if (!tarifa.isEmpty()) {
			formulario.add(new JLabel(tarifa));
		}

		int opcion = JOptionPane.showConfirmDialog(this, formulario, "Inscripción en " + torneo.getNombre(),
				JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);

		return opcion == JOptionPane.OK_OPTION;
	}

	private String textoTarifa(Torneo torneo) {

		if (torneo.getTarifaInscripcion() > 0) {
			return "\nTarifa de inscripción: $" + torneo.getTarifaInscripcion();
		}

		return "";
	}

	private List<Usuario> candidatosParticipantes(Usuario excluido) {

		List<Usuario> candidatos = new ArrayList<>();

		for (Socio socio : club.getSocios()) {
			candidatos.add(socio);
		}

		for (Empleado empleado : club.getEmpleados()) {
			candidatos.add(empleado);
		}

		if (excluido != null) {

			for (int i = candidatos.size() - 1; i >= 0; i--) {
				if (candidatos.get(i).getLogin().equals(excluido.getLogin())) {
					candidatos.remove(i);
				}
			}
		}

		return candidatos;
	}

	private JComboBox<String> comboUsuarios(List<Usuario> usuarios) {

		JComboBox<String> combo = new JComboBox<>();

		for (Usuario u : usuarios) {
			combo.addItem(u.getLogin() + " - " + u.getNombre());
		}

		return combo;
	}

	private void avisarInscripcion() {

		JOptionPane.showMessageDialog(this, "Inscripción registrada correctamente", "Torneos",
				JOptionPane.INFORMATION_MESSAGE);
	}
}