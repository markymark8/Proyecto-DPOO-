package club.servicios;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;

import club.modelo.conjunto.Equipo;
import club.modelo.conjunto.Partido;
import club.modelo.conjunto.PartidoCompetencia;
import club.modelo.conjunto.AcumuladoJugador;
import club.modelo.conjunto.EstadisticaJugador;
import club.modelo.usuarios.Socio;
import club.modelo.conjunto.EstadisticaFutbol;

public class ServicioEstadisticas {

	private final ServicioPartidos servicioPartidos;

	public ServicioEstadisticas(ServicioPartidos servicioPartidos) {

		if (servicioPartidos == null) {
			throw new ReglaDeNegocioException("El servicio de partidos no puede ser nulo");
		}

		this.servicioPartidos = servicioPartidos;
	}

	public int[] resultadosDe(Equipo equipo, String idCompetencia, LocalDate desde, LocalDate hasta) {

		List<Partido> partidos = partidosFiltrados(equipo, idCompetencia, desde, hasta);

		int victorias = 0;
		int empates = 0;
		int derrotas = 0;

		for (Partido partido : partidos) {

			int[] marcador = partido.marcadorDe(equipo);

			if (marcador[0] > marcador[1]) {
				victorias++;

			} else if (marcador[0] == marcador[1]) {
				empates++;

			} else {
				derrotas++;
			}
		}

		return new int[] { victorias, empates, derrotas };
	}
	
	public List<Partido> partidosJugadosOrdenados(Equipo equipo, String idCompetencia, LocalDate desde,
			LocalDate hasta) {

		List<Partido> partidos = partidosFiltrados(equipo, idCompetencia, desde, hasta);

		partidos.sort(new java.util.Comparator<Partido>() {

			@Override
			public int compare(Partido a, Partido b) {

				int porFecha = a.getFecha().compareTo(b.getFecha());

				return porFecha != 0 ? porFecha : a.getId().compareTo(b.getId());
			}
		});

		return partidos;
	}

	private List<Partido> partidosFiltrados(Equipo equipo, String idCompetencia, LocalDate desde, LocalDate hasta) {

		if (equipo == null) {
			throw new ReglaDeNegocioException("El equipo es obligatorio");
		}

		if (desde != null && hasta != null && desde.isAfter(hasta)) {
			throw new ReglaDeNegocioException("La fecha inicial no puede ser posterior a la fecha final");
		}

		List<Partido> resultado = new ArrayList<>();

		for (Partido partido : servicioPartidos.getPartidos()) {

			if (!partido.estaJugado()) {
				continue;
			}

			if (partido.marcadorDe(equipo) == null) {
				continue;
			}

			if (desde != null && partido.getFecha().isBefore(desde)) {
				continue;
			}

			if (hasta != null && partido.getFecha().isAfter(hasta)) {
				continue;
			}

			if (idCompetencia != null) {

				if (!(partido instanceof PartidoCompetencia)) {
					continue;
				}

				PartidoCompetencia partidoCompetencia = (PartidoCompetencia) partido;

				if (!partidoCompetencia.getIdCompetencia().equals(idCompetencia)) {
					continue;
				}
			}

			resultado.add(partido);
		}

		return resultado;
	}

	public List<AcumuladoJugador> acumuladoPorJugador(Equipo equipo, String idCompetencia, LocalDate desde,
			LocalDate hasta) {

		List<Partido> partidos = partidosFiltrados(equipo, idCompetencia, desde, hasta);

		Map<String, AcumuladoJugador> porLogin = new LinkedHashMap<>();

		for (Partido partido : partidos) {

			for (EstadisticaJugador estadistica : partido.estadisticasDe(equipo)) {

				Socio jugador = estadistica.getJugador();

				AcumuladoJugador acumulado = porLogin.get(jugador.getLogin());

				if (acumulado == null) {

					acumulado = new AcumuladoJugador(jugador.getLogin(), jugador.getNombre());

					porLogin.put(jugador.getLogin(), acumulado);
				}

				acumulado.sumar(ServicioCompetencias.primerCampo(estadistica),
						ServicioCompetencias.segundoCampo(estadistica));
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

	public int[] tarjetasDe(Equipo equipo, String idCompetencia, LocalDate desde, LocalDate hasta) {

		List<Partido> partidos = partidosFiltrados(equipo, idCompetencia, desde, hasta);

		int amarillas = 0;
		int rojas = 0;

		for (Partido partido : partidos) {

			for (EstadisticaJugador estadistica : partido.estadisticasDe(equipo)) {

				if (estadistica instanceof EstadisticaFutbol) {

					EstadisticaFutbol futbol = (EstadisticaFutbol) estadistica;

					amarillas += futbol.getTarjetasAmarillas();

					if (futbol.isTarjetaRoja()) {
						rojas++;
					}
				}
			}
		}

		return new int[] { amarillas, rojas };
	}

	// ESTADÍSTICAS PERSONALES DEL SOCIO, para la interfaz de "Mis estadísticas"

	public List<Partido> partidosJugadosDe(Socio socio, String idCompetencia, String deporte, LocalDate desde,
			LocalDate hasta) {

		if (socio == null) {
			throw new ReglaDeNegocioException("El socio es obligatorio");
		}

		if (desde != null && hasta != null && desde.isAfter(hasta)) {
			throw new ReglaDeNegocioException("La fecha inicial no puede ser posterior a la fecha final");
		}

		List<Partido> resultado = new ArrayList<>();

		for (Partido partido : servicioPartidos.getPartidosDe(socio)) {

			if (!partido.estaJugado()) {
				continue;
			}

			if (desde != null && partido.getFecha().isBefore(desde)) {
				continue;
			}

			if (hasta != null && partido.getFecha().isAfter(hasta)) {
				continue;
			}

			if (idCompetencia != null && !idCompetencia.equals(partido.getIdCompetencia())) {
				continue;
			}

			if (deporte != null && !partido.getDeporte().getNombre().equalsIgnoreCase(deporte)) {
				continue;
			}

			resultado.add(partido);
		}

		return resultado;
	}

	public AcumuladoJugador acumuladoDe(Socio socio, String idCompetencia, String deporte, LocalDate desde,
			LocalDate hasta) {

		AcumuladoJugador acumulado = new AcumuladoJugador(socio.getLogin(), socio.getNombre());

		for (Partido partido : partidosJugadosDe(socio, idCompetencia, deporte, desde, hasta)) {

			EstadisticaJugador estadistica = partido.getEstadisticaJugador(socio);

			acumulado.sumar(ServicioCompetencias.primerCampo(estadistica),
					ServicioCompetencias.segundoCampo(estadistica));
		}

		return acumulado;
	}

	public int[] resultadosDe(Socio socio, String idCompetencia, String deporte, LocalDate desde, LocalDate hasta) {

		int victorias = 0;
		int empates = 0;
		int derrotas = 0;

		for (Partido partido : partidosJugadosDe(socio, idCompetencia, deporte, desde, hasta)) {

			int[] marcador = partido.marcadorDeSocio(socio);

			if (marcador == null) {
				continue;
			}

			if (marcador[0] > marcador[1]) {
				victorias++;

			} else if (marcador[0] == marcador[1]) {
				empates++;

			} else {
				derrotas++;
			}
		}

		return new int[] { victorias, empates, derrotas };
	}

	public int[] tarjetasDe(Socio socio, String idCompetencia, String deporte, LocalDate desde, LocalDate hasta) {

		int amarillas = 0;
		int rojas = 0;

		for (Partido partido : partidosJugadosDe(socio, idCompetencia, deporte, desde, hasta)) {

			EstadisticaJugador estadistica = partido.getEstadisticaJugador(socio);

			if (estadistica instanceof EstadisticaFutbol) {

				EstadisticaFutbol futbol = (EstadisticaFutbol) estadistica;

				amarillas += futbol.getTarjetasAmarillas();

				if (futbol.isTarjetaRoja()) {
					rojas++;
				}
			}
		}

		return new int[] { amarillas, rojas };
	}
}