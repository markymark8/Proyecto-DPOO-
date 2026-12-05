package club.gui.conjunto;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;

import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.axis.CategoryLabelPositions;
import org.jfree.chart.axis.NumberAxis;
import org.jfree.chart.labels.StandardPieSectionLabelGenerator;
import org.jfree.chart.plot.PiePlot;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.chart.plot.CategoryPlot;
import org.jfree.chart.renderer.category.LineAndShapeRenderer;
import org.jfree.data.category.DefaultCategoryDataset;
import org.jfree.data.general.DefaultPieDataset;

import club.modelo.conjunto.AcumuladoJugador;
import club.modelo.conjunto.Competencia;
import club.modelo.conjunto.Equipo;
import club.modelo.conjunto.Partido;
import club.servicios.ClubSeneca;
import club.servicios.ReglaDeNegocioException;
import club.servicios.ServicioEstadisticas;

public class PanelEstadisticas extends JPanel implements ActionListener {

	private static final long serialVersionUID = 1L;

	private final ServicioEstadisticas servicio;
	private final List<Equipo> equipos;
	private final List<Competencia> competencias;

	private final JComboBox<String> comboEquipo = new JComboBox<>();
	private final JComboBox<String> comboCompetencia = new JComboBox<>();
	private final JTextField campoDesde = new JTextField(8);
	private final JTextField campoHasta = new JTextField(8);

	private final DefaultPieDataset<String> datosResultados = new DefaultPieDataset<>();
	private final DefaultCategoryDataset datosJugadores = new DefaultCategoryDataset();
	private final DefaultCategoryDataset datosTarjetas = new DefaultCategoryDataset();
	private final DefaultCategoryDataset datosEvolucion = new DefaultCategoryDataset();

	private final JFreeChart graficaJugadores;
	private final JFreeChart graficaEvolucion;

	public PanelEstadisticas(ClubSeneca club) {

		this.servicio = club.getServicioEstadisticas();
		this.equipos = new ArrayList<>(club.getServicioConjunto().getEquipos());
		this.competencias = new ArrayList<>(club.getServicioCompetencias().getCompetencias());

		setLayout(new BorderLayout(8, 8));

		// FILTROS
		for (Equipo e : equipos) {
			comboEquipo.addItem(e.getNombre());
		}
		comboCompetencia.addItem("Todos los partidos");
		for (Competencia c : competencias) {
			comboCompetencia.addItem(c.getNombre());
		}

		comboEquipo.setActionCommand("APLICAR");
		comboEquipo.addActionListener(this);
		comboCompetencia.setActionCommand("APLICAR");
		comboCompetencia.addActionListener(this);
		campoDesde.setActionCommand("APLICAR");
		campoDesde.addActionListener(this);
		campoHasta.setActionCommand("APLICAR");
		campoHasta.addActionListener(this);

		JButton aplicar = new JButton("Aplicar");
		aplicar.setActionCommand("APLICAR");
		aplicar.addActionListener(this);

		JButton limpiar = new JButton("Limpiar");
		limpiar.setActionCommand("LIMPIAR");
		limpiar.addActionListener(this);

		JPanel filtros = new JPanel(new FlowLayout(FlowLayout.LEFT));
		filtros.add(new JLabel("Equipo"));
		filtros.add(comboEquipo);
		filtros.add(new JLabel("Competencia"));
		filtros.add(comboCompetencia);
		filtros.add(new JLabel("Desde (AAAA-MM-DD)"));
		filtros.add(campoDesde);
		filtros.add(new JLabel("Hasta"));
		filtros.add(campoHasta);
		filtros.add(aplicar);
		filtros.add(limpiar);
		add(filtros, BorderLayout.NORTH);

		// GRAFICAS
		JFreeChart pastel = ChartFactory.createPieChart("Resultados", datosResultados, true, true, false);

		@SuppressWarnings("unchecked")
		PiePlot<String> plot = (PiePlot<String>) pastel.getPlot();
		plot.setSectionPaint("Victorias", new Color(46, 160, 67));
		plot.setSectionPaint("Empates", new Color(150, 150, 150));
		plot.setSectionPaint("Derrotas", new Color(207, 34, 46));
		plot.setLabelGenerator(new StandardPieSectionLabelGenerator("{1} ({2})"));

		graficaJugadores = ChartFactory.createBarChart("Goles por jugador", "Jugador", "Goles", datosJugadores,
				PlotOrientation.VERTICAL, false, true, false);

		((NumberAxis) graficaJugadores.getCategoryPlot().getRangeAxis())
				.setStandardTickUnits(NumberAxis.createIntegerTickUnits());
		graficaJugadores.getCategoryPlot().getDomainAxis().setCategoryLabelPositions(CategoryLabelPositions.UP_45);

		JFreeChart tarjetas = ChartFactory.createBarChart("Tarjetas", "Tipo", "Cantidad", datosTarjetas,
				PlotOrientation.VERTICAL, false, true, false);

		((NumberAxis) tarjetas.getCategoryPlot().getRangeAxis())
				.setStandardTickUnits(NumberAxis.createIntegerTickUnits());

		// Línea: goles/puntos a favor y en contra del equipo, partido a partido
		graficaEvolucion = ChartFactory.createLineChart("Marcador por partido", "Partido (fecha)",
				"A favor / en contra", datosEvolucion, PlotOrientation.VERTICAL, true, true, false);

		CategoryPlot planoEvolucion = graficaEvolucion.getCategoryPlot();
		((NumberAxis) planoEvolucion.getRangeAxis()).setStandardTickUnits(NumberAxis.createIntegerTickUnits());
		planoEvolucion.getDomainAxis().setCategoryLabelPositions(CategoryLabelPositions.UP_45);

		LineAndShapeRenderer lineas = (LineAndShapeRenderer) planoEvolucion.getRenderer();
		lineas.setDefaultShapesVisible(true);
		lineas.setSeriesPaint(0, new Color(46, 160, 67));
		lineas.setSeriesPaint(1, new Color(207, 34, 46));

		JPanel graficas = new JPanel(new GridLayout(2, 2, 8, 8));
		graficas.add(new ChartPanel(pastel));
		graficas.add(new ChartPanel(graficaJugadores));
		graficas.add(new ChartPanel(tarjetas));
		graficas.add(new ChartPanel(graficaEvolucion));
		add(graficas, BorderLayout.CENTER);

		actualizar();
	}

	@Override
	public void actionPerformed(ActionEvent e) {
		if ("LIMPIAR".equals(e.getActionCommand())) {
			campoDesde.setText("");
			campoHasta.setText("");
			comboCompetencia.setSelectedIndex(0);
			actualizar();
			return;
		}

		actualizar();
	}

	private void actualizar() {

		int posEquipo = comboEquipo.getSelectedIndex();
		if (posEquipo == -1) {
			return;
		}
		Equipo equipo = equipos.get(posEquipo);

		int posCompetencia = comboCompetencia.getSelectedIndex();
		String idCompetencia = (posCompetencia <= 0) ? null : competencias.get(posCompetencia - 1).getId();

		LocalDate desde;
		LocalDate hasta;
		try {
			desde = leerFecha(campoDesde);
			hasta = leerFecha(campoHasta);
		} catch (DateTimeParseException ex) {
			JOptionPane.showMessageDialog(this, "Escribe las fechas como AAAA-MM-DD, por ejemplo 2026-12-01.",
					"Revisar fecha", JOptionPane.WARNING_MESSAGE);
			return;
		}

		try {
			int[] r = servicio.resultadosDe(equipo, idCompetencia, desde, hasta);

			datosResultados.clear();
			datosResultados.setValue("Victorias", r[0]);
			datosResultados.setValue("Empates", r[1]);
			datosResultados.setValue("Derrotas", r[2]);

			List<AcumuladoJugador> lista = servicio.acumuladoPorJugador(equipo, idCompetencia, desde, hasta);

			datosJugadores.clear();

			String etiqueta = etiquetaPrincipal(equipo);

			for (int i = 0; i < Math.min(10, lista.size()); i++) {
				AcumuladoJugador a = lista.get(i);

				datosJugadores.addValue(a.getA(), etiqueta, a.getNombre());
			}
			graficaJugadores.setTitle(etiqueta + " por jugador");
			graficaJugadores.getCategoryPlot().getRangeAxis().setLabel(etiqueta);

			int[] t = servicio.tarjetasDe(equipo, idCompetencia, desde, hasta);

			datosTarjetas.clear();
			datosTarjetas.addValue(t[0], "Tarjetas", "Amarillas");
			datosTarjetas.addValue(t[1], "Tarjetas", "Rojas");

			datosEvolucion.clear();

			List<Partido> jugados = servicio.partidosJugadosOrdenados(equipo, idCompetencia, desde, hasta);

			for (int i = 0; i < jugados.size(); i++) {
				Partido partido = jugados.get(i);
				int[] marcador = partido.marcadorDe(equipo);
				String partidoEtiqueta = (i + 1) + " (" + partido.getFecha().getMonthValue() + "-"
						+ partido.getFecha().getDayOfMonth() + ")";

				datosEvolucion.addValue(marcador[0], "A favor", partidoEtiqueta);
				datosEvolucion.addValue(marcador[1], "En contra", partidoEtiqueta);
			}

		} catch (ReglaDeNegocioException ex) {
			JOptionPane.showMessageDialog(this, ex.getMessage(), "Filtro inválido", JOptionPane.WARNING_MESSAGE);
		}
	}

	private LocalDate leerFecha(JTextField campo) {
		String texto = campo.getText().strip();
		return texto.isEmpty() ? null : LocalDate.parse(texto);
	}

	private String etiquetaPrincipal(Equipo equipo) {
		String deporte = equipo.getDeporte().getNombre();
		if (deporte.equalsIgnoreCase("FUTBOL")) {
			return "Goles";
		}
		if (deporte.equalsIgnoreCase("BASKET")) {
			return "Puntos";
		}
		return "Aces";
	}
}