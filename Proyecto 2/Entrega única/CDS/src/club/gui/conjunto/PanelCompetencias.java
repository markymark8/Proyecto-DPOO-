package club.gui.conjunto;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

import club.modelo.conjunto.AcumuladoJugador;
import club.modelo.conjunto.Competencia;
import club.modelo.conjunto.Fase;
import club.modelo.conjunto.FilaPosicion;
import club.modelo.conjunto.Partido;
import club.modelo.usuarios.Administrador;
import club.modelo.usuarios.Socio;
import club.modelo.usuarios.Usuario;
import club.servicios.ClubSeneca;
import club.servicios.ReglaDeNegocioException;
import club.servicios.ServicioCompetencias;

public class PanelCompetencias extends JPanel implements ActionListener {

	private static final long serialVersionUID = 1L;

	private final ServicioCompetencias servicio;
	private final boolean esAdmin;
	private final Socio socio;

	private final DefaultTableModel modeloCompetencias = modeloNoEditable("Id", "Nombre", "Organizador", "Temporada",
			"Deporte", "Categoría");
	private final DefaultTableModel modeloPosiciones = modeloNoEditable("Equipo", "PJ", "G", "E", "P", "GF", "GC", "DG",
			"Pts");
	private final DefaultTableModel modeloPartidos = modeloNoEditable("Fecha", "Local", "Visitante", "Estado",
			"Marcador", "Tipo");
	private final DefaultTableModel modeloJugadores = modeloNoEditable("Jugador", "Partidos", "Goles", "Asistencias");

	private final JTable tablaCompetencias = new JTable(modeloCompetencias);

	private final JComboBox<String> comboFase = new JComboBox<>();
	private final JLabel mensajePosiciones = new JLabel(" ");
	private final JLabel resumenSocio = new JLabel(" ");

	private List<Competencia> competencias = new ArrayList<>();
	private List<Fase> fases = new ArrayList<>();
	private List<Partido> partidosMostrados = new ArrayList<>();
	private Competencia seleccionada;

	public PanelCompetencias(ClubSeneca club, Usuario usuario) {

		this.servicio = club.getServicioCompetencias();
		this.esAdmin = usuario instanceof Administrador;
		this.socio = (usuario instanceof Socio) ? (Socio) usuario : null;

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
		panelPosiciones.add(barraFase, BorderLayout.NORTH);
		panelPosiciones.add(new JScrollPane(new JTable(modeloPosiciones)), BorderLayout.CENTER);

		JTabbedPane detalle = new JTabbedPane();
		detalle.addTab("Posiciones", panelPosiciones);
		detalle.addTab("Partidos", new JScrollPane(new JTable(modeloPartidos)));
		detalle.addTab("Jugadores", new JScrollPane(new JTable(modeloJugadores)));
		add(detalle, BorderLayout.CENTER);

		// sur: resumen del socio
		if (!esAdmin) {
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
		if ("FASE".equals(e.getActionCommand())) {
			cargarPosiciones();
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

			modeloCompetencias.addRow(new Object[] { c.getId(), c.getNombre(), c.getOrganizador(), c.getTemporada(),
					c.getDeporte().getNombre(), c.getCategoria() });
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
		cargarPosiciones(); // por si la lista de fases queda vacía y no salta el evento del combo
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

	// TODO: reemplazar por ModelosTabla cuando se haga el refactor pendiente
	private static DefaultTableModel modeloNoEditable(String... columnas) {
		return new DefaultTableModel(columnas, 0) {
			@Override
			public boolean isCellEditable(int fila, int columna) {
				return false;
			}
		};
	}
}