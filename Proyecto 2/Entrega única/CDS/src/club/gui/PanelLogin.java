package club.gui;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

import club.modelo.usuarios.Usuario;
import club.servicios.ClubSeneca;

public class PanelLogin extends JPanel implements ActionListener {

    private final ClubSeneca club;
    private final VentanaPrincipal ventana;

    private JTextField campoUsuario;
    private JPasswordField campoContrasena;
    private JButton botonIngresar;

    public PanelLogin(ClubSeneca club, VentanaPrincipal ventana) {

        this.club = club;
        this.ventana = ventana;

        setLayout(new BorderLayout());

        construirInterfaz();
    }

    private void construirInterfaz() {

        JLabel titulo = new JLabel("CLUB DEPORTIVO SÉNECA",
                JLabel.CENTER);
        JPanel panelFormulario = new JPanel(new GridLayout(2, 2, 10, 15));

        panelFormulario.setBorder(
                BorderFactory.createEmptyBorder(20, 150, 20, 150));
        
		JLabel etiquetaUsuario = new JLabel("Usuario:");
		campoUsuario = new JTextField();

		JLabel etiquetaContrasena = new JLabel("Contraseña:");
		campoContrasena = new JPasswordField();

		panelFormulario.add(etiquetaUsuario);
		panelFormulario.add(campoUsuario);

		panelFormulario.add(etiquetaContrasena);
		panelFormulario.add(campoContrasena);

		botonIngresar = new JButton("INGRESAR");
		botonIngresar.addActionListener(this);

		campoContrasena.addActionListener(this);

		JPanel panelBoton = new JPanel();
		panelBoton.add(botonIngresar);

		add(titulo, BorderLayout.NORTH);
		add(panelFormulario, BorderLayout.CENTER);
		add(panelBoton, BorderLayout.SOUTH);
	}

	@Override
	public void actionPerformed(ActionEvent e) {

		String login = campoUsuario.getText().trim();

		String contrasena = new String(campoContrasena.getPassword());

		if (login.isEmpty() || contrasena.isEmpty()) {

			JOptionPane.showMessageDialog(this, "Debes ingresar tu usuario y contraseña.", "Campos incompletos",
					JOptionPane.WARNING_MESSAGE);

			return;
		}

		Usuario usuario = club.buscarUsuario(login);

		if (usuario == null || !usuario.verificarContrasena(contrasena)) {

			JOptionPane.showMessageDialog(this, "Usuario o contraseña incorrectos.", "Error de autenticación",
					JOptionPane.ERROR_MESSAGE);

			campoContrasena.setText("");
			return;
		}

		campoContrasena.setText("");

		ventana.iniciarSesion(usuario);
	}

	public void limpiar() {
		campoUsuario.setText("");
		campoContrasena.setText("");
		campoUsuario.requestFocusInWindow();
	}
}