package club.gui.conjunto;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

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

import club.modelo.conjunto.AcumuladoJugador;
import club.modelo.conjunto.Competencia;
import club.modelo.conjunto.Deporte;
import club.modelo.conjunto.EstadisticaFutbol;
import club.modelo.conjunto.EstadisticaJugador;
import club.modelo.conjunto.Partido;
import club.modelo.usuarios.Socio;
import club.servicios.ClubSeneca;
import club.servicios.ReglaDeNegocioException;
import club.servicios.ServicioCompetencias;
import club.servicios.ServicioEstadisticas;

public class PanelMisEstadisticas extends JPanel implements ActionListener {

	private static final long serialVersionUID = 1L;

	private static final String TODAS = "Todas";
	private static final String TODOS = "Todos";

	private final ServicioEstadisticas servicio;
	private final Socio socio;
	private final List<Competencia> competencias = new ArrayList<>();

	private final JComboBox<String> comboCompetencia = new JComboBox<>();
	private final JComboBox<String> comboDeporte = new JComboBox<>();
	private final JTextField campoDesde = new JTextField(8);
	private final JTextField campoHasta = new JTextField(8);

	private final DefaultTableModel modelo = new DefaultTableModel(new String[] { "Fecha", "Competencia", "Local",
			"Visitante", "Marcador", "Resultado", "Aporte 1", "Aporte 2", "Amarillas", "Roja" }, 0) {

		private static final long serialVersionUID = 1L;

		@Override
		public boolean isCellEditable(int fila, int columna) {
			return false;
		}
	};

	private final JTable tabla = new JTable(modelo);

	private final JLabel lineaResultados = new JLabel(" ");
	private final JLabel lineaTotales = new JLabel(" ");
	private final JLabel lineaTarjetas = new JLabel(" ");

	private final ServicioCompetencias servicioCompetencias;

	public PanelMisEstadisticas(ClubSeneca club, Socio socio) {

		this.servicio = club.getServicioEstadisticas();
		this.servicioCompetencias = club.getServicioCompetencias();
		this.socio = socio;

		setLayout(new BorderLayout(8, 8));
		setBorder(BorderFactory.createEmptyBorder(8, 12, 16, 12));

		// Solo las competencias en las que participa el socio
		comboCompetencia.addItem(TODAS);
		for (Competencia competencia : servicioCompetencias.getCompetencias()) {
			if (servicioCompetencias.participa(competencia, socio)) {
				competencias.add(competencia);
				comboCompetencia.addItem(competencia.getNombre());
			}
		}

		comboDeporte.addItem(TODOS);
		for (Deporte deporte : club.getServicioConjunto().getDeportes()) {
			comboDeporte.addItem(deporte.getNombre());
		}

		comboCompetencia.setActionCommand("APLICAR");
		comboCompetencia.addActionListener(this);
		comboDeporte.setActionCommand("APLICAR");
		comboDeporte.addActionListener(this);
		campoDesde.setActionCommand("APLICAR");
		campoDesde.addActionListener(this);
		campoHasta.setActionCommand("APLICAR");
		campoHasta.addActionListener(this);

		JPanel filtros = new JPanel(new FlowLayout(FlowLayout.LEFT));
		filtros.add(new JLabel("Competencia:"));
		filtros.add(comboCompetencia);
		filtros.add(new JLabel("Deporte:"));
		filtros.add(comboDeporte);
		filtros.add(new JLabel("Desde (AAAA-MM-DD):"));
		filtros.add(campoDesde);
		filtros.add(new JLabel("Hasta:"));
		filtros.add(campoHasta);
		filtros.add(crearBoton("Aplicar", "APLICAR"));
		filtros.add(crearBoton("Limpiar", "LIMPIAR"));

		JPanel pie = new JPanel(new GridLayout(3, 1, 0, 4));
		pie.setBorder(BorderFactory.createEmptyBorder(4, 0, 8, 0));
		pie.add(lineaResultados);
		pie.add(lineaTotales);
		pie.add(lineaTarjetas);

		add(filtros, BorderLayout.NORTH);
		add(new JScrollPane(tabla), BorderLayout.CENTER);
		add(pie, BorderLayout.SOUTH);

		cargar();
	}

	private JButton crearBoton(String texto, String comando) {

		JButton boton = new JButton(texto);
		boton.setActionCommand(comando);
		boton.addActionListener(this);

		return boton;
	}

	@Override
	public void actionPerformed(ActionEvent e) {

		if (e.getActionCommand().equals("LIMPIAR")) {

			comboCompetencia.setSelectedIndex(0);
			comboDeporte.setSelectedIndex(0);
			campoDesde.setText("");
			campoHasta.setText("");
		}

		cargar();
	}

	private void cargar() {

		try {

			String idCompetencia = null;
			int indice = comboCompetencia.getSelectedIndex();

			if (indice > 0) {
				idCompetencia = competencias.get(indice - 1).getId();
			}

			String deporte = null;

			if (comboDeporte.getSelectedIndex() > 0) {
				deporte = (String) comboDeporte.getSelectedItem();
			}

			LocalDate desde = leerFecha(campoDesde);
			LocalDate hasta = leerFecha(campoHasta);

			List<Partido> partidos = servicio.partidosJugadosDe(socio, idCompetencia, deporte, desde, hasta);

			llenarTabla(partidos);

			mostrarResumen(partidos, servicio.resultadosDe(socio, idCompetencia, deporte, desde, hasta),
					servicio.acumuladoDe(socio, idCompetencia, deporte, desde, hasta),
					servicio.tarjetasDe(socio, idCompetencia, deporte, desde, hasta));

		} catch (DateTimeParseException ex) {

			JOptionPane.showMessageDialog(this, "Las fechas deben tener el formato AAAA-MM-DD", "Fecha inválida",
					JOptionPane.WARNING_MESSAGE);

		} catch (ReglaDeNegocioException ex) {

			JOptionPane.showMessageDialog(this, ex.getMessage(), "Filtros inválidos", JOptionPane.WARNING_MESSAGE);
		}
	}

	private LocalDate leerFecha(JTextField campo) {

		String texto = campo.getText().trim();

		if (texto.isEmpty()) {
			return null;
		}

		return LocalDate.parse(texto);
	}

	private void llenarTabla(List<Partido> partidos) {

		modelo.setRowCount(0);

		for (Partido partido : partidos) {

			EstadisticaJugador estadistica = partido.getEstadisticaJugador(socio);
			String[] etiquetas = etiquetas(partido.getDeporte().getNombre());

			String competencia = nombreCompetencia(partido);
			String marcador = partido.getMarcadorLocal() + " - " + partido.getMarcadorVisitante();

			String aporte1 = etiquetas[0] + " " + ServicioCompetencias.primerCampo(estadistica);
			String aporte2 = etiquetas[1] + " " + ServicioCompetencias.segundoCampo(estadistica);

			String amarillas = "-";
			String roja = "-";

			if (estadistica instanceof EstadisticaFutbol) {

				EstadisticaFutbol futbol = (EstadisticaFutbol) estadistica;
				amarillas = String.valueOf(futbol.getTarjetasAmarillas());
				roja = "No";

				if (futbol.isTarjetaRoja()) {
					roja = "Sí";
				}
			}

			modelo.addRow(new Object[] { partido.getFecha(), competencia, partido.getNombreLocal(),
					partido.getNombreVisitante(), marcador, resultado(partido), aporte1, aporte2, amarillas, roja });
		}
	}

	private String resultado(Partido partido) {

		int[] marcador = partido.marcadorDeSocio(socio);

		if (marcador == null) {
			return "-";
		}

		if (marcador[0] > marcador[1]) {
			return "Victoria";
		}

		if (marcador[0] == marcador[1]) {
			return "Empate";
		}

		return "Derrota";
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

	private void mostrarResumen(List<Partido> partidos, int[] resultados, AcumuladoJugador total, int[] tarjetas) {

		if (partidos.isEmpty()) {
			lineaResultados.setText("Sin partidos jugados con estos filtros");
			lineaTotales.setText(" ");
			lineaTarjetas.setText(" ");
			return;
		}

		lineaResultados.setText("Partidos jugados: " + partidos.size() + "  ·  Victorias: " + resultados[0]
				+ "  ·  Empates: " + resultados[1] + "  ·  Derrotas: " + resultados[2]);

		Set<String> deportes = new HashSet<>();

		for (Partido partido : partidos) {
			deportes.add(partido.getDeporte().getNombre());
		}

		if (deportes.size() == 1) {

			String[] etiquetas = etiquetas(deportes.iterator().next());

			lineaTotales.setText(
					"Total " + etiquetas[0] + ": " + total.getA() + "  ·  Total " + etiquetas[1] + ": " + total.getB());

			if (deportes.iterator().next().equalsIgnoreCase("FUTBOL")) {
				lineaTarjetas.setText("Tarjetas amarillas: " + tarjetas[0] + "  ·  Tarjetas rojas: " + tarjetas[1]);
			} else {
				lineaTarjetas.setText(" ");
			}

		} else {

			lineaTotales.setText("Hay partidos de varios deportes: elige un deporte para ver los totales");
			lineaTarjetas.setText("Tarjetas amarillas: " + tarjetas[0] + "  ·  Tarjetas rojas: " + tarjetas[1]);
		}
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