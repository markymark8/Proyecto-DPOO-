package club.servicios;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

import club.persistencia.RepositorioTurnos;

import club.modelo.usuarios.Socio;
import club.modelo.usuarios.Usuario;
import club.servicios.ReglaDeNegocioException;
import club.persistencia.RepositorioCompetencias;
import club.persistencia.RepositorioConjunto;
import club.persistencia.RepositorioPartidos;
import club.persistencia.RepositorioEstadisticas;
import club.persistencia.RepositorioComercio;
import club.persistencia.RepositorioTorneos;
import java.util.ArrayList;
import club.modelo.usuarios.Empleado;
import club.persistencia.RepositorioIndividual;
import club.persistencia.RepositorioUsuarios;
import club.persistencia.RepositorioVentas;
import club.persistencia.RepositorioMensualidades;
import club.persistencia.RepositorioCambiosTurno;
import club.persistencia.RepositorioSugerencias;

public class ClubSeneca {

	private final ServicioUsuarios servicioUsuarios;

	private final ServicioConjunto servicioConjunto;
	private final ServicioPartidos servicioPartidos;
	private final ServicioCompetencias servicioCompetencias;
	private final ServicioComercio servicioComercio;
	private final ServicioIndividual servicioIndividual;
	private final ServicioTorneos servicioTorneos;
	private final ServicioInscripcion servicioInscripcion;
	private final ServicioEstadisticas servicioEstadisticas;

	public ClubSeneca() {
		this.servicioUsuarios = new ServicioUsuarios();

		this.servicioConjunto = new ServicioConjunto();
		this.servicioPartidos = new ServicioPartidos();
		this.servicioEstadisticas = new ServicioEstadisticas(servicioPartidos);
		this.servicioCompetencias = new ServicioCompetencias(servicioPartidos);
		this.servicioComercio = new ServicioComercio();
		this.servicioIndividual = new ServicioIndividual(this);
		this.servicioTorneos = new ServicioTorneos(this);
		this.servicioInscripcion = new ServicioInscripcion(this);
		
	}

	public ServicioCompetencias getServicioCompetencias() {
		return servicioCompetencias;
	}

	public void registrarUsuario(Usuario usuario) {
	    servicioUsuarios.registrar(usuario);
	}

	public Usuario buscarUsuario(String login) {
	    return servicioUsuarios.buscar(login);
	}
	public ServicioConjunto getServicioConjunto() {
		return servicioConjunto;
	}

	public ServicioPartidos getServicioPartidos() {
		return servicioPartidos;
	}

	public ServicioComercio getServicioComercio() {
		return servicioComercio;
	}

	public ServicioIndividual getServicioIndividual() {
		return servicioIndividual;
	}

	public ServicioTorneos getServicioTorneos() {
		return servicioTorneos;
	}
	public ServicioInscripcion getServicioInscripcion() {
	    return servicioInscripcion;
	}

	public Socio getSocio(String login) {

		Usuario usuario = buscarUsuario(login);

		if (usuario == null) {
			throw new ReglaDeNegocioException("No existe el usuario " + login);
		}

		if (!(usuario instanceof Socio)) {
			throw new ReglaDeNegocioException("El usuario " + login + " no es un socio");
		}

		return (Socio) usuario;
	}

	// se debe cargar en este orden: usuarios, Deportes en conjunto (equipos,
	// competencias, etc.), lo individual, comercio.
	public void cargar(Path carpetaDatos) {
		if (!java.nio.file.Files.notExists(carpetaDatos.resolve("usuarios.csv"))) {
		    RepositorioUsuarios.cargar(carpetaDatos, this);
		}
		RepositorioTurnos.cargar(carpetaDatos, this);
		RepositorioCambiosTurno.cargar(carpetaDatos, this);
		RepositorioSugerencias.cargar(carpetaDatos, this);
		RepositorioConjunto.cargar(carpetaDatos, this);
		RepositorioPartidos.cargar(carpetaDatos, this);
		RepositorioCompetencias.cargar(carpetaDatos, this);
		RepositorioEstadisticas.cargar(carpetaDatos, this);
		RepositorioComercio.cargar(carpetaDatos, this);
		RepositorioVentas.cargar(carpetaDatos, this);
		RepositorioTorneos.cargar(carpetaDatos, this);
		RepositorioIndividual.cargar(carpetaDatos, this);
		
		RepositorioMensualidades.cargar(carpetaDatos, this);
	}

	// cada uno debería guardar sus propios archivod
	public void guardar(Path carpetaDatos) {
		RepositorioUsuarios.guardar(carpetaDatos, this);
		RepositorioTurnos.guardar(carpetaDatos, this);
		RepositorioCambiosTurno.guardar(carpetaDatos, this);
		RepositorioSugerencias.guardar(carpetaDatos, this);
		RepositorioConjunto.guardar(carpetaDatos, this);
		RepositorioPartidos.guardar(carpetaDatos, this);
		RepositorioCompetencias.guardar(carpetaDatos, this);
		RepositorioEstadisticas.guardar(carpetaDatos, this);
		RepositorioComercio.guardar(carpetaDatos, this);
		RepositorioVentas.guardar(carpetaDatos, this);
		 RepositorioTorneos.guardar(carpetaDatos, this);
		 RepositorioIndividual.guardar(carpetaDatos, this);
		 RepositorioMensualidades.guardar(carpetaDatos, this);
	}

	public ArrayList<Empleado> getEmpleados() {
	    return servicioUsuarios.empleados();
	}
	
	public Usuario autenticar(String login, String clave) {
	    try {
	        return servicioUsuarios.autenticar(login, clave);
	    } catch (ReglaDeNegocioException e) {
	        return null;
	    }
	}

	public ServicioUsuarios getServicioUsuarios() {
	    return servicioUsuarios;
	}

	public ArrayList<Socio> getSocios() {
	    ArrayList<Socio> socios = new ArrayList<>();

	    for (Usuario usuario : servicioUsuarios.listar()) {
	        if (usuario instanceof Socio socio) {
	            socios.add(socio);
	        }
	    }

	    return socios;
	}

	public ServicioEstadisticas getServicioEstadisticas() {
		return servicioEstadisticas;
	}

}