package club.modelo.conjunto;

import java.time.LocalDate;

import club.modelo.usuarios.Socio;
import club.servicios.ReglaDeNegocioException;
import java.util.ArrayList;
import java.util.List;

public class PartidoCompetencia extends Partido {

	private final String idCompetencia;
	private final int jornada;
	private final int ordenFase;
	private final InscripcionCompetencia inscripcion;
	private final InstitucionRival rival;
	private final boolean clubEsLocal;
	private final String escenario;

	public PartidoCompetencia(String id, String idCompetencia, int jornada, int ordenFase,
			InscripcionCompetencia inscripcion, InstitucionRival rival, boolean clubEsLocal, String escenario,
			LocalDate fecha) {
		super(id, deporteDe(inscripcion), fecha);
		validar(idCompetencia, jornada, ordenFase, inscripcion, rival, escenario);
		this.idCompetencia = idCompetencia;
		this.jornada = jornada;
		this.ordenFase = ordenFase;
		this.inscripcion = inscripcion;
		this.rival = rival;
		this.clubEsLocal = clubEsLocal;
		this.escenario = escenario;
	}

	public PartidoCompetencia(String id, String idCompetencia, int jornada, int ordenFase,
			InscripcionCompetencia inscripcion, InstitucionRival rival, boolean clubEsLocal, String escenario,
			LocalDate fecha, EstadoPartido estado, int marcadorLocal, int marcadorVisitante) {
		super(id, deporteDe(inscripcion), fecha, estado, marcadorLocal, marcadorVisitante);
		validar(idCompetencia, jornada, ordenFase, inscripcion, rival, escenario);
		this.idCompetencia = idCompetencia;
		this.jornada = jornada;
		this.ordenFase = ordenFase;
		this.inscripcion = inscripcion;
		this.rival = rival;
		this.clubEsLocal = clubEsLocal;
		this.escenario = escenario;
	}

	public String getIdCompetencia() {
		return idCompetencia;
	}

	public int getJornada() {
		return jornada;
	}

	public InscripcionCompetencia getInscripcion() {
		return inscripcion;
	}

	public Equipo getEquipoClub() {
		return inscripcion.getEquipo();
	}

	public InstitucionRival getRival() {
		return rival;
	}

	public boolean clubEsLocal() {
		return clubEsLocal;
	}

	public String getEscenario() {
		return escenario;
	}

	public int getMarcadorClub() {
		return clubEsLocal ? getMarcadorLocal() : getMarcadorVisitante();
	}

	public int getMarcadorRival() {
		return clubEsLocal ? getMarcadorVisitante() : getMarcadorLocal();
	}

	public String getNombreLocal() {
		return clubEsLocal ? getEquipoClub().getNombre() : rival.getNombre();
	}

	public String getNombreVisitante() {
		return clubEsLocal ? rival.getNombre() : getEquipoClub().getNombre();
	}

	private static Deporte deporteDe(InscripcionCompetencia inscripcion) {
		if (inscripcion == null) {
			throw new ReglaDeNegocioException("La inscripción del equipo no puede ser nula");
		}
		return inscripcion.getEquipo().getDeporte();
	}

	public int getOrdenFase() {
		return ordenFase;
	}

	private static void validar(String idCompetencia, int jornada, int ordenFase, InscripcionCompetencia inscripcion,
			InstitucionRival rival, String escenario) {
		if (idCompetencia == null || idCompetencia.isBlank()) {
			throw new ReglaDeNegocioException("El partido debe pertenecer a una competencia");
		}

		if (jornada <= 0) {
			throw new ReglaDeNegocioException("La jornada debe ser un número positivo");
		}

		if (inscripcion == null) {
			throw new ReglaDeNegocioException("La inscripción del equipo no puede ser nula");
		}

		if (rival == null) {
			throw new ReglaDeNegocioException("La institución rival es obligatoria");
		}

		if (escenario == null || escenario.isBlank()) {
			throw new ReglaDeNegocioException("El escenario del partido es obligatorio");
		}
		if (ordenFase <= 0) {
			throw new ReglaDeNegocioException("El orden de la fase debe ser mayor que cero");
		}

		if (escenario.contains(";")) {
			throw new ReglaDeNegocioException("El escenario no puede contener ';'");
		}
	}

	@Override
	protected boolean participaJugador(Socio socio) {
		return socio != null && inscripcion.tieneJugador(socio.getLogin());
	}

	@Override
	public String getTipo() {
		return "Competencia";
	}

	@Override
	public int[] marcadorDe(Equipo equipo) {

		if (equipo == null) {
			return null;
		}

		if (equipo.getId().equals(getEquipoClub().getId())) {
			return new int[] { getMarcadorClub(), getMarcadorRival() };
		}

		return null;
	}

	@Override
	public List<EstadisticaJugador> estadisticasDe(Equipo equipo) {

		List<EstadisticaJugador> resultado = new ArrayList<>();

		if (equipo == null) {
			return resultado;
		}

		if (equipo.getId().equals(getEquipoClub().getId())) {
			resultado.addAll(getEstadisticas());
		}

		return resultado;
	}

	@Override
	public int[] marcadorDeSocio(Socio socio) {

		if (socio == null || getEstadisticaJugador(socio) == null) {
			return null;
		}

		return marcadorDe(getEquipoClub());
	}
}