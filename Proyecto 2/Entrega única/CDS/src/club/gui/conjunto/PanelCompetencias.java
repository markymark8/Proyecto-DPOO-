package club.gui.conjunto;

import java.awt.BorderLayout;
import java.awt.Dimension;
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
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

import club.modelo.conjunto.AcumuladoJugador;
import club.modelo.conjunto.Categoria;
import club.modelo.conjunto.Competencia;
import club.modelo.conjunto.Deporte;
import club.modelo.conjunto.Equipo;
import club.modelo.conjunto.Fase;
import club.modelo.conjunto.FilaPosicion;
import club.modelo.conjunto.InscripcionCompetencia;
import club.modelo.conjunto.InstitucionRival;
import club.modelo.conjunto.IntegranteEquipo;
import club.modelo.conjunto.Partido;
import club.modelo.conjunto.PartidoCompetencia;
import club.modelo.conjunto.PartidoExterno;
import club.modelo.conjunto.TipoFase;
import club.modelo.usuarios.Administrador;
import club.modelo.usuarios.Socio;
import club.modelo.usuarios.Usuario;
import club.servicios.ClubSeneca;
import club.servicios.ReglaDeNegocioException;
import club.servicios.ServicioCompetencias;
import javax.swing.SwingUtilities;

public class PanelCompetencias extends JPanel implements ActionListener {

	private static final long serialVersionUID = 1L;

	private final ServicioCompetencias servicio;
	private final boolean esAdmin;
	private final Socio socio;

	private final DefaultTableModel modeloCompetencias = modeloNoEditable("Id", "Nombre", "Organizador", "Temporada",
			"Deporte", "Categoría", "Rivales", "Inscritos");
	private final DefaultTableModel modeloPosiciones = modeloNoEditable("Equipo", "PJ", "G", "E", "P", "GF", "GC", "DG",
			"Pts");
	private final DefaultTableModel modeloPartidos = modeloNoEditable("Fecha", "Local", "Visitante", "Estado",
			"Marcador", "Tipo");
	private final DefaultTableModel modeloJugadores = modeloNoEditable("Jugador", "Partidos", "Goles", "Asistencias");

	private final JTable tablaCompetencias = new JTable(modeloCompetencias);
	private final JTable tablaPartidos = new JTable(modeloPartidos); 

	private final JComboBox<String> comboFase = new JComboBox<>();
	private final JLabel mensajePosiciones = new JLabel(" ");
	private final JLabel etiquetaCampeon = new JLabel(" ");
	private final JLabel resumenSocio = new JLabel(" ");
	private final ClubSeneca club;

	private List<Competencia> competencias = new ArrayList<>();
	private List<Fase> fases = new ArrayList<>();
	private List<Partido> partidosMostrados = new ArrayList<>();
	private Competencia seleccionada;

	public PanelCompetencias(ClubSeneca club, Usuario usuario) {

		this.servicio = club.getServicioCompetencias();
		this.esAdmin = usuario instanceof Administrador;
		this.socio = (usuario instanceof Socio) ? (Socio) usuario : null;
		this.club = club;

		setLayout(new BorderLayout(8, 8));

		// norte: competencias
		JScrollPane scrollCompetencias = new JScrollPane(tablaCompetencias);
		scrollCompetencias.setPreferredSize(new Dimension(0, 140));
		add(scrollCompetencias, BorderLayout.NORTH);

		// centro: detalle de la competencia seleccionada
		comboFase.setActionCommand("FASE");
		comboFase.addActionListener(this);

		JPanel panelPosiciones = new JPanel(new BorderLayout());
		JPanel barraFase = new JPanel();
		barraFase.add(new JLabel("Fase"));
		barraFase.add(comboFase);
		barraFase.add(mensajePosiciones);
		barraFase.add(etiquetaCampeon);
		panelPosiciones.add(barraFase, BorderLayout.NORTH);
		panelPosiciones.add(new JScrollPane(new JTable(modeloPosiciones)), BorderLayout.CENTER);

		JTabbedPane detalle = new JTabbedPane();
		detalle.addTab("Posiciones", panelPosiciones);
		detalle.addTab("Partidos", new JScrollPane(tablaPartidos));
		detalle.addTab("Jugadores", new JScrollPane(new JTable(modeloJugadores)));
		add(detalle, BorderLayout.CENTER);

		// sur: resumen del socio / botones del admin
		if (esAdmin) {
			JPanel botones = new JPanel(new GridLayout(2, 4, 6, 6));
			agregarBoton(botones, "Nueva competencia", "NUEVA");
			agregarBoton(botones, "Agregar rival", "RIVAL");
			agregarBoton(botones, "Definir fase", "DEFINIR_FASE");
			agregarBoton(botones, "Inscribir equipo", "INSCRIBIR");
			agregarBoton(botones, "Programar partido del club", "PARTIDO_CLUB");
			agregarBoton(botones, "Programar partido externo", "PARTIDO_EXTERNO");
			agregarBoton(botones, "Registrar resultado", "RESULTADO");
			agregarBoton(botones, "Generar enfrentamientos", "GENERAR");
			add(botones, BorderLayout.SOUTH);
		} else {
			add(resumenSocio, BorderLayout.SOUTH);
		}

		tablaCompetencias.addMouseListener(new MouseListener() {
			@Override
			public void mouseClicked(MouseEvent e) {
				mostrarDetalle();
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

		cargarCompetencias();
	}

	@Override
	public void actionPerformed(ActionEvent e) {
		String comando = e.getActionCommand();
		try {
			if ("FASE".equals(comando)) {
				cargarPosiciones();
			} else if ("NUEVA".equals(comando)) {
				nuevaCompetencia();
			} else if ("RIVAL".equals(comando)) {
				agregarRival();
			} else if ("DEFINIR_FASE".equals(comando)) {
				definirFase();
			} else if ("INSCRIBIR".equals(comando)) {
				inscribirEquipo();
			} else if ("PARTIDO_CLUB".equals(comando)) {
				programarPartidoClub();
			} else if ("PARTIDO_EXTERNO".equals(comando)) {
				programarPartidoExterno();
			} else if ("RESULTADO".equals(comando)) {
				registrarResultado();
			} else if ("GENERAR".equals(comando)) {
				generarEnfrentamientos();
			}

		} catch (ReglaDeNegocioException ex) {
			JOptionPane.showMessageDialog(this, ex.getMessage(), "Error de negocio", JOptionPane.ERROR_MESSAGE);
		}
	}

	private void agregarBoton(JPanel panel, String texto, String comando) {
		JButton boton = new JButton(texto);
		boton.setActionCommand(comando);
		boton.addActionListener(this);
		panel.add(boton);
	}

	private boolean haySeleccion() {
		if (seleccionada == null) {
			JOptionPane.showMessageDialog(this, "Seleccione primero una competencia de la tabla.");
			return false;
		}
		return true;
	}

// recarga la tabla 
	private void refrescar() {
		String id = (seleccionada == null) ? null : seleccionada.getId();
		cargarCompetencias();
		seleccionada = null;
		if (id != null) {
			for (int i = 0; i < competencias.size(); i++) {
				if (competencias.get(i).getId().equals(id)) {
					tablaCompetencias.setRowSelectionInterval(i, i);
					mostrarDetalle();
					break;
				}
			}
		}
	}

	private void cargarCompetencias() {
		modeloCompetencias.setRowCount(0);
		competencias = new ArrayList<>();

		List<Competencia> disponibles;

		if (esAdmin) {
			disponibles = servicio.getCompetencias();
		} else {
			disponibles = new ArrayList<>();

			for (Competencia c : servicio.getCompetencias()) {
				if (servicio.participa(c, socio)) {
					disponibles.add(c);
				}
			}
		}

		for (Competencia c : disponibles) {
			competencias.add(c);

			String rivales = "";

			for (int i = 0; i < c.getRivales().size(); i++) {
				if (i > 0) {
					rivales += ", ";
				}

				rivales += c.getRivales().get(i).getNombre();
			}

			modeloCompetencias.addRow(new Object[] { c.getId(), c.getNombre(), c.getOrganizador(), c.getTemporada(),
					c.getDeporte().getNombre(), c.getCategoria(), rivales, c.getInscripciones().size() });
		}
	}

	private void mostrarDetalle() {
		int fila = tablaCompetencias.getSelectedRow();
		if (fila == -1) {
			return;
		}
		seleccionada = competencias.get(tablaCompetencias.convertRowIndexToModel(fila));

		cargarFases();
		cargarPartidos();
		cargarJugadores();
		actualizarCampeon();
		if (socio != null) {
			actualizarResumenSocio();
		}
	}

	private void cargarFases() {
		fases = new ArrayList<>(seleccionada.getFases());
		comboFase.removeAllItems();
		for (Fase f : fases) {
			comboFase.addItem(f.getOrden() + " - " + f.getNombre() + " (" + f.getTipo() + ")");
		}
		cargarPosiciones();
	}

	private void cargarPosiciones() {
		modeloPosiciones.setRowCount(0);
		mensajePosiciones.setText(" ");

		int pos = comboFase.getSelectedIndex();

		if (seleccionada == null || pos == -1) {
			return;
		}

		Fase fase = fases.get(pos);

		try {
			List<FilaPosicion> filas = servicio.tablaPosiciones(seleccionada, fase.getOrden());

			for (FilaPosicion fila : filas) {
				modeloPosiciones.addRow(new Object[] { fila.getNombre(), fila.getJugados(), fila.getGanados(),
						fila.getEmpatados(), fila.getPerdidos(), fila.getGolesFavor(), fila.getGolesContra(),
						fila.getDiferencia(), fila.getPuntos() });
			}

		} catch (ReglaDeNegocioException ex) {
			mensajePosiciones.setText(ex.getMessage());
		}
	}

	private void cargarPartidos() {
		modeloPartidos.setRowCount(0);
		partidosMostrados = new ArrayList<>();

		partidosMostrados.addAll(servicio.getPartidosDe(seleccionada));
		partidosMostrados.addAll(servicio.getPartidosExternosDe(seleccionada));

		for (Partido partido : partidosMostrados) {

			String marcador = "-";

			if (partido.estaJugado()) {
				marcador = partido.getMarcadorLocal() + " - " + partido.getMarcadorVisitante();
			}

			modeloPartidos.addRow(new Object[] { partido.getFecha(), partido.getNombreLocal(),
					partido.getNombreVisitante(), partido.getEstado(), marcador, partido.getTipo() });
		}
	}

	private void cargarJugadores() {
		modeloJugadores.setRowCount(0);

		String[] etiquetas = etiquetas(seleccionada.getDeporte().getNombre());

		modeloJugadores.setColumnIdentifiers(new Object[] { "Jugador", "Partidos", etiquetas[0], etiquetas[1] });

		List<AcumuladoJugador> acumulados = servicio.estadisticasAcumuladas(seleccionada);

		for (AcumuladoJugador a : acumulados) {
			modeloJugadores.addRow(new Object[] { a.getNombre(), a.getPartidos(), a.getA(), a.getB() });
		}
	}

	private void actualizarResumenSocio() {
		AcumuladoJugador mio = servicio.acumuladoDe(seleccionada, socio);
		int[] puestos = servicio.posicionesDe(seleccionada, socio);

		if (mio == null || puestos == null) {
			resumenSocio.setText("Aún no tienes estadísticas en esta competencia.");
			return;
		}

		String[] etiquetas = etiquetas(seleccionada.getDeporte().getNombre());

		resumenSocio.setText("Mis " + etiquetas[0] + ": " + mio.getA() + " (puesto " + puestos[0] + ")" + " · Mis "
				+ etiquetas[1] + ": " + mio.getB() + " (puesto " + puestos[1] + ")");
	}

	private String[] etiquetas(String deporte) {
		if (deporte.equalsIgnoreCase("FUTBOL")) {
			return new String[] { "Goles", "Asistencias" };
		}
		if (deporte.equalsIgnoreCase("BASKET")) {
			return new String[] { "Puntos", "Rebotes" };
		}
		return new String[] { "Aces", "Bloqueos" };
	}

	private static DefaultTableModel modeloNoEditable(String... columnas) {
		return new DefaultTableModel(columnas, 0) {
			@Override
			public boolean isCellEditable(int fila, int columna) {
				return false;
			}
		};
	}

	private void nuevaCompetencia() {
		JTextField nombre = new JTextField(20);
		JTextField organizador = new JTextField(20);
		JTextField temporada = new JTextField(String.valueOf(java.time.LocalDate.now().getYear()), 20);

		List<Deporte> deportes = club.getServicioConjunto().getDeportes();

		JComboBox<String> comboDeporte = new JComboBox<>();

		for (Deporte d : deportes) {
			comboDeporte.addItem(d.getNombre());
		}

		JComboBox<Categoria> comboCategoria = new JComboBox<>(Categoria.values());

		JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));

		form.add(new JLabel("Nombre"));
		form.add(nombre);

		form.add(new JLabel("Organizador"));
		form.add(organizador);

		form.add(new JLabel("Temporada"));
		form.add(temporada);

		form.add(new JLabel("Deporte"));
		form.add(comboDeporte);

		form.add(new JLabel("Categoría"));
		form.add(comboCategoria);

		int opcion = JOptionPane.showConfirmDialog(this, form, "Nueva competencia", JOptionPane.OK_CANCEL_OPTION,
				JOptionPane.PLAIN_MESSAGE);

		if (opcion != JOptionPane.OK_OPTION || comboDeporte.getSelectedIndex() == -1) {
			return;
		}

		Deporte deporte = deportes.get(comboDeporte.getSelectedIndex());
		Categoria categoria = (Categoria) comboCategoria.getSelectedItem();

		Competencia nueva = servicio.registrarCompetencia(nombre.getText().strip(), organizador.getText().strip(),
				temporada.getText().strip(), deporte, categoria);

		seleccionada = nueva;
		refrescar();
	}

	private void agregarRival() {
		if (!haySeleccion()) {
			return;
		}

		String nombre = JOptionPane.showInputDialog(this, "Nombre de la institución rival:");

		if (nombre == null) {
			return;
		}

		servicio.registrarRival(seleccionada, nombre.strip());

		refrescar();
	}

	private void actualizarCampeon() {
		String campeon = servicio.campeonDe(seleccionada);

		if (campeon == null) {
			etiquetaCampeon.setText(" ");
		} else {
			etiquetaCampeon.setText("Campeón: " + campeon);
		}
	}
	
	private void generarEnfrentamientos() {
		if (!haySeleccion()) {
			return;
		}

		List<Fase> eliminatorias = new ArrayList<>();

		for (Fase f : seleccionada.getFases()) {
			if (f.esEliminacion()) {
				eliminatorias.add(f);
			}
		}

		if (eliminatorias.isEmpty()) {
			JOptionPane.showMessageDialog(this,
					"La competencia no tiene fases de eliminación. Defina una con \"Definir fase\".");
			return;
		}

		JComboBox<String> comboDestino = new JComboBox<>();

		for (Fase f : eliminatorias) {
			comboDestino.addItem(f.getOrden() + " - " + f.getNombre());
		}

		JTextField escenario = new JTextField(15);
		JTextField fecha = new JTextField(15);

		JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));

		form.add(new JLabel("Fase a generar"));
		form.add(comboDestino);

		form.add(new JLabel("Escenario"));
		form.add(escenario);

		form.add(new JLabel("Fecha (AAAA-MM-DD)"));
		form.add(fecha);

		int opcion = JOptionPane.showConfirmDialog(this, form, "Generar enfrentamientos", JOptionPane.OK_CANCEL_OPTION,
				JOptionPane.PLAIN_MESSAGE);

		if (opcion != JOptionPane.OK_OPTION) {
			return;
		}

		LocalDate fechaPartido;

		try {
			fechaPartido = LocalDate.parse(fecha.getText().strip());

		} catch (DateTimeParseException ex) {
			JOptionPane.showMessageDialog(this, "La fecha debe tener el formato AAAA-MM-DD.", "Datos inválidos",
					JOptionPane.ERROR_MESSAGE);
			return;
		}

		Fase destino = eliminatorias.get(comboDestino.getSelectedIndex());

		List<Partido> creados = servicio.generarEnfrentamientos(seleccionada, destino.getOrden(), fechaPartido,
				escenario.getText().strip());

		refrescar();

		JOptionPane.showMessageDialog(this,
				"Se generaron " + creados.size() + " enfrentamientos para la fase " + destino.getNombre()
						+ ". Regístrelos en la pestaña Partidos.",
				"Enfrentamientos generados", JOptionPane.INFORMATION_MESSAGE);
	}

	private void definirFase() {
		if (!haySeleccion()) {
			return;
		}

		JTextField orden = new JTextField(15);
		JTextField nombre = new JTextField(15);

		JComboBox<TipoFase> comboTipo = new JComboBox<>(TipoFase.values());

		JTextField clasificados = new JTextField("0", 15);

		JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));

		form.add(new JLabel("Orden (1, 2, ...)"));
		form.add(orden);

		form.add(new JLabel("Nombre"));
		form.add(nombre);

		form.add(new JLabel("Tipo"));
		form.add(comboTipo);

		form.add(new JLabel("Clasificados"));
		form.add(clasificados);

		int opcion = JOptionPane.showConfirmDialog(this, form, "Definir fase", JOptionPane.OK_CANCEL_OPTION,
				JOptionPane.PLAIN_MESSAGE);

		if (opcion != JOptionPane.OK_OPTION) {
			return;
		}

		try {
			int ordenNumero = Integer.parseInt(orden.getText().strip());
			int clasificadosNumero = Integer.parseInt(clasificados.getText().strip());

			servicio.definirFase(seleccionada, ordenNumero, nombre.getText().strip(),
					(TipoFase) comboTipo.getSelectedItem(), clasificadosNumero);

			refrescar();

		} catch (NumberFormatException ex) {
			JOptionPane.showMessageDialog(this, "El orden y los clasificados deben ser números enteros.",
					"Datos inválidos", JOptionPane.ERROR_MESSAGE);
		}
	}

	private void inscribirEquipo() {
		if (!haySeleccion()) {
			return;
		}

		List<Equipo> candidatos = new ArrayList<>();

		for (Equipo eq : club.getServicioConjunto().getEquipos()) {
			if (eq.isActivo() && eq.getDeporte().getNombre().equalsIgnoreCase(seleccionada.getDeporte().getNombre())
					&& eq.getCategoria() == seleccionada.getCategoria() && seleccionada.getInscripcion(eq) == null) {

				candidatos.add(eq);
			}
		}

		if (candidatos.isEmpty()) {
			JOptionPane.showMessageDialog(this, "No hay equipos disponibles para inscribir en esta competencia.");
			return;
		}

		String[] opciones = new String[candidatos.size()];

		for (int i = 0; i < candidatos.size(); i++) {
			opciones[i] = candidatos.get(i).getId() + " - " + candidatos.get(i).getNombre();
		}

		String elegido = (String) JOptionPane.showInputDialog(this, "Equipo a inscribir:", "Inscribir equipo",
				JOptionPane.QUESTION_MESSAGE, null, opciones, opciones[0]);

		if (elegido == null) {
			return;
		}

		Equipo equipo = null;

		for (int i = 0; i < opciones.length; i++) {
			if (opciones[i].equals(elegido)) {
				equipo = candidatos.get(i);
				break;
			}
		}

		if (equipo == null) {
			return;
		}

		List<IntegranteEquipo> habilitados = equipo.getHabilitadosInterno();

		if (habilitados.isEmpty()) {
			JOptionPane.showMessageDialog(this, "El equipo no tiene jugadores habilitados.");
			return;
		}

		String[] nombres = new String[habilitados.size()];

		for (int i = 0; i < habilitados.size(); i++) {
			nombres[i] = habilitados.get(i).getSocio().getNombre();
		}

		JList<String> listaJugadores = new JList<>(nombres);

		listaJugadores.setSelectionInterval(0, nombres.length - 1);

		JPanel contenido = new JPanel(new BorderLayout(4, 4));

		contenido.add(new JLabel("Nómina (Cmd/Ctrl + clic para elegir varios)"), BorderLayout.NORTH);

		contenido.add(new JScrollPane(listaJugadores), BorderLayout.CENTER);

		int opcion = JOptionPane.showConfirmDialog(this, contenido, "Nómina de " + equipo.getNombre(),
				JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);

		if (opcion != JOptionPane.OK_OPTION) {
			return;
		}

		List<Socio> nomina = new ArrayList<>();

		for (int indice : listaJugadores.getSelectedIndices()) {
			nomina.add(habilitados.get(indice).getSocio());
		}

		servicio.inscribirEquipo(seleccionada, equipo, nomina);

		refrescar();
	}

	private Partido partidoSeleccionado() {
		int fila = tablaPartidos.getSelectedRow();
		if (fila == -1) {
			return null;
		}
		return partidosMostrados.get(tablaPartidos.convertRowIndexToModel(fila));
	}

	private void programarPartidoClub() {
		if (!haySeleccion()) {
			return;
		}
		List<InscripcionCompetencia> inscripciones = seleccionada.getInscripciones();
		List<InstitucionRival> rivales = seleccionada.getRivales();
		if (inscripciones.isEmpty() || rivales.isEmpty() || fases.isEmpty()) {
			JOptionPane.showMessageDialog(this,
					"La competencia necesita al menos un equipo inscrito, un rival y una fase.");
			return;
		}

		JComboBox<String> comboEquipo = new JComboBox<>();
		for (InscripcionCompetencia i : inscripciones) {
			comboEquipo.addItem(i.getEquipo().getNombre());
		}
		JComboBox<String> comboRival = new JComboBox<>();
		for (InstitucionRival r : rivales) {
			comboRival.addItem(r.getNombre());
		}
		JComboBox<String> comboFasePartido = new JComboBox<>();
		for (Fase f : fases) {
			comboFasePartido.addItem(f.getOrden() + " - " + f.getNombre());
		}
		JComboBox<String> comboLocalia = new JComboBox<>(new String[] { "Club local", "Club visitante" });
		JTextField jornada = new JTextField("1", 10);
		JTextField escenario = new JTextField(20);
		JTextField fecha = new JTextField(java.time.LocalDate.now().toString(), 10);

		JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
		form.add(new JLabel("Equipo del club"));
		form.add(comboEquipo);
		form.add(new JLabel("Rival"));
		form.add(comboRival);
		form.add(new JLabel("Fase"));
		form.add(comboFasePartido);
		form.add(new JLabel("Localía"));
		form.add(comboLocalia);
		form.add(new JLabel("Jornada"));
		form.add(jornada);
		form.add(new JLabel("Escenario"));
		form.add(escenario);
		form.add(new JLabel("Fecha (AAAA-MM-DD)"));
		form.add(fecha);

		int opcion = JOptionPane.showConfirmDialog(this, form, "Programar partido del club",
				JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
		if (opcion != JOptionPane.OK_OPTION) {
			return;
		}
		try {
			int jornadaNumero = Integer.parseInt(jornada.getText().strip());
			
			java.time.LocalDate fechaPartido = java.time.LocalDate.parse(fecha.getText().strip());

			servicio.registrarPartido(seleccionada, inscripciones.get(comboEquipo.getSelectedIndex()).getEquipo(),
					rivales.get(comboRival.getSelectedIndex()).getNombre(), jornadaNumero,
					fases.get(comboFasePartido.getSelectedIndex()).getOrden(), comboLocalia.getSelectedIndex() == 0,
					escenario.getText().strip(), fechaPartido);

			refrescar();
		} catch (NumberFormatException ex) {
			JOptionPane.showMessageDialog(this, "La jornada debe ser un número entero.", "Datos inválidos",
					JOptionPane.ERROR_MESSAGE);
		} catch (java.time.format.DateTimeParseException ex) {
			JOptionPane.showMessageDialog(this, "La fecha debe tener el formato AAAA-MM-DD.", "Fecha inválida",
					JOptionPane.ERROR_MESSAGE);
		}
	}

	private void programarPartidoExterno() {
		if (!haySeleccion()) {
			return;
		}

		List<InstitucionRival> rivales = seleccionada.getRivales();

		if (rivales.size() < 2 || fases.isEmpty()) {
			JOptionPane.showMessageDialog(this, "La competencia necesita al menos dos rivales y una fase.");
			return;
		}

		JComboBox<String> comboLocal = new JComboBox<>();
		JComboBox<String> comboVisitante = new JComboBox<>();

		for (InstitucionRival rival : rivales) {
			comboLocal.addItem(rival.getNombre());
			comboVisitante.addItem(rival.getNombre());
		}

		JComboBox<String> comboFasePartido = new JComboBox<>();

		for (Fase fase : fases) {
			comboFasePartido.addItem(fase.getOrden() + " - " + fase.getNombre());
		}

		JTextField jornada = new JTextField("1", 10);
		JTextField escenario = new JTextField(20);
		JTextField fecha = new JTextField(java.time.LocalDate.now().toString(), 10);

		JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));

		form.add(new JLabel("Rival local"));
		form.add(comboLocal);

		form.add(new JLabel("Rival visitante"));
		form.add(comboVisitante);

		form.add(new JLabel("Fase"));
		form.add(comboFasePartido);

		form.add(new JLabel("Jornada"));
		form.add(jornada);

		form.add(new JLabel("Escenario"));
		form.add(escenario);

		form.add(new JLabel("Fecha (AAAA-MM-DD)"));
		form.add(fecha);

		int opcion = JOptionPane.showConfirmDialog(this, form, "Programar partido externo",
				JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);

		if (opcion != JOptionPane.OK_OPTION) {
			return;
		}

		if (comboLocal.getSelectedIndex() == comboVisitante.getSelectedIndex()) {
			JOptionPane.showMessageDialog(this, "Los dos equipos rivales deben ser diferentes.");
			return;
		}

		try {
			int jornadaNumero = Integer.parseInt(jornada.getText().strip());

			java.time.LocalDate fechaPartido = java.time.LocalDate.parse(fecha.getText().strip());

			servicio.registrarPartidoExterno(seleccionada, (String) comboLocal.getSelectedItem(),
					(String) comboVisitante.getSelectedItem(), jornadaNumero,
					fases.get(comboFasePartido.getSelectedIndex()).getOrden(), escenario.getText().strip(),
					fechaPartido);

			refrescar();

		} catch (NumberFormatException ex) {
			JOptionPane.showMessageDialog(this, "La jornada debe ser un número entero.", "Datos inválidos",
					JOptionPane.ERROR_MESSAGE);

		} catch (java.time.format.DateTimeParseException ex) {
			JOptionPane.showMessageDialog(this, "La fecha debe tener el formato AAAA-MM-DD.", "Fecha inválida",
					JOptionPane.ERROR_MESSAGE);
		}
	}

	private void registrarResultado() {
		Partido partido = partidoSeleccionado();
		if (partido == null) {
			JOptionPane.showMessageDialog(this, "Seleccione un partido en la pestaña Partidos.");
			return;
		}
		if (partido.estaJugado()) {
			JOptionPane.showMessageDialog(this, "Este partido ya tiene un resultado registrado.");
			return;
		}
		if (partido instanceof PartidoCompetencia) {
			new DialogoResultadoCompetencia(SwingUtilities.getWindowAncestor(this), club, (PartidoCompetencia) partido)
					.setVisible(true);
		} else if (partido instanceof PartidoExterno) {
			resultadoExterno((PartidoExterno) partido);
		}
		refrescar();
	}

	private void resultadoExterno(PartidoExterno partido) {
		JTextField marcadorLocal = new JTextField(5);
		JTextField marcadorVisitante = new JTextField(5);

		JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));

		form.add(new JLabel(partido.getNombreLocal()));
		form.add(marcadorLocal);

		form.add(new JLabel(partido.getNombreVisitante()));
		form.add(marcadorVisitante);

		int opcion = JOptionPane.showConfirmDialog(this, form, "Registrar resultado", JOptionPane.OK_CANCEL_OPTION,
				JOptionPane.PLAIN_MESSAGE);

		if (opcion != JOptionPane.OK_OPTION) {
			return;
		}

		try {
			int golesLocal = Integer.parseInt(marcadorLocal.getText().strip());

			int golesVisitante = Integer.parseInt(marcadorVisitante.getText().strip());

			if (golesLocal < 0 || golesVisitante < 0) {
				JOptionPane.showMessageDialog(this, "Los marcadores no pueden ser negativos.", "Datos inválidos",
						JOptionPane.ERROR_MESSAGE);
				return;
			}

			servicio.registrarResultadoExterno(partido, golesLocal, golesVisitante);

		} catch (NumberFormatException ex) {
			JOptionPane.showMessageDialog(this, "Los marcadores deben ser números enteros.", "Datos inválidos",
					JOptionPane.ERROR_MESSAGE);
		}
	}
}