package club.gui.conjunto;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

import club.modelo.conjunto.PartidoCompetencia;
import club.modelo.usuarios.Socio;
import club.servicios.ClubSeneca;
import club.servicios.ReglaDeNegocioException;
import club.servicios.ServicioCompetencias;
import club.servicios.ServicioPartidos;

public class DialogoResultadoCompetencia extends JDialog implements ActionListener {

	private static final long serialVersionUID = 1L;

	private final ServicioPartidos servicioPartidos;
	private final ServicioCompetencias servicioCompetencias;
	private final PartidoCompetencia partido;
	private final boolean usaTarjetas;
	private final JTextField campoClub = new JTextField(3);
	private final JTextField campoRival = new JTextField(3);
	private final List<Socio> jugadoresFila = new ArrayList<>();
	private DefaultTableModel modelo;
	private JTable tabla;

	// Si algo falla después de haber registrado estadísticas, el diálogo se cierra
	private boolean huboEscrituras = false;

	public DialogoResultadoCompetencia(Window dueno, ClubSeneca club, PartidoCompetencia partido) {

		super(dueno, "Registrar resultado", ModalityType.APPLICATION_MODAL);

		this.servicioPartidos = club.getServicioPartidos();
		this.servicioCompetencias = club.getServicioCompetencias();
		this.partido = partido;
		this.usaTarjetas = partido.getDeporte().usaTarjetas();

		setLayout(new BorderLayout());

		// marcadores: primero el club, luego el rival
		JPanel norte = new JPanel(new FlowLayout());
		norte.add(new JLabel(partido.getEquipoClub().getNombre()));
		norte.add(campoClub);
		norte.add(new JLabel("-"));
		norte.add(campoRival);
		norte.add(new JLabel(partido.getRival().getNombre()));
		add(norte, BorderLayout.NORTH);

		construirTabla();
		add(new JScrollPane(tabla), BorderLayout.CENTER);

		JPanel sur = new JPanel(new FlowLayout());

		JButton cancelar = new JButton("Cancelar");
		cancelar.setActionCommand("CANCELAR");
		cancelar.addActionListener(this);

		JButton guardar = new JButton("Guardar");
		guardar.setActionCommand("GUARDAR");
		guardar.addActionListener(this);

		sur.add(cancelar);
		sur.add(guardar);
		add(sur, BorderLayout.SOUTH);

		setDefaultCloseOperation(DISPOSE_ON_CLOSE);
		setSize(800, 500);
		setLocationRelativeTo(dueno);
	}

	private void construirTabla() {

		String[] etiquetas = etiquetas(partido.getDeporte().getNombre());

		final String[] columnas;
		final Class<?>[] tipos;

		if (usaTarjetas) {
			columnas = new String[] { "Jugador", "Jugó", etiquetas[0], etiquetas[1], "Amarillas", "Roja" };
			tipos = new Class<?>[] { String.class, Boolean.class, Integer.class, Integer.class, Integer.class,
					Boolean.class };
		} else {
			columnas = new String[] { "Jugador", "Jugó", etiquetas[0], etiquetas[1] };
			tipos = new Class<?>[] { String.class, Boolean.class, Integer.class, Integer.class };
		}

		modelo = new DefaultTableModel(columnas, 0) {

			private static final long serialVersionUID = 1L;

			@Override
			public boolean isCellEditable(int fila, int columna) {
				return columna > 0;
			}

			@Override
			public Class<?> getColumnClass(int columna) {
				return tipos[columna];
			}
		};

		tabla = new JTable(modelo);
		tabla.getColumnModel().getColumn(0).setPreferredWidth(300);

		for (Socio socio : partido.getInscripcion().getNomina()) {

			jugadoresFila.add(socio);

			boolean suspendido = servicioPartidos.estaSuspendidoEnCompetencia(partido, socio);
			String nombre = socio.getNombre();

			if (suspendido) {
				nombre = nombre + " (suspendido)";
			}

			if (usaTarjetas) {
				modelo.addRow(new Object[] { nombre, !suspendido, 0, 0, 0, false });
			} else {
				modelo.addRow(new Object[] { nombre, true, 0, 0 });
			}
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

	@Override
	public void actionPerformed(ActionEvent e) {

		if ("CANCELAR".equals(e.getActionCommand())) {
			dispose();
			return;
		}

		try {
			guardar();
		} catch (ReglaDeNegocioException ex) {
			JOptionPane.showMessageDialog(this, ex.getMessage(), "Error de negocio", JOptionPane.ERROR_MESSAGE);

			if (huboEscrituras) {
				dispose();
			}
		}
	}

	private void guardar() {

		if (tabla.isEditing()) {
			if (!tabla.getCellEditor().stopCellEditing()) {
				return;
			}
		}

		int marcadorClub;
		int marcadorRival;

		try {
			marcadorClub = Integer.parseInt(campoClub.getText().strip());
			marcadorRival = Integer.parseInt(campoRival.getText().strip());

		} catch (NumberFormatException ex) {
			JOptionPane.showMessageDialog(this, "Los marcadores deben ser números enteros.", "Datos inválidos",
					JOptionPane.ERROR_MESSAGE);
			return;
		}

		if (marcadorClub < 0 || marcadorRival < 0) {
			JOptionPane.showMessageDialog(this, "Los marcadores no pueden ser negativos.", "Datos inválidos",
					JOptionPane.ERROR_MESSAGE);
			return;
		}

		if (!partido.getDeporte().validaMarcador(marcadorClub, marcadorRival)) {
			JOptionPane.showMessageDialog(this, "El marcador no es válido para este deporte.", "Datos inválidos",
					JOptionPane.ERROR_MESSAGE);
			return;
		}
		
		servicioCompetencias.validarResultado(partido, marcadorClub, marcadorRival);

		List<Socio> jugadoresQueJugaron = new ArrayList<>();
		List<Integer> valoresA = new ArrayList<>();
		List<Integer> valoresB = new ArrayList<>();
		List<Integer> amarillas = new ArrayList<>();
		List<Boolean> rojas = new ArrayList<>();

		for (int fila = 0; fila < modelo.getRowCount(); fila++) {

			boolean jugo = (Boolean) modelo.getValueAt(fila, 1);

			if (!jugo) {
				continue;
			}

			Socio socio = jugadoresFila.get(fila);

			if (servicioPartidos.estaSuspendidoEnCompetencia(partido, socio)) {
				JOptionPane
						.showMessageDialog(this,
								socio.getNombre() + " está suspendido por tarjetas y no puede jugar este partido. "
										+ "Desmarque la casilla \"Jugó\".",
								"Jugador suspendido", JOptionPane.ERROR_MESSAGE);
				return;
			}

			int valorA;
			int valorB;
			int amarillasJugador = 0;
			boolean rojaJugador = false;

			try {
				valorA = Integer.parseInt(modelo.getValueAt(fila, 2).toString());
				valorB = Integer.parseInt(modelo.getValueAt(fila, 3).toString());

				if (usaTarjetas) {
					amarillasJugador = Integer.parseInt(modelo.getValueAt(fila, 4).toString());
					rojaJugador = Boolean.TRUE.equals(modelo.getValueAt(fila, 5));
				}

			} catch (NumberFormatException ex) {
				JOptionPane.showMessageDialog(this, "Las estadísticas de los jugadores deben ser números enteros.",
						"Datos inválidos", JOptionPane.ERROR_MESSAGE);
				return;
			}

			if (valorA < 0 || valorB < 0) {
				JOptionPane.showMessageDialog(this, "Las estadísticas de los jugadores no pueden ser negativas.",
						"Datos inválidos", JOptionPane.ERROR_MESSAGE);
				return;
			}

			if (amarillasJugador < 0 || amarillasJugador > 2) {
				JOptionPane.showMessageDialog(this, "Las amarillas por jugador deben estar entre 0 y 2.",
						"Datos inválidos", JOptionPane.ERROR_MESSAGE);
				return;
			}

			jugadoresQueJugaron.add(socio);
			valoresA.add(valorA);
			valoresB.add(valorB);
			amarillas.add(amarillasJugador);
			rojas.add(rojaJugador);
		}

		String deporte = partido.getDeporte().getNombre();

		huboEscrituras = true;

		for (int i = 0; i < jugadoresQueJugaron.size(); i++) {

			Socio socio = jugadoresQueJugaron.get(i);
			int a = valoresA.get(i);
			int b = valoresB.get(i);

			if (usaTarjetas) {
				servicioPartidos.registrarEstadisticaFutbolCompetencia(partido, socio, a, b, amarillas.get(i),
						rojas.get(i));

			} else if (deporte.equalsIgnoreCase("BASKET")) {
				servicioPartidos.registrarEstadisticaBasket(partido, socio, a, b);

			} else if (deporte.equalsIgnoreCase("VOLEIBOL")) {
				servicioPartidos.registrarEstadisticaVoleibol(partido, socio, a, b);
			}
		}

		servicioCompetencias.registrarResultado(partido, marcadorClub, marcadorRival);

		JOptionPane.showMessageDialog(this, "El resultado y las estadísticas se registraron correctamente.",
				"Registro exitoso", JOptionPane.INFORMATION_MESSAGE);

		dispose();
	}

}