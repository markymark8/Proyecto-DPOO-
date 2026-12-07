package club.pruebas;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import club.modelo.conjunto.Categoria;
import club.modelo.conjunto.Competencia;
import club.modelo.conjunto.Deporte;
import club.modelo.conjunto.Equipo;
import club.modelo.conjunto.Partido;
import club.modelo.conjunto.PartidoCompetencia;
import club.modelo.conjunto.PartidoExterno;
import club.modelo.conjunto.Posicion;
import club.modelo.conjunto.TipoFase;
import club.modelo.usuarios.Socio;
import club.modelo.usuarios.Usuario;
import club.servicios.ClubSeneca;
import club.servicios.ReglaDeNegocioException;
import club.servicios.ServicioCompetencias;

// Fases de eliminación directa: clasificados, enfrentamientos, empates y campeón
public class EliminacionCompetenciaTest {

	private ClubSeneca club;
	private ServicioCompetencias sc;
	private Competencia copa;
	private LocalDate fecha;

	@BeforeEach
	void preparar() {
		club = new ClubSeneca();
		sc = club.getServicioCompetencias();
		fecha = LocalDate.now().plusDays(10);

		Deporte futbol = new Deporte("FUTBOL", 7, 3, 1, 0, true, false, true);
		club.getServicioConjunto().registrarDeporte(futbol);

		Equipo halcones = club.getServicioConjunto().crearEquipo("Halcones", futbol, Categoria.MAYORES, 20);
		List<Socio> nomina = new ArrayList<>();
		for (int i = 1; i <= 7; i++) {
			Socio s = new Socio("e" + i, "e" + i, Usuario.hash("1234"), LocalDate.of(2000, 1, 1));
			club.registrarUsuario(s);
			club.getServicioConjunto().inscribirJugador(halcones, s, Posicion.DELANTERO, i);
			nomina.add(s);
		}

		copa = sc.registrarCompetencia("Copa", "ASCUN", "2026", futbol, Categoria.MAYORES);
		sc.inscribirEquipo(copa, halcones, nomina);
		sc.registrarRival(copa, "Tigres");
		sc.registrarRival(copa, "Leones");
		sc.registrarRival(copa, "Osos");

		sc.definirFase(copa, 1, "Liga", TipoFase.LIGA, 4);
		sc.definirFase(copa, 2, "Semifinal", TipoFase.ELIMINACION, 0);
		sc.definirFase(copa, 3, "Final", TipoFase.ELIMINACION, 0);

		// Liga: Halcones 9 pts, Tigres 6, Leones 3, Osos 0
		jugarClub("Osos", 1, 1, 0);
		jugarClub("Leones", 1, 2, 0);
		jugarClub("Tigres", 1, 3, 0);
		jugarExterno("Tigres", "Leones", 1, 0);
		jugarExterno("Tigres", "Osos", 1, 0);
		jugarExterno("Leones", "Osos", 1, 0);
	}

	private void jugarClub(String rival, int orden, int golesClub, int golesRival) {
		Equipo eq = club.getServicioConjunto().getEquipos().get(0);
		PartidoCompetencia p = sc.registrarPartido(copa, eq, rival, 1, orden, true, "Estadio", fecha);
		sc.registrarResultado(p, golesClub, golesRival);
	}

	private void jugarExterno(String local, String visitante, int golesLocal, int golesVisitante) {
		PartidoExterno p = sc.registrarPartidoExterno(copa, local, visitante, 1, 1, "Estadio", fecha);
		sc.registrarResultadoExterno(p, golesLocal, golesVisitante);
	}

	private PartidoExterno externoDe(List<Partido> partidos) {
		for (Partido p : partidos) {
			if (p instanceof PartidoExterno) {
				return (PartidoExterno) p;
			}
		}
		return null;
	}

	private PartidoCompetencia delClubDe(List<Partido> partidos) {
		for (Partido p : partidos) {
			if (p instanceof PartidoCompetencia) {
				return (PartidoCompetencia) p;
			}
		}
		return null;
	}

	@Test
	void losClasificadosDeLigaSeEmparejanPrimeroContraUltimo() {
		List<String> clasificados = sc.clasificadosDe(copa, 1);

		assertEquals(List.of("Halcones", "Osos", "Tigres", "Leones"), clasificados);
	}

	@Test
	void generarCreaUnPartidoDelClubYUnoExterno() {
		List<Partido> semifinal = sc.generarEnfrentamientos(copa, 2, fecha.plusDays(7), "Coliseo");

		assertEquals(2, semifinal.size());
		assertTrue(semifinal.get(0) instanceof PartidoCompetencia);
		assertTrue(semifinal.get(1) instanceof PartidoExterno);
		assertEquals("Halcones", semifinal.get(0).getNombreLocal());
		assertEquals("Osos", semifinal.get(0).getNombreVisitante());
		assertEquals("Tigres", semifinal.get(1).getNombreLocal());
		assertEquals("Leones", semifinal.get(1).getNombreVisitante());
	}

	@Test
	void noSePuedeGenerarSiLaFaseAnteriorNoTermino() {
		Equipo eq = club.getServicioConjunto().getEquipos().get(0);
		sc.registrarPartido(copa, eq, "Osos", 2, 1, true, "Estadio", fecha);

		assertThrows(ReglaDeNegocioException.class, () -> sc.generarEnfrentamientos(copa, 2, fecha, "Coliseo"));
	}

	@Test
	void noSePuedeGenerarDosVecesLaMismaFase() {
		sc.generarEnfrentamientos(copa, 2, fecha, "Coliseo");

		assertThrows(ReglaDeNegocioException.class, () -> sc.generarEnfrentamientos(copa, 2, fecha, "Coliseo"));
	}

	@Test
	void soloSeGeneranFasesDeEliminacionQueExistan() {
		assertThrows(ReglaDeNegocioException.class, () -> sc.generarEnfrentamientos(copa, 1, fecha, "Coliseo"));
		assertThrows(ReglaDeNegocioException.class, () -> sc.generarEnfrentamientos(copa, 9, fecha, "Coliseo"));
		assertThrows(ReglaDeNegocioException.class, () -> sc.generarEnfrentamientos(null, 2, fecha, "Coliseo"));
	}

	@Test
	void fechaYEscenarioSonObligatorios() {
		assertThrows(ReglaDeNegocioException.class, () -> sc.generarEnfrentamientos(copa, 2, null, "Coliseo"));
		assertThrows(ReglaDeNegocioException.class, () -> sc.generarEnfrentamientos(copa, 2, fecha, " "));
	}

	@Test
	void unaFaseDeEliminacionSinFaseAnteriorSeRechaza() {
		Competencia otra = sc.registrarCompetencia("Copa B", "ASCUN", "2026", copa.getDeporte(), Categoria.MAYORES);
		sc.definirFase(otra, 1, "Directa", TipoFase.ELIMINACION, 0);

		assertThrows(ReglaDeNegocioException.class, () -> sc.generarEnfrentamientos(otra, 1, fecha, "Coliseo"));
	}

	@Test
	void clasificadosImparesSeRechazan() {
		Competencia otra = sc.registrarCompetencia("Copa C", "ASCUN", "2026", copa.getDeporte(), Categoria.MAYORES);
		sc.registrarRival(otra, "Tigres");
		sc.definirFase(otra, 1, "Liga", TipoFase.LIGA, 3);
		sc.definirFase(otra, 2, "Semifinal", TipoFase.ELIMINACION, 0);

		assertThrows(ReglaDeNegocioException.class, () -> sc.clasificadosDe(otra, 1));
	}

	@Test
	void enEliminacionNoSeAdmitenEmpates() {
		List<Partido> semifinal = sc.generarEnfrentamientos(copa, 2, fecha, "Coliseo");

		assertThrows(ReglaDeNegocioException.class, () -> sc.registrarResultado(delClubDe(semifinal), 1, 1));
		assertThrows(ReglaDeNegocioException.class,
				() -> sc.registrarResultadoExterno(externoDe(semifinal), 2, 2));
		assertTrue(!delClubDe(semifinal).estaJugado());
	}

	@Test
	void enLigaSiSeAdmitenEmpates() {
		Equipo eq = club.getServicioConjunto().getEquipos().get(0);
		PartidoCompetencia p = sc.registrarPartido(copa, eq, "Osos", 2, 1, true, "Estadio", fecha);

		sc.registrarResultado(p, 0, 0);

		assertTrue(p.estaJugado());
	}

	@Test
	void losGanadoresDeUnaRondaAvanzanALaSiguiente() {
		List<Partido> semifinal = sc.generarEnfrentamientos(copa, 2, fecha, "Coliseo");

		assertThrows(ReglaDeNegocioException.class, () -> sc.generarEnfrentamientos(copa, 3, fecha, "Coliseo"));

		sc.registrarResultado(delClubDe(semifinal), 2, 0);
		sc.registrarResultadoExterno(externoDe(semifinal), 1, 2);

		assertEquals(List.of("Halcones", "Leones"), sc.clasificadosDe(copa, 2));

		List<Partido> laFinal = sc.generarEnfrentamientos(copa, 3, fecha.plusDays(7), "Estadio");

		assertEquals(1, laFinal.size());
		assertTrue(laFinal.get(0) instanceof PartidoCompetencia);
		assertEquals("Halcones", laFinal.get(0).getNombreLocal());
		assertEquals("Leones", laFinal.get(0).getNombreVisitante());
	}

	@Test
	void elCampeonEsElGanadorDeLaFinal() {
		List<Partido> semifinal = sc.generarEnfrentamientos(copa, 2, fecha, "Coliseo");
		assertNull(sc.campeonDe(copa));

		sc.registrarResultado(delClubDe(semifinal), 2, 0);
		sc.registrarResultadoExterno(externoDe(semifinal), 1, 2);
		assertNull(sc.campeonDe(copa));

		PartidoCompetencia laFinal = (PartidoCompetencia) sc.generarEnfrentamientos(copa, 3, fecha, "Estadio").get(0);
		assertNull(sc.campeonDe(copa));

		sc.registrarResultado(laFinal, 0, 1);

		assertEquals("Leones", sc.campeonDe(copa));
	}

	@Test
	void sinFaseFinalDeEliminacionNoHayCampeon() {
		Competencia soloLiga = sc.registrarCompetencia("Liga", "ASCUN", "2026", copa.getDeporte(), Categoria.MAYORES);
		sc.definirFase(soloLiga, 1, "Liga", TipoFase.LIGA, 2);

		assertNull(sc.campeonDe(soloLiga));
		assertThrows(ReglaDeNegocioException.class, () -> sc.campeonDe(null));
	}

	@Test
	void persistencia_elCampeonSobreviveAGuardarYCargar() throws IOException {
		List<Partido> semifinal = sc.generarEnfrentamientos(copa, 2, fecha, "Coliseo");
		sc.registrarResultado(delClubDe(semifinal), 2, 0);
		sc.registrarResultadoExterno(externoDe(semifinal), 1, 2);
		PartidoCompetencia laFinal = (PartidoCompetencia) sc.generarEnfrentamientos(copa, 3, fecha, "Estadio").get(0);
		sc.registrarResultado(laFinal, 0, 1);

		Path carpeta = Files.createTempDirectory("eliminacion_competencia");
		club.guardar(carpeta);

		ClubSeneca cargado = new ClubSeneca();
		cargado.cargar(carpeta);

		Competencia copaCargada = cargado.getServicioCompetencias().getCompetencia(copa.getId());

		assertEquals("Leones", cargado.getServicioCompetencias().campeonDe(copaCargada));
	}
}

