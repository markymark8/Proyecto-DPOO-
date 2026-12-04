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

import club.modelo.conjunto.Equipo;
import club.modelo.conjunto.IntegranteEquipo;
import club.modelo.conjunto.PartidoInterno;
import club.modelo.conjunto.TipoTarjeta;
import club.modelo.usuarios.Socio;
import club.servicios.ReglaDeNegocioException;
import club.servicios.ServicioPartidos;

public class DialogoResultadoInterno extends JDialog implements ActionListener {

	private final ServicioPartidos servicio;
	private final PartidoInterno partido;
	private final JTextField campoLocal = new JTextField(3);
	private final JTextField campoVisitante = new JTextField(3);
	private final List<Socio> jugadoresFila = new ArrayList<>();
	private DefaultTableModel modelo;
	private JTable tabla;
	private boolean huboEscrituras = false;

	public DialogoResultadoInterno(Window dueno, ServicioPartidos servicio, PartidoInterno partido) {

		super(dueno, "Registrar resultado", ModalityType.APPLICATION_MODAL);

		this.servicio = servicio;
		this.partido = partido;

		setLayout(new BorderLayout());

		JPanel norte = new JPanel(new FlowLayout());

		norte.add(new JLabel(partido.getNombreLocal()));
		norte.add(campoLocal);
		norte.add(new JLabel("-"));
		norte.add(campoVisitante);
		norte.add(new JLabel(partido.getNombreVisitante()));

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
		setSize(600, 450);
		setLocationRelativeTo(dueno);
	}

	private void construirTabla() {

		String deporte = partido.getDeporte().getNombre();

		final String[] columnas;
		final Class<?>[] tipos;

		if (deporte.equalsIgnoreCase("FUTBOL")) {

			columnas = new String[] { "Jugador", "Goles", "Asistencias", "Amarillas", "Roja" };

			tipos = new Class<?>[] { String.class, Integer.class, Integer.class, Integer.class, Boolean.class };

		} else if (deporte.equalsIgnoreCase("BASKET")) {

			columnas = new String[] { "Jugador", "Puntos", "Rebotes" };

			tipos = new Class<?>[] { String.class, Integer.class, Integer.class };

		} else {

			columnas = new String[] { "Jugador", "Aces", "Bloqueos" };

			tipos = new Class<?>[] { String.class, Integer.class, Integer.class };
		}

		modelo = new DefaultTableModel(columnas, 0) {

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

		cargarJugadores(partido.getLocal());
		cargarJugadores(partido.getVisitante());
	}

	private void cargarJugadores(Equipo equipo) {

		for (IntegranteEquipo integrante : equipo.getHabilitadosInterno()) {

			Socio socio = integrante.getSocio();
			jugadoresFila.add(socio);

			String deporte = partido.getDeporte().getNombre();

			if (deporte.equalsIgnoreCase("FUTBOL")) {

				modelo.addRow(new Object[] { socio.getNombre() + " (" + equipo.getNombre() + ")", 0, 0, 0, false });

			} else if (deporte.equalsIgnoreCase("BASKET")) {

				modelo.addRow(new Object[] {socio.getNombre() + " (" + equipo.getNombre() + ")", 0, 0 });

			} else {

				modelo.addRow(new Object[] {socio.getNombre() + " (" + equipo.getNombre() + ")", 0, 0 });
			}
		}
	}

	@Override
	public void actionPerformed(ActionEvent e) {

		String comando = e.getActionCommand();

		if ("CANCELAR".equals(comando)) {
			dispose();
			return;
		}

		if ("GUARDAR".equals(comando)) {

			try {
				guardar();

			} catch (ReglaDeNegocioException ex) {

				String extra = "";

				if (huboEscrituras) {
					extra = "\nAlgunos datos pudieron quedar guardados; " + "revisa el partido antes de reintentar.";
				}

				JOptionPane.showMessageDialog(this, ex.getMessage() + extra, "Error de negocio",
						JOptionPane.ERROR_MESSAGE);

				if (huboEscrituras) {
					dispose();
				}
			}
		}
	}

	private void guardar() {

		if (tabla.isEditing()) {
			if (!tabla.getCellEditor().stopCellEditing()) {
				return;
			}
		}

		int marcadorLocal;
		int marcadorVisitante;

		try {

			marcadorLocal = Integer.parseInt(campoLocal.getText());
			marcadorVisitante = Integer.parseInt(campoVisitante.getText());

			if (marcadorLocal < 0 || marcadorVisitante < 0) {
				throw new NumberFormatException();
			}

		} catch (NumberFormatException ex) {

			JOptionPane.showMessageDialog(this, "Los marcadores deben ser enteros mayores o iguales a cero.",
					"Datos inválidos", JOptionPane.ERROR_MESSAGE);
			return;
		}

		List<Integer> dato1 = new ArrayList<>();
		List<Integer> dato2 = new ArrayList<>();
		List<Integer> amarillas = new ArrayList<>();
		List<Boolean> rojas = new ArrayList<>();

		String deporte = partido.getDeporte().getNombre();

		try {

			for (int fila = 0; fila < modelo.getRowCount(); fila++) {

				int valor1 = Integer.parseInt(String.valueOf(modelo.getValueAt(fila, 1)));

				int valor2 = Integer.parseInt(String.valueOf(modelo.getValueAt(fila, 2)));

				if (valor1 < 0 || valor2 < 0) {
					throw new NumberFormatException();
				}

				dato1.add(valor1);
				dato2.add(valor2);

				if (deporte.equalsIgnoreCase("FUTBOL")) {

					int tarjetas = Integer.parseInt(String.valueOf(modelo.getValueAt(fila, 3)));

					boolean roja = Boolean.TRUE.equals(modelo.getValueAt(fila, 4));

					if (tarjetas < 0 || tarjetas > 2) {
						JOptionPane.showMessageDialog(this, "Las amarillas por jugador deben estar entre 0 y 2.");
						return;
					}

					amarillas.add(tarjetas);
					rojas.add(roja);
				}
			}

		} catch (NumberFormatException ex) {

			JOptionPane.showMessageDialog(this, "Las estadísticas deben ser números enteros mayores o iguales a cero.",
					"Datos inválidos", JOptionPane.ERROR_MESSAGE);
			return;
		}

		// TARJETAS ANTES DE ESTADISTICAS
		
		huboEscrituras = true;
		
		if (deporte.equalsIgnoreCase("FUTBOL")) {

			for (int fila = 0; fila < jugadoresFila.size(); fila++) {

				Socio socio = jugadoresFila.get(fila);
				int cantidadAmarillas = amarillas.get(fila);
				boolean roja = rojas.get(fila);

				for (int i = 0; i < cantidadAmarillas; i++) {
					servicio.registrarTarjeta(partido, socio, TipoTarjeta.AMARILLA);
				}

				// DOS AMARILLAS = ROJA
				if (roja && cantidadAmarillas < 2) {
					servicio.registrarTarjeta(partido, socio, TipoTarjeta.ROJA);
				}
			}
		}

		// REGISTRO ESTADISTICAS
		for (int fila = 0; fila < jugadoresFila.size(); fila++) {

			Socio socio = jugadoresFila.get(fila);

			if (deporte.equalsIgnoreCase("FUTBOL")) {

				servicio.registrarEstadisticaFutbol(partido, socio, dato1.get(fila), dato2.get(fila));

			} else if (deporte.equalsIgnoreCase("BASKET")) {

				servicio.registrarEstadisticaBasket(partido, socio, dato1.get(fila), dato2.get(fila));

			} else {

				servicio.registrarEstadisticaVoleibol(partido, socio, dato1.get(fila), dato2.get(fila));
			}
		}

		// CERRAR PARTIDO
		servicio.registrarResultado(partido, marcadorLocal, marcadorVisitante);

		JOptionPane.showMessageDialog(this, "Resultado y estadísticas registrados correctamente.");

		dispose();
	}
}