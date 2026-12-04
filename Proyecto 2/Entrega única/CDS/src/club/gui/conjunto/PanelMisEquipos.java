package club.gui.conjunto;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.util.List;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import club.modelo.conjunto.Equipo;
import club.modelo.conjunto.IntegranteEquipo;
import club.modelo.conjunto.Posicion;
import club.modelo.usuarios.Socio;
import club.servicios.ClubSeneca;
import club.servicios.ServicioConjunto;

public class PanelMisEquipos extends JPanel {

	private final ServicioConjunto servicio;
	private final Socio socio;

	private final DefaultTableModel modeloEquipos = modeloNoEditable("Nombre", "Deporte", "Categoría", "Estado",
			"Mi posición");

	private final DefaultTableModel modeloCompaneros = modeloNoEditable("Jugador", "Posición");

	private final JTable tablaEquipos = new JTable(modeloEquipos);
	private final JTable tablaCompaneros = new JTable(modeloCompaneros);

	private List<Equipo> misEquipos;

	public PanelMisEquipos(ClubSeneca club, Socio socio) {

		this.servicio = club.getServicioConjunto();
		this.socio = socio;

		setLayout(new BorderLayout());

		construirTablas();

		tablaEquipos.addMouseListener(new MouseListener() {

			@Override
			public void mouseClicked(MouseEvent e) {
				mostrarCompaneros();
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

		// TABLA EQUIPOS
		JPanel panelEquipos = new JPanel(new BorderLayout());

		panelEquipos.add(new JLabel("Mis equipos"), BorderLayout.NORTH);

		panelEquipos.add(new JScrollPane(tablaEquipos), BorderLayout.CENTER);

		// TABLA COMPAÑEROS
		JPanel panelCompaneros = new JPanel(new BorderLayout());

		panelCompaneros.add(new JLabel("Compañeros del equipo seleccionado"), BorderLayout.NORTH);

		panelCompaneros.add(new JScrollPane(tablaCompaneros), BorderLayout.CENTER);

		panelTablas.add(panelEquipos);
		panelTablas.add(panelCompaneros);

		add(panelTablas, BorderLayout.CENTER);
	}

	private void cargar() {

		misEquipos = servicio.getEquiposDe(socio);

		modeloEquipos.setRowCount(0);

		for (Equipo e : misEquipos) {

			modeloEquipos.addRow(new Object[] { e.getNombre(), e.getDeporte().getNombre(), e.getCategoria(), "Activo",
					miPosicion(e) });
		}

		modeloCompaneros.setRowCount(0);
	}

	private Posicion miPosicion(Equipo equipo) {

		for (IntegranteEquipo i : equipo.getIntegrantesActivos()) {

			if (i.getSocio().getLogin().equals(socio.getLogin())) {
				return i.getPosicion();
			}
		}

		return null;
	}

	private void mostrarCompaneros() {

		int fila = tablaEquipos.getSelectedRow();

		modeloCompaneros.setRowCount(0);

		if (fila == -1) {
			return;
		}

		fila = tablaEquipos.convertRowIndexToModel(fila);

		Equipo equipo = misEquipos.get(fila);

		for (IntegranteEquipo i : equipo.getIntegrantesActivos()) {

			if (!i.getSocio().getLogin().equals(socio.getLogin())) {

				modeloCompaneros.addRow(new Object[] { i.getSocio().getLogin(), i.getPosicion() });
			}
		}
	}
}
