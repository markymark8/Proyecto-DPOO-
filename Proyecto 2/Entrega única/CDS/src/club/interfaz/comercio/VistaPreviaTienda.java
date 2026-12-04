package club.interfaz.comercio;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;

import club.servicios.ClubSeneca;
import modelo.tienda.Articulo;

import java.time.LocalDate;
import club.modelo.usuarios.Socio;
import club.modelo.usuarios.Empleado;
import club.modelo.usuarios.Usuario;

import javax.swing.JTabbedPane;
import modelo.cafeteria.Snack;
import modelo.cafeteria.Bebida;
import club.persistencia.RepositorioVentas;
import club.modelo.usuarios.Administrador;
import club.modelo.usuarios.Turno;
import java.time.ZoneId;
import java.util.Date;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.nio.file.Path;
import club.persistencia.RepositorioMensualidades;

public class VistaPreviaTienda {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(VistaPreviaTienda::abrirVentana);
    }

    private static void abrirVentana() {
        ClubSeneca club = new ClubSeneca();

        Articulo raqueta = new Articulo(
            "Raqueta de tenis", "Tenis", 200000, 20
        );

        Articulo bolas = new Articulo(
            "Paquete de 3 bolas de pádel", "Pádel", 30000, 5
        );

        club.getServicioComercio().registrarArticulo(raqueta);
        club.getServicioComercio().registrarArticulo(bolas);

        Socio socio = new Socio(
        	    "jug01", "Socio de prueba", Usuario.hash("1234"),
        	    LocalDate.of(2004, 5, 10)
        	);
        	socio.setPuntosFidelidad(1000);
        	club.registrarUsuario(socio);
        	Path carpetaPrueba = Path.of("datos_prueba_ventas");
        	RepositorioMensualidades.cargar(carpetaPrueba, club);

        	Empleado empleado = new Empleado(
        	    "emp1", "Empleado de prueba", Usuario.hash("1234"), "CLUB-01"
        	);
        	club.registrarUsuario(empleado);
        	Administrador administrador = new Administrador(
        	        "admin", "Administrador de prueba", Usuario.hash("admin123")
        	);
        	club.registrarUsuario(administrador);

        	LocalDate diaDelTurno = LocalDate.now().plusDays(1);
        	Date fechaDelTurno = Date.from(
        	        diaDelTurno.atStartOfDay(ZoneId.systemDefault()).toInstant()
        	);
        	empleado.agregarTurno(new Turno(fechaDelTurno, "08:00", "16:00"));
        	RepositorioVentas.cargar(
        		    java.nio.file.Path.of("datos_prueba_ventas"), club
        		);
        	empleado.vincularSocio(socio);

        	PanelTienda panelTienda = new PanelTienda(club, socio);
        	Snack galleta = new Snack("Galleta", 5000, 20, "Gluten y leche");
        	Bebida cafe = new Bebida("Café", 3000, 15, "Caliente");

        	club.getServicioComercio().registrarProductoCafeteria(galleta);
        	club.getServicioComercio().registrarProductoCafeteria(cafe);

        	PanelCafeteria panelCafeteria = new PanelCafeteria(club, socio);

        	JTabbedPane pestanas = new JTabbedPane();
        	pestanas.addTab("Tienda", panelTienda);
        	pestanas.addTab("Cafetería", panelCafeteria);
        	PanelPuntos panelPuntos = new PanelPuntos(club, socio);
        	pestanas.addTab("Mis puntos", panelPuntos);
        	PanelCodigoDescuento panelCodigo = new PanelCodigoDescuento(socio);
        	pestanas.addTab("Mi código de descuento", panelCodigo);
        	

        	pestanas.addChangeListener(evento -> {
        	    if (pestanas.getSelectedComponent() == panelPuntos) {
        	        panelPuntos.actualizarSaldo();
        	    }
        	});

        	PanelComprasEmpleado vistaEmpleado = new PanelComprasEmpleado(club, empleado);
        	PanelSolicitudTurno panelTurno = new PanelSolicitudTurno(empleado, administrador);
        	vistaEmpleado.addTab("Solicitud de turno", panelTurno);

        	JFrame ventana = new JFrame("Club Deportivo Séneca - Empleado");
        	ventana.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        	ventana.setContentPane(vistaEmpleado);
        	ventana.setSize(720, 400);
        	ventana.setLocationRelativeTo(null);
        	ventana.addWindowListener(new WindowAdapter() {
        	    @Override
        	    public void windowClosing(WindowEvent evento) {
        	        RepositorioMensualidades.guardar(carpetaPrueba, club);
        	    }
        	});
        	ventana.setVisible(true);
        	PanelRevisionTurnos revisionTurnos = new PanelRevisionTurnos(club, administrador);

        	JTabbedPane perfilesPrueba = new JTabbedPane();
        	perfilesPrueba.addTab("Empleado", vistaEmpleado);
        	perfilesPrueba.addTab("Administrador - Turnos", revisionTurnos);
        	perfilesPrueba.addTab("Administrador - Mensualidades", new PanelMensualidades(club));
        	perfilesPrueba.addTab("Administrador - Ingresos", new PanelIngresos(club));

        	perfilesPrueba.addChangeListener(evento -> {
        	    if (perfilesPrueba.getSelectedComponent() == revisionTurnos) {
        	        revisionTurnos.actualizarSolicitudes();
        	    }
        	});

        	ventana.setTitle("Club Deportivo Séneca - Vista previa");
        	ventana.setContentPane(perfilesPrueba);
    }
}