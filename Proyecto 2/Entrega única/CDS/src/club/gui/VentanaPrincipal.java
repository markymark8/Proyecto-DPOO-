package club.gui;

import java.awt.CardLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.nio.file.Path;

import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JPanel;

import club.consola.ArranqueClub;
import club.modelo.usuarios.Usuario;
import club.servicios.ClubSeneca;
import club.servicios.ReglaDeNegocioException;
import club.modelo.usuarios.Administrador;
import club.modelo.usuarios.Socio;
import club.modelo.usuarios.Empleado;
import club.modelo.usuarios.Entrenador;
import java.nio.file.Files;
import club.persistencia.RepositorioUsuarios;


public class VentanaPrincipal extends JFrame {

	private static final Path DATOS = Path.of("datos");
	private static final String LOGIN = "LOGIN";
	private static final String MENU = "MENU";

	private final ClubSeneca club;
	private final CardLayout cartas = new CardLayout();
	private final JPanel contenedor = new JPanel(cartas);
	private Usuario usuarioActual;
	private JPanel pantallaDinamica;

	public VentanaPrincipal() {
		super("Club Deportivo Séneca");
		club = new ClubSeneca();

		boolean primerInicio = Files.notExists(DATOS.resolve("usuarios.csv"));

		if (primerInicio) {
		    ArranqueClub.registrarUsuarios(club);
		}

		club.cargar(DATOS);

		if (primerInicio) {
		    RepositorioUsuarios.guardar(DATOS, club);
		}

		setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
		addWindowListener(new WindowAdapter() {
			@Override
			public void windowClosing(WindowEvent e) {
				club.guardar(DATOS);
				dispose();
				System.exit(0);
			}
		});

		setContentPane(contenedor);
		setSize(1000, 650);
		setLocationRelativeTo(null);

		contenedor.add(new PanelLogin(club, this), LOGIN);

		mostrarLogin();
	}

	public ClubSeneca getClub() {
		return club;
	}

	public Usuario getUsuarioActual() {
		return usuarioActual;
	}

	public void iniciarSesion(Usuario usuario) {
		this.usuarioActual = usuario;
		mostrarMenu();
	}

	public void cerrarSesion() {
		this.usuarioActual = null;
		mostrarLogin();
	}

	public void mostrarLogin() {
		cartas.show(contenedor, LOGIN);
	}
	
	private void mostrar(String nombre, JPanel panel) {

	    if (pantallaDinamica != null) {
	        contenedor.remove(pantallaDinamica);
	    }

	    pantallaDinamica = panel;

	    contenedor.add(panel, nombre);

	    cartas.show(contenedor, nombre);

	    contenedor.revalidate();
	    contenedor.repaint();
	}

	public void mostrarMenu() {

	    mostrar(MENU, new PanelMenu(club, usuarioActual, this));

	}

	public void mostrarModulo(String nombre, PanelModulo panel) {

	    mostrar(nombre, panel);

	}

	public static void main(String[] args) {
	    javax.swing.SwingUtilities.invokeLater(() -> {
	        try {
	            VentanaPrincipal ventana = new VentanaPrincipal();
	            ventana.setVisible(true);
	        } catch (RuntimeException e) {
	            JOptionPane.showMessageDialog(
	                    null,
	                    "No se pudo iniciar el club: " + e.getMessage(),
	                    "Error al cargar los datos",
	                    JOptionPane.ERROR_MESSAGE
	            );
	        }
	    });
	}
}