package club.gui.conjunto;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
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
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import club.modelo.conjunto.Equipo;
import club.modelo.conjunto.Partido;
import club.modelo.conjunto.PartidoInterno;
import club.modelo.usuarios.Socio;
import club.servicios.ClubSeneca;
import club.servicios.ReglaDeNegocioException;
import club.servicios.ServicioPartidos;

public class PanelPartidos extends JPanel implements ActionListener {

	private final ClubSeneca club;
	private final ServicioPartidos servicio;

	private final JComboBox<String> filtroTipo = new JComboBox<>(
			new String[] { "Todos", "Interno", "Competencia", "Externo" });

	private final JComboBox<String> filtroEquipo = new JComboBox<>();

	private final DefaultTableModel modelo = modeloNoEditable("Fecha", "Tipo", "Local", "Visitante", "Marcador",
			"Estado");

	private final JTable tabla = new JTable(modelo);

	private final List<Partido> visibles = new ArrayList<>();

	public PanelPartidos(ClubSeneca club) {

		this.club = club;
		this.servicio = club.getServicioPartidos();

		setLayout(new BorderLayout());

		construirFiltros();
		construirTabla();
		construirBotones();

		filtroTipo.setActionCommand("FILTRO");
		filtroEquipo.setActionCommand("FILTRO");

		filtroTipo.addActionListener(this);
		filtroEquipo.addActionListener(this);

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

	private void construirFiltros() {

		JPanel panelFiltros = new JPanel(new FlowLayout());

		panelFiltros.add(new JLabel("Tipo:"));
		panelFiltros.add(filtroTipo);

		panelFiltros.add(new JLabel("Equipo:"));

		filtroEquipo.addItem("Todos");

		for (Equipo equipo : club.getServicioConjunto().getEquipos()) {
			filtroEquipo.addItem(equipo.getNombre());
		}

		panelFiltros.add(filtroEquipo);

		add(panelFiltros, BorderLayout.NORTH);
	}

	private void construirTabla() {

		add(new JScrollPane(tabla), BorderLayout.CENTER);
	}

	private void construirBotones() {

		JPanel panelBotones = new JPanel(new FlowLayout());

		agregarBoton(panelBotones, "Programar partido", "PROGRAMAR");
		agregarBoton(panelBotones, "Registrar resultado", "RESULTADO");

		add(panelBotones, BorderLayout.SOUTH);
	}

	private void agregarBoton(JPanel panel, String texto, String comando) {

		JButton boton = new JButton(texto);
		boton.setActionCommand(comando);
		boton.addActionListener(this);

		panel.add(boton);
	}

	private void refrescar() {

		visibles.clear();
		modelo.setRowCount(0);

		String tipoSeleccionado = (String) filtroTipo.getSelectedItem();
		String equipoSeleccionado = (String) filtroEquipo.getSelectedItem();

		for (Partido partido : servicio.getPartidos()) {

			// Filtro por tipo
			if (!"Todos".equals(tipoSeleccionado) && !partido.getTipo().equals(tipoSeleccionado)) {
				continue;
			}

			// Filtro por equipo
			if (!"Todos".equals(equipoSeleccionado) && !partido.getNombreLocal().equals(equipoSeleccionado)
					&& !partido.getNombreVisitante().equals(equipoSeleccionado)) {
				continue;
			}

			visibles.add(partido);

			String marcador = "-";

			if (partido.estaJugado()) {
				marcador = partido.getMarcadorLocal() + " - " + partido.getMarcadorVisitante();
			}

			modelo.addRow(new Object[] { partido.getFecha(), partido.getTipo(), partido.getNombreLocal(),
					partido.getNombreVisitante(), marcador, partido.getEstado() });
		}
	}

	private Partido partidoSeleccionado() {

		int fila = tabla.getSelectedRow();

		if (fila == -1) {
			return null;
		}

		fila = tabla.convertRowIndexToModel(fila);

		return visibles.get(fila);
	}

	@Override
	public void actionPerformed(ActionEvent e) {

	    String comando = e.getActionCommand();

	    try {

	        if ("PROGRAMAR".equals(comando)) {
	            programarInterno();
	            refrescar();

	        } else if ("RESULTADO".equals(comando)) {
	            registrarResultado();
	            refrescar();

	        } else if ("FILTRO".equals(comando)) {
	            refrescar();
	        }

	    } catch (ReglaDeNegocioException ex) {

	        JOptionPane.showMessageDialog(
	                this,
	                ex.getMessage(),
	                "Error de negocio",
	                JOptionPane.ERROR_MESSAGE
	        );
	    }
	}

	private void programarInterno() {

		List<Equipo> equiposActivos = new ArrayList<>();

		for (Equipo equipo : club.getServicioConjunto().getEquipos()) {
			if (equipo.isActivo()) {
				equiposActivos.add(equipo);
			}
		}

		if (equiposActivos.size() < 2) {
			JOptionPane.showMessageDialog(this, "Se necesitan al menos dos equipos activos.", "Error",
					JOptionPane.ERROR_MESSAGE);
			return;
		}

		String[] opciones = new String[equiposActivos.size()];

		for (int i = 0; i < equiposActivos.size(); i++) {
			Equipo equipo = equiposActivos.get(i);
			opciones[i] = equipo.getId() + " - " + equipo.getNombre();
		}

		String localSeleccionado = (String) JOptionPane.showInputDialog(this, "Seleccione el equipo local:",
				"Programar partido", JOptionPane.QUESTION_MESSAGE, null, opciones, opciones[0]);

		if (localSeleccionado == null) {
			return;
		}

		String visitanteSeleccionado = (String) JOptionPane.showInputDialog(this, "Seleccione el equipo visitante:",
				"Programar partido", JOptionPane.QUESTION_MESSAGE, null, opciones, opciones[0]);

		if (visitanteSeleccionado == null) {
			return;
		}

		Equipo local = buscarEquipo(equiposActivos, localSeleccionado);
		Equipo visitante = buscarEquipo(equiposActivos, visitanteSeleccionado);

		if (local == null || visitante == null) {
			return;
		}
		
		if (local == visitante) {
		    throw new ReglaDeNegocioException(
		        "El equipo local y el visitante deben ser distintos"
		    );
		}

		String fechaTexto = JOptionPane.showInputDialog(this, "Ingrese la fecha (yyyy-MM-dd):", "Programar partido",
				JOptionPane.QUESTION_MESSAGE);

		if (fechaTexto == null) {
			return;
		}

		try {

			LocalDate fecha = LocalDate.parse(fechaTexto);

			servicio.programarPartidoInterno(local, visitante, fecha);

			JOptionPane.showMessageDialog(this, "Partido programado correctamente.");

		} catch (DateTimeParseException ex) {

			JOptionPane.showMessageDialog(this, "La fecha debe tener el formato yyyy-MM-dd.", "Fecha inválida",
					JOptionPane.ERROR_MESSAGE);
		}
	}

	private Equipo buscarEquipo(List<Equipo> equipos, String seleccion) {

		for (Equipo equipo : equipos) {

			String opcion = equipo.getId() + " - " + equipo.getNombre();

			if (opcion.equals(seleccion)) {
				return equipo;
			}
		}

		return null;
	}

	private void registrarResultado() {

		Partido partido = partidoSeleccionado();

		if (partido == null) {
			JOptionPane.showMessageDialog(this, "Seleccione un partido de la tabla.");
			return;
		}

		if (!(partido instanceof PartidoInterno)) {
			JOptionPane.showMessageDialog(this, "Solo se pueden registrar resultados de partidos internos.",
					"Operación no permitida", JOptionPane.ERROR_MESSAGE);
			return;
		}

		if (partido.estaJugado()) {
			JOptionPane.showMessageDialog(this, "Este partido ya tiene un resultado registrado.");
			return;
		}

		String marcadorLocalTexto = JOptionPane.showInputDialog(this, "Marcador de " + partido.getNombreLocal() + ":");

		if (marcadorLocalTexto == null) {
			return;
		}

		String marcadorVisitanteTexto = JOptionPane.showInputDialog(this,
				"Marcador de " + partido.getNombreVisitante() + ":");

		if (marcadorVisitanteTexto == null) {
			return;
		}

		try {

			int marcadorLocal = Integer.parseInt(marcadorLocalTexto);
			int marcadorVisitante = Integer.parseInt(marcadorVisitanteTexto);

			servicio.registrarResultado((PartidoInterno) partido, marcadorLocal, marcadorVisitante);

			JOptionPane.showMessageDialog(this, "Resultado registrado correctamente.");

		} catch (NumberFormatException ex) {

			JOptionPane.showMessageDialog(this, "Los marcadores deben ser números enteros.", "Datos inválidos",
					JOptionPane.ERROR_MESSAGE);
		}
	}
}