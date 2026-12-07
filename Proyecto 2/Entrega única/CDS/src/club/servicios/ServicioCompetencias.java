package club.servicios;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import club.modelo.conjunto.AcumuladoJugador;
import club.modelo.conjunto.Categoria;
import club.modelo.conjunto.Competencia;
import club.modelo.conjunto.Deporte;
import club.modelo.conjunto.Equipo;
import club.modelo.conjunto.EstadisticaBasket;
import club.modelo.conjunto.EstadisticaFutbol;
import club.modelo.conjunto.EstadisticaJugador;
import club.modelo.conjunto.EstadisticaVoleibol;
import club.modelo.conjunto.FilaPosicion;
import club.modelo.conjunto.InscripcionCompetencia;
import club.modelo.conjunto.InstitucionRival;
import club.modelo.conjunto.Partido;
import club.modelo.conjunto.PartidoCompetencia;
import club.modelo.usuarios.Socio;
import club.modelo.conjunto.Fase;
import club.modelo.conjunto.TipoFase;
import club.modelo.conjunto.PartidoExterno;

// REGISTRAR COMPETENCIA, PARTIDOS, RIVALES, TABLAS DE POSICIONES
public class ServicioCompetencias {

	private final ServicioPartidos servicioPartidos;
	private final List<Competencia> competencias;
	private int contadorCompetencias;

	public ServicioCompetencias(ServicioPartidos servicioPartidos) {
		this.servicioPartidos = servicioPartidos;
		this.competencias = new ArrayList<>();
		this.contadorCompetencias = 0;
	}

	public List<Competencia> getCompetencias() {
		return new ArrayList<>(competencias);
	}

	public Competencia getCompetencia(String id) {
		for (Competencia competencia : competencias) {
			if (competencia.getId().equals(id)) {
				return competencia;
			}
		}
		return null;
	}

	public Competencia registrarCompetencia(String nombre, String organizador, String temporada, Deporte deporte,
			Categoria categoria) {
		String id = String.format("CP-%03d", contadorCompetencias + 1);

		Competencia nueva = new Competencia(id, nombre, organizador, temporada, deporte, categoria);

		for (Competencia existente : competencias) {

			boolean mismoNombre = existente.getNombre().equalsIgnoreCase(nueva.getNombre());

			boolean mismoDeporte = existente.getDeporte().getNombre().equalsIgnoreCase(nueva.getDeporte().getNombre());

			boolean mismaTemporada = existente.getTemporada().equals(nueva.getTemporada());

			boolean mismaCategoria = existente.getCategoria() == nueva.getCategoria();

			if (mismoNombre && mismoDeporte && mismaTemporada && mismaCategoria) {

				throw new ReglaDeNegocioException(
						"Ya existe una competencia con ese nombre, deporte, temporada y categoría");
			}
		}
		competencias.add(nueva);
		contadorCompetencias++;
		return nueva;
	}

	public void agregarCompetenciaCargada(Competencia competencia) {
		if (competencia == null) {
			throw new ReglaDeNegocioException("La competencia no puede ser nula");
		}
		if (getCompetencia(competencia.getId()) != null) {
			throw new ReglaDeNegocioException("Ya existe una competencia con el id " + competencia.getId());
		}
		int numero;
		try {
			numero = Integer.parseInt(competencia.getId().substring(3));
		} catch (NumberFormatException | StringIndexOutOfBoundsException e) {
			throw new ReglaDeNegocioException("Id de competencia inválido: " + competencia.getId());
		}
		competencias.add(competencia);
		if (numero > contadorCompetencias) {
			contadorCompetencias = numero;
		}
	}

	// Rivales

	public InstitucionRival registrarRival(Competencia competencia, String nombre) {
		exigirCompetencia(competencia);
		InstitucionRival rival = new InstitucionRival(nombre);
		competencia.agregarRival(rival);
		return rival;
	}

	// inscribir nomina

	public InscripcionCompetencia inscribirEquipo(Competencia competencia, Equipo equipo, List<Socio> nomina) {
		exigirCompetencia(competencia);

		if (equipo == null || nomina == null) {
			throw new ReglaDeNegocioException("El equipo y la nómina son obligatorios");
		}
		if (!equipo.isActivo()) {
			throw new ReglaDeNegocioException("No se puede inscribir un equipo dado de baja");
		}

		if (!equipo.getDeporte().getNombre().equalsIgnoreCase(competencia.getDeporte().getNombre())) {

			throw new ReglaDeNegocioException("El deporte del equipo no coincide con el de la competencia");
		}

		if (equipo.getCategoria() != competencia.getCategoria()) {
			throw new ReglaDeNegocioException("La categoría del equipo no coincide con la de la competencia");
		}

		if (nomina.size() < competencia.getDeporte().getMinJugadores()) {
			throw new ReglaDeNegocioException("La nómina no alcanza el mínimo de jugadores requerido");
		}

		List<String> loginsRegistrados = new ArrayList<>();

		for (Socio socio : nomina) {

			if (socio == null) {
				throw new ReglaDeNegocioException("La nómina no puede contener jugadores nulos");
			}

			if (loginsRegistrados.contains(socio.getLogin())) {
				throw new ReglaDeNegocioException("La nómina contiene jugadores repetidos");
			}

			loginsRegistrados.add(socio.getLogin());
		}
		for (Socio socio : nomina) {

			boolean encontrado = false;

			for (club.modelo.conjunto.IntegranteEquipo integrante : equipo.getIntegrantesActivos()) {

				if (integrante.getSocio().getLogin().equals(socio.getLogin()) && integrante.isHabilitado()) {

					encontrado = true;
					break;
				}
			}

			if (!encontrado) {
				throw new ReglaDeNegocioException(
						"Todos los jugadores de la nómina deben pertenecer al equipo y estar habilitados");
			}
		}
		InscripcionCompetencia inscripcion = new InscripcionCompetencia(equipo, nomina);

		competencia.agregarInscripcion(inscripcion);

		return inscripcion;
	}

	public PartidoCompetencia registrarPartido(Competencia competencia, Equipo equipo, String nombreRival, int jornada,
			int ordenFase, boolean clubEsLocal, String escenario, LocalDate fecha) {
		exigirCompetencia(competencia);

		if (equipo == null) {
			throw new ReglaDeNegocioException("El equipo es obligatorio");
		}

		InscripcionCompetencia inscripcion = competencia.getInscripcion(equipo);

		if (inscripcion == null) {
			throw new ReglaDeNegocioException("El equipo no está inscrito en esta competencia");
		}

		InstitucionRival rival = competencia.getRival(nombreRival);

		if (rival == null) {
			throw new ReglaDeNegocioException("La institución rival no está registrada en esta competencia");
		}

		if (competencia.getFase(ordenFase) == null) {
			throw new ReglaDeNegocioException("La competencia no tiene esa fase");
		}
		String id = servicioPartidos.generarIdPartidoCompetencia();

		PartidoCompetencia partido = new PartidoCompetencia(id, competencia.getId(), jornada, ordenFase, inscripcion,
				rival, clubEsLocal, escenario, fecha);
		servicioPartidos.agregarPartidoCompetencia(partido);

		return partido;
	}

	public void registrarResultado(PartidoCompetencia partido, int marcadorClub, int marcadorRival) {
		if (partido == null) {
			throw new ReglaDeNegocioException("El partido es obligatorio");
		}

		validarResultado(partido, marcadorClub, marcadorRival);

		int marcadorLocal;
		int marcadorVisitante;

		if (partido.clubEsLocal()) {
			marcadorLocal = marcadorClub;
			marcadorVisitante = marcadorRival;
		} else {
			marcadorLocal = marcadorRival;
			marcadorVisitante = marcadorClub;
		}

		partido.cerrar(marcadorLocal, marcadorVisitante);
	}

	public List<PartidoCompetencia> getPartidosDe(Competencia competencia) {
		exigirCompetencia(competencia);
		List<PartidoCompetencia> resultado = new ArrayList<>();
		for (Partido partido : servicioPartidos.getPartidos()) {
			if (partido instanceof PartidoCompetencia
					&& ((PartidoCompetencia) partido).getIdCompetencia().equals(competencia.getId())) {
				resultado.add((PartidoCompetencia) partido);
			}
		}
		return resultado;
	}

	public PartidoExterno registrarPartidoExterno(Competencia competencia, String nombreRivalLocal,
			String nombreRivalVisitante, int jornada, int ordenFase, String escenario, LocalDate fecha) {

		exigirCompetencia(competencia);

		InstitucionRival rivalLocal = competencia.getRival(nombreRivalLocal);

		InstitucionRival rivalVisitante = competencia.getRival(nombreRivalVisitante);

		if (rivalLocal == null || rivalVisitante == null) {
			throw new ReglaDeNegocioException("Ambas instituciones deben estar registradas en esta competencia");
		}

		if (competencia.getFase(ordenFase) == null) {
			throw new ReglaDeNegocioException("La competencia no tiene esa fase");
		}
		String id = servicioPartidos.generarIdPartidoExterno();

		PartidoExterno partido = new PartidoExterno(id, competencia.getId(), jornada, ordenFase,
				competencia.getDeporte(), rivalLocal, rivalVisitante, escenario, fecha);

		servicioPartidos.agregarPartidoExterno(partido);

		return partido;
	}

	public void registrarResultadoExterno(PartidoExterno partido, int marcadorLocal, int marcadorVisitante) {
		if (partido == null) {
			throw new ReglaDeNegocioException("El partido es obligatorio");
		}
		exigirGanador(partido.getIdCompetencia(), partido.getOrdenFase(), marcadorLocal, marcadorVisitante);
		partido.cerrar(marcadorLocal, marcadorVisitante);
	}

	public List<PartidoExterno> getPartidosExternosDe(Competencia competencia) {
		exigirCompetencia(competencia);
		List<PartidoExterno> resultado = new ArrayList<>();
		for (Partido partido : servicioPartidos.getPartidos()) {
			if (partido instanceof PartidoExterno
					&& ((PartidoExterno) partido).getIdCompetencia().equals(competencia.getId())) {
				resultado.add((PartidoExterno) partido);
			}
		}
		return resultado;
	}

	public List<FilaPosicion> tablaPosiciones(Competencia competencia, int ordenFase) {
		exigirCompetencia(competencia);
		Fase fase = competencia.getFase(ordenFase);
		if (fase == null || !fase.esLiga()) {
			throw new ReglaDeNegocioException("No existe una tabla de posiciones para esa competencia");
		}
		List<FilaPosicion> filas = new ArrayList<>();

		for (InscripcionCompetencia inscripcion : competencia.getInscripciones()) {
			filas.add(new FilaPosicion(inscripcion.getEquipo().getNombre(), true));
		}

		for (InstitucionRival rival : competencia.getRivales()) {
			filas.add(new FilaPosicion(rival.getNombre(), false));
		}

		List<PartidoCompetencia> partidos = getPartidosDe(competencia);
		List<PartidoExterno> partidosExternos = getPartidosExternosDe(competencia);

		boolean hayPartidosJugados = false;

		for (PartidoCompetencia partido : partidos) {
			if (partido.getOrdenFase() == ordenFase && partido.estaJugado()) {
				hayPartidosJugados = true;
				break;
			}
		}

		if (!hayPartidosJugados) {
			for (PartidoExterno partido : partidosExternos) {
				if (partido.getOrdenFase() == ordenFase && partido.estaJugado()) {
					hayPartidosJugados = true;
					break;
				}
			}
		}

		if (!hayPartidosJugados) {
			throw new ReglaDeNegocioException("Aún no hay partidos jugados en esta competencia");
		}

		for (PartidoCompetencia partido : partidos) {

			if (partido.getOrdenFase() != ordenFase || !partido.estaJugado()) {
				continue;
			}

			int marcadorClub = partido.getMarcadorClub();
			int marcadorRival = partido.getMarcadorRival();

			String nombreClub = partido.getEquipoClub().getNombre();
			String nombreRival = partido.getRival().getNombre();

			FilaPosicion filaClub = null;
			FilaPosicion filaRival = null;

			for (FilaPosicion fila : filas) {

				if (fila.esClub() && fila.getNombre().equals(nombreClub)) {
					filaClub = fila;
				}

				if (!fila.esClub() && fila.getNombre().equalsIgnoreCase(nombreRival)) {
					filaRival = fila;
				}
			}

			if (filaClub == null || filaRival == null) {
				throw new ReglaDeNegocioException("No se encontraron los equipos del partido en la tabla");
			}

			filaClub.registrar(marcadorClub, marcadorRival,
					competencia.getDeporte().puntosPara(marcadorClub, marcadorRival));

			filaRival.registrar(marcadorRival, marcadorClub,
					competencia.getDeporte().puntosPara(marcadorRival, marcadorClub));
		}

		for (PartidoExterno partido : partidosExternos) {

			if (partido.getOrdenFase() != ordenFase || !partido.estaJugado()) {
				continue;
			}

			int marcadorLocal = partido.getMarcadorLocal();
			int marcadorVisitante = partido.getMarcadorVisitante();

			String nombreLocal = partido.getRivalLocal().getNombre();
			String nombreVisitante = partido.getRivalVisitante().getNombre();

			FilaPosicion filaLocal = null;
			FilaPosicion filaVisitante = null;

			for (FilaPosicion fila : filas) {

				if (!fila.esClub() && fila.getNombre().equalsIgnoreCase(nombreLocal)) {
					filaLocal = fila;
				}

				if (!fila.esClub() && fila.getNombre().equalsIgnoreCase(nombreVisitante)) {
					filaVisitante = fila;
				}
			}

			if (filaLocal == null || filaVisitante == null) {
				throw new ReglaDeNegocioException("No se encontraron los equipos del partido en la tabla");
			}

			filaLocal.registrar(marcadorLocal, marcadorVisitante,
					competencia.getDeporte().puntosPara(marcadorLocal, marcadorVisitante));

			filaVisitante.registrar(marcadorVisitante, marcadorLocal,
					competencia.getDeporte().puntosPara(marcadorVisitante, marcadorLocal));
		}

		filas.sort((f1, f2) -> {

			int comparacionPuntos = Integer.compare(f2.getPuntos(), f1.getPuntos());

			if (comparacionPuntos != 0) {
				return comparacionPuntos;
			}

			int comparacionDiferencia = Integer.compare(f2.getDiferencia(), f1.getDiferencia());

			if (comparacionDiferencia != 0) {
				return comparacionDiferencia;
			}

			return Integer.compare(f2.getGolesFavor(), f1.getGolesFavor());
		});

		return filas;
	}

	public List<AcumuladoJugador> estadisticasAcumuladas(Competencia competencia) {
		exigirCompetencia(competencia);
		Map<String, AcumuladoJugador> porLogin = new LinkedHashMap<>();

		for (PartidoCompetencia partido : getPartidosDe(competencia)) {
			if (!partido.estaJugado()) {
				continue;
			}
			for (EstadisticaJugador estadistica : partido.getEstadisticas()) {
				Socio jugador = estadistica.getJugador();
				AcumuladoJugador acumulado = porLogin.get(jugador.getLogin());
				if (acumulado == null) {
					acumulado = new AcumuladoJugador(jugador.getLogin(), jugador.getNombre());
					porLogin.put(jugador.getLogin(), acumulado);
				}
				acumulado.sumar(primerCampo(estadistica), segundoCampo(estadistica));
			}
		}

		List<AcumuladoJugador> lista = new ArrayList<>(porLogin.values());
		lista.sort((x, y) -> {
			if (x.getA() != y.getA()) {
				return Integer.compare(y.getA(), x.getA());
			}
			if (x.getB() != y.getB()) {
				return Integer.compare(y.getB(), x.getB());
			}
			return x.getLogin().compareTo(y.getLogin());
		});
		return lista;
	}

	public boolean participa(Competencia competencia, Socio socio) {
		exigirCompetencia(competencia);
		if (socio == null) {
			return false;
		}
		for (InscripcionCompetencia inscripcion : competencia.getInscripciones()) {
			if (inscripcion.tieneJugador(socio.getLogin())) {
				return true;
			}
		}
		return false;
	}

	public AcumuladoJugador acumuladoDe(Competencia competencia, Socio socio) {
		for (AcumuladoJugador acumulado : estadisticasAcumuladas(competencia)) {
			if (acumulado.getLogin().equals(socio.getLogin())) {
				return acumulado;
			}
		}
		return null;
	}

	public int[] posicionesDe(Competencia competencia, Socio socio) {
		AcumuladoJugador propio = acumuladoDe(competencia, socio);
		if (propio == null) {
			return null;
		}
		int posicionA = 1;
		int posicionB = 1;
		for (AcumuladoJugador otro : estadisticasAcumuladas(competencia)) {
			if (otro.getA() > propio.getA()) {
				posicionA++;
			}
			if (otro.getB() > propio.getB()) {
				posicionB++;
			}
		}
		return new int[] { posicionA, posicionB };
	}

	public static int primerCampo(EstadisticaJugador e) {
		if (e instanceof EstadisticaFutbol) {
			return ((EstadisticaFutbol) e).getGoles();
		}
		if (e instanceof EstadisticaBasket) {
			return ((EstadisticaBasket) e).getPuntos();
		}
		return ((EstadisticaVoleibol) e).getAces();
	}

	public static int segundoCampo(EstadisticaJugador e) {
		if (e instanceof EstadisticaFutbol) {
			return ((EstadisticaFutbol) e).getAsistencias();
		}
		if (e instanceof EstadisticaBasket) {
			return ((EstadisticaBasket) e).getRebotes();
		}
		return ((EstadisticaVoleibol) e).getBloqueos();
	}

	private void exigirCompetencia(Competencia competencia) {
		if (competencia == null || !competencias.contains(competencia)) {
			throw new ReglaDeNegocioException("La competencia no existe");
		}
	}

	public void validarResultado(PartidoCompetencia partido, int marcadorClub, int marcadorRival) {
		if (partido == null) {
			throw new ReglaDeNegocioException("El partido es obligatorio");
		}
		exigirGanador(partido.getIdCompetencia(), partido.getOrdenFase(), marcadorClub, marcadorRival);
	}

	private void exigirGanador(String idCompetencia, int ordenFase, int marcadorA, int marcadorB) {
		Competencia competencia = getCompetencia(idCompetencia);
		if (competencia == null) {
			return;
		}
		Fase fase = competencia.getFase(ordenFase);
		if (fase != null && fase.esEliminacion() && marcadorA == marcadorB) {
			throw new ReglaDeNegocioException(
					"En una fase de eliminación directa no puede haber empate: debe haber un ganador");
		}
	}

	private int ordenFaseDe(Partido partido) {
		if (partido instanceof PartidoCompetencia) {
			return ((PartidoCompetencia) partido).getOrdenFase();
		}
		if (partido instanceof PartidoExterno) {
			return ((PartidoExterno) partido).getOrdenFase();
		}
		return -1;
	}

	private List<Partido> partidosDeFase(Competencia competencia, int ordenFase) {
		List<Partido> resultado = new ArrayList<>();
		for (Partido partido : servicioPartidos.getPartidos()) {
			if (competencia.getId().equals(partido.getIdCompetencia()) && ordenFaseDe(partido) == ordenFase) {
				resultado.add(partido);
			}
		}
		return resultado;
	}

	private boolean todosJugados(List<Partido> partidos) {
		if (partidos.isEmpty()) {
			return false;
		}
		for (Partido partido : partidos) {
			if (!partido.estaJugado()) {
				return false;
			}
		}
		return true;
	}

	private String ganadorDe(Partido partido) {
		if (partido.getMarcadorLocal() > partido.getMarcadorVisitante()) {
			return partido.getNombreLocal();
		}
		return partido.getNombreVisitante();
	}

	private Equipo equipoDelClub(Competencia competencia, String nombre) {
		for (InscripcionCompetencia inscripcion : competencia.getInscripciones()) {
			if (inscripcion.getEquipo().getNombre().equalsIgnoreCase(nombre)) {
				return inscripcion.getEquipo();
			}
		}
		return null;
	}

	public List<String> clasificadosDe(Competencia competencia, int ordenFase) {
		exigirCompetencia(competencia);

		Fase fase = competencia.getFase(ordenFase);
		if (fase == null) {
			throw new ReglaDeNegocioException("La competencia no tiene esa fase");
		}

		List<Partido> partidos = partidosDeFase(competencia, ordenFase);
		if (!todosJugados(partidos)) {
			throw new ReglaDeNegocioException(
					"La fase " + fase.getNombre() + " aún no ha terminado: faltan partidos por jugar");
		}

		List<String> resultado = new ArrayList<>();

		if (fase.esLiga()) {
			int n = fase.getClasificados();
			if (n < 2 || n % 2 != 0) {
				throw new ReglaDeNegocioException(
						"La fase de liga debe definir un número par de clasificados (mínimo 2)");
			}
			List<FilaPosicion> tabla = tablaPosiciones(competencia, ordenFase);
			if (n > tabla.size()) {
				throw new ReglaDeNegocioException("La fase de liga define más clasificados que participantes");
			}

			for (int i = 0; i < n / 2; i++) {
				resultado.add(tabla.get(i).getNombre());
				resultado.add(tabla.get(n - 1 - i).getNombre());
			}
		} else {
			for (Partido partido : partidos) {
				resultado.add(ganadorDe(partido));
			}
		}

		return resultado;
	}

	public List<Partido> generarEnfrentamientos(Competencia competencia, int ordenFase, LocalDate fecha,
			String escenario) {

		exigirCompetencia(competencia);

		Fase destino = competencia.getFase(ordenFase);
		if (destino == null) {
			throw new ReglaDeNegocioException("La competencia no tiene esa fase");
		}
		if (!destino.esEliminacion()) {
			throw new ReglaDeNegocioException("Solo se pueden generar enfrentamientos en fases de eliminación");
		}
		if (fecha == null || escenario == null || escenario.isBlank()) {
			throw new ReglaDeNegocioException("La fecha y el escenario son obligatorios");
		}
		if (!partidosDeFase(competencia, ordenFase).isEmpty()) {
			throw new ReglaDeNegocioException("Esta fase ya tiene enfrentamientos generados");
		}

		Fase anterior = null;
		for (Fase fase : competencia.getFases()) {
			if (fase.getOrden() < ordenFase) {
				anterior = fase;
			}
		}
		if (anterior == null) {
			throw new ReglaDeNegocioException("No hay una fase anterior de la que salgan los clasificados");
		}

		List<String> participantes = clasificadosDe(competencia, anterior.getOrden());
		if (participantes.size() < 2 || participantes.size() % 2 != 0) {
			throw new ReglaDeNegocioException("La fase anterior debe dejar un número par de participantes (mínimo 2)");
		}

		for (int i = 0; i < participantes.size(); i += 2) {
			String a = participantes.get(i);
			String b = participantes.get(i + 1);
			boolean clubA = equipoDelClub(competencia, a) != null;
			boolean clubB = equipoDelClub(competencia, b) != null;

			if (clubA && clubB) {
				throw new ReglaDeNegocioException("Dos equipos del club se enfrentarían entre sí (" + a + " y " + b
						+ "): este caso no está soportado");
			}
			if ((!clubA && competencia.getRival(a) == null) || (!clubB && competencia.getRival(b) == null)) {
				throw new ReglaDeNegocioException(
						"Algún clasificado no es una institución registrada en la competencia");
			}
		}

		List<Partido> creados = new ArrayList<>();

		for (int i = 0; i < participantes.size(); i += 2) {
			String a = participantes.get(i);
			String b = participantes.get(i + 1);
			Equipo equipoA = equipoDelClub(competencia, a);
			Equipo equipoB = equipoDelClub(competencia, b);

			if (equipoA != null) {
				creados.add(registrarPartido(competencia, equipoA, b, 1, ordenFase, true, escenario, fecha));
			} else if (equipoB != null) {
				creados.add(registrarPartido(competencia, equipoB, a, 1, ordenFase, false, escenario, fecha));
			} else {
				creados.add(registrarPartidoExterno(competencia, a, b, 1, ordenFase, escenario, fecha));
			}
		}

		return creados;
	}

	public String campeonDe(Competencia competencia) {
		exigirCompetencia(competencia);

		List<Fase> fases = competencia.getFases();
		if (fases.isEmpty()) {
			return null;
		}

		Fase ultima = fases.get(fases.size() - 1);
		if (!ultima.esEliminacion()) {
			return null;
		}

		List<Partido> laFinal = partidosDeFase(competencia, ultima.getOrden());
		if (laFinal.size() != 1 || !laFinal.get(0).estaJugado()) {
			return null;
		}

		return ganadorDe(laFinal.get(0));
	}

	public Fase definirFase(Competencia competencia, int orden, String nombre, TipoFase tipo, int clasificados) {
		exigirCompetencia(competencia);
		Fase fase = new Fase(orden, nombre, tipo, clasificados);
		competencia.agregarFase(fase);
		return fase;
	}
}