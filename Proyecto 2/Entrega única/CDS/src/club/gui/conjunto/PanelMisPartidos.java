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

import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import club.modelo.conjunto.Competencia;
import club.modelo.conjunto.EstadisticaFutbol;
import club.modelo.conjunto.EstadisticaJugador;
import club.modelo.conjunto.Partido;
import club.modelo.usuarios.Socio;
import club.servicios.ClubSeneca;
import club.servicios.ServicioCompetencias;
import club.servicios.ServicioPartidos;
import javax.swing.BorderFactory;

public class PanelMisPartidos extends JPanel implements ActionListener {

	private static final long serialVersionUID = 1L;

	private static final String TODOS = "Todos";

	private final ServicioPartidos servicioPartidos;
	private final ServicioCompetencias servicioCompetencias;
	private final Socio socio;

	private final DefaultTableModel modelo = new DefaultTableModel(
			new String[] { "Fecha", "Tipo", "Competencia", "Local", "Visitante", "Marcador", "Estado" }, 0) {

		private static final long serialVersionUID = 1L;

		@Override
		public boolean isCellEditable(int fila, int columna) {
			return false;
		}
	};

	private final JTable tabla = new JTable(modelo);

	private final JComboBox<String> filtroEstado = new JComboBox<>(new String[] { TODOS, "PROGRAMADO", "JUGADO" });
	private final JComboBox<String> filtroTipo = new JComboBox<>(new String[] { TODOS, "Interno", "Competencia" });

	private final JLabel resumen = new JLabel(" ");
	private final JLabel detalle = new JLabel("Seleccione un partido para ver su detalle");

	private final List<Partido> visibles = new ArrayList<>();

	public PanelMisPartidos(ClubSeneca club, Socio socio) {

		this.servicioPartidos = club.getServicioPartidos();
		this.servicioCompetencias = club.getServicioCompetencias();
		this.socio = socio;

		setLayout(new BorderLayout(8, 8));
		setBorder(BorderFactory.createEmptyBorder(8, 12, 16, 12));
		

		JPanel filtros = new JPanel(new FlowLayout(FlowLayout.LEFT));
		filtros.add(new JLabel("Estado:"));
		filtroEstado.setActionCommand("FILTRAR");
		filtroEstado.addActionListener(this);
		filtros.add(filtroEstado);
		filtros.add(new JLabel("Tipo:"));
		filtroTipo.setActionCommand("FILTRAR");
		filtroTipo.addActionListener(this);
		filtros.add(filtroTipo);

		JPanel pie = new JPanel(new GridLayout(2, 1, 0, 4));
		pie.setBorder(BorderFactory.createEmptyBorder(4, 0, 8, 0));
		pie.add(resumen);
		pie.add(detalle);
		tabla.getColumnModel().getColumn(2).setPreferredWidth(300);

		add(filtros, BorderLayout.NORTH);
		add(new JScrollPane(tabla), BorderLayout.CENTER);
		add(pie, BorderLayout.SOUTH);

		tabla.addMouseListener(new MouseListener() {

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

		cargar();
	}

	@Override
	public void actionPerformed(ActionEvent e) {
		cargar();
	}

	private void cargar() {

		modelo.setRowCount(0);
		visibles.clear();
		detalle.setText("Seleccione un partido para ver su detalle");

		String estado = (String) filtroEstado.getSelectedItem();
		String tipo = (String) filtroTipo.getSelectedItem();

		int jugados = 0;
		int programados = 0;

		for (Partido partido : servicioPartidos.getPartidosDe(socio)) {

			if (!estado.equals(TODOS) && !partido.getEstado().name().equals(estado)) {
				continue;
			}

			if (!tipo.equals(TODOS) && !partido.getTipo().equals(tipo)) {
				continue;
			}

			visibles.add(partido);

			if (partido.estaJugado()) {
				jugados++;
			} else {
				programados++;
			}

			String marcador = "-";

			if (partido.estaJugado()) {
				marcador = partido.getMarcadorLocal() + " - " + partido.getMarcadorVisitante();
			}

			modelo.addRow(new Object[] { partido.getFecha(), partido.getTipo(), nombreCompetencia(partido),
					partido.getNombreLocal(), partido.getNombreVisitante(), marcador, partido.getEstado() });
		}

		resumen.setText(
				"Partidos: " + visibles.size() + "  ·  Jugados: " + jugados + "  ·  Programados: " + programados);
	}

	private String nombreCompetencia(Partido partido) {

		if (partido.getIdCompetencia() == null) {
			return "-";
		}

		Competencia competencia = servicioCompetencias.getCompetencia(partido.getIdCompetencia());

		if (competencia == null) {
			return partido.getIdCompetencia();
		}

		return competencia.getNombre();
	}

	private void mostrarDetalle() {

		int fila = tabla.getSelectedRow();

		if (fila < 0 || fila >= visibles.size()) {
			return;
		}

		Partido partido = visibles.get(tabla.convertRowIndexToModel(fila));

		if (!partido.estaJugado()) {
			detalle.setText("Partido programado para el " + partido.getFecha() + ". Aún no hay estadísticas.");
			return;
		}

		EstadisticaJugador estadistica = partido.getEstadisticaJugador(socio);

		if (estadistica == null) {
			detalle.setText("No hay estadísticas tuyas en este partido");
			return;
		}

		String[] etiquetas = etiquetas(partido.getDeporte().getNombre());

		String texto = "Mi desempeño: " + etiquetas[0] + " " + ServicioCompetencias.primerCampo(estadistica) + " · "
				+ etiquetas[1] + " " + ServicioCompetencias.segundoCampo(estadistica);

		if (estadistica instanceof EstadisticaFutbol) {

			EstadisticaFutbol futbol = (EstadisticaFutbol) estadistica;
			String roja = "No";

			if (futbol.isTarjetaRoja()) {
				roja = "Sí";
			}

			texto += " · Amarillas " + futbol.getTarjetasAmarillas() + " · Roja " + roja;
		}

		detalle.setText(texto);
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
}