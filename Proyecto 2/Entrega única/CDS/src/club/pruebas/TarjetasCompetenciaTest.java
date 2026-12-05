package club.pruebas;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
import club.modelo.conjunto.PartidoCompetencia;
import club.modelo.conjunto.Posicion;
import club.modelo.conjunto.TipoFase;
import club.modelo.usuarios.Socio;
import club.modelo.usuarios.Usuario;
import club.servicios.ClubSeneca;
import club.servicios.ReglaDeNegocioException;
import club.servicios.ServicioPartidos;

// Tarjetas acumuladas y suspensión dentro de una competencia
public class TarjetasCompetenciaTest {

	private ClubSeneca club;
	private ServicioPartidos sp;
	private Deporte futbol;
	private Equipo equipo;
	private Competencia liga;
	private List<Socio> nomina;
	private Socio jugador;
	private LocalDate base;

	@BeforeEach
	void preparar() {
		club = new ClubSeneca();
		sp = club.getServicioPartidos();
		base = LocalDate.now().plusDays(10);
		futbol = new Deporte("FUTBOL", 7, 3, 1, 0, true, false, true);
		club.getServicioConjunto().registrarDeporte(futbol);

		equipo = club.getServicioConjunto().crearEquipo("Halcones", futbol, Categoria.MAYORES, 20);
		nomina = new ArrayList<>();
		for (int i = 1; i <= 7; i++) {
			Socio s = new Socio("h" + i, "h" + i, Usuario.hash("1234"), LocalDate.of(2000, 1, 1));
			club.registrarUsuario(s);
			club.getServicioConjunto().inscribirJugador(equipo, s, Posicion.DELANTERO, i);
			nomina.add(s);
		}
		jugador = nomina.get(0);

		liga = club.getServicioCompetencias().registrarCompetencia("Liga", "Federacion", "2026", futbol,
				Categoria.MAYORES);
		club.getServicioCompetencias().inscribirEquipo(liga, equipo, nomina);
		club.getServicioCompetencias().registrarRival(liga, "Tigres FC");
		club.getServicioCompetencias().definirFase(liga, 1, "Fase regular", TipoFase.LIGA, 6);
	}

	private PartidoCompetencia partido(int jornada, int dias) {
		return club.getServicioCompetencias().registrarPartido(liga, equipo, "Tigres FC", jornada, 1, true, "Estadio",
				base.plusDays(dias));
	}

	private void jugar(PartidoCompetencia p, int amarillas, boolean roja) {
		for (Socio s : nomina) {
			if (s == jugador) {
				sp.registrarEstadisticaFutbolCompetencia(p, s, 0, 0, amarillas, roja);
			} else {
				sp.registrarEstadisticaFutbolCompetencia(p, s, 0, 0, 0, false);
			}
		}
		club.getServicioCompetencias().registrarResultado(p, 1, 0);
	}

	// Juega el partido sin el jugador observado (cumple suspensión)
	private void jugarSin(PartidoCompetencia p) {
		for (Socio s : nomina) {
			if (s != jugador) {
				sp.registrarEstadisticaFutbolCompetencia(p, s, 0, 0, 0, false);
			}
		}
		club.getServicioCompetencias().registrarResultado(p, 1, 0);
	}

	@Test
	void sinTarjetasNoHaySuspension() {
		PartidoCompetencia p1 = partido(1, 0);
		PartidoCompetencia p2 = partido(2, 7);
		jugar(p1, 0, false);

		assertFalse(sp.estaSuspendidoEnCompetencia(p2, jugador));
	}

	@Test
	void unaAmarillaNoSuspende() {
		PartidoCompetencia p1 = partido(1, 0);
		PartidoCompetencia p2 = partido(2, 7);
		jugar(p1, 1, false);

		assertFalse(sp.estaSuspendidoEnCompetencia(p2, jugador));
	}

	@Test
	void dosAmarillasAcumuladasEnDosPartidosSuspenden() {
		PartidoCompetencia p1 = partido(1, 0);
		PartidoCompetencia p2 = partido(2, 7);
		PartidoCompetencia p3 = partido(3, 14);

		jugar(p1, 1, false);
		assertFalse(sp.estaSuspendidoEnCompetencia(p2, jugador));

		jugar(p2, 1, false);
		assertTrue(sp.estaSuspendidoEnCompetencia(p3, jugador));
	}

	@Test
	void dosAmarillasEnUnMismoPartidoSuspendenElSiguiente() {
		PartidoCompetencia p1 = partido(1, 0);
		PartidoCompetencia p2 = partido(2, 7);
		jugar(p1, 2, false);

		assertTrue(sp.estaSuspendidoEnCompetencia(p2, jugador));
	}

	@Test
	void rojaSuspendeElSiguientePartido() {
		PartidoCompetencia p1 = partido(1, 0);
		PartidoCompetencia p2 = partido(2, 7);
		jugar(p1, 0, true);

		assertTrue(sp.estaSuspendidoEnCompetencia(p2, jugador));
	}

	@Test
	void jugadorSuspendidoNoPuedeRegistrarseEnElPartido() {
		PartidoCompetencia p1 = partido(1, 0);
		PartidoCompetencia p2 = partido(2, 7);
		jugar(p1, 0, true);

		assertThrows(ReglaDeNegocioException.class,
				() -> sp.registrarEstadisticaFutbolCompetencia(p2, jugador, 0, 0, 0, false));
	}

	@Test
	void laSuspensionSeCumpleEnElSiguientePartidoJugado() {
		PartidoCompetencia p1 = partido(1, 0);
		PartidoCompetencia p2 = partido(2, 7);
		PartidoCompetencia p3 = partido(3, 14);

		jugar(p1, 0, true);
		jugarSin(p2);

		assertFalse(sp.estaSuspendidoEnCompetencia(p3, jugador));
	}

	@Test
	void trasCumplirSuspensionLasAmarillasVuelvenACero() {
		PartidoCompetencia p1 = partido(1, 0);
		PartidoCompetencia p2 = partido(2, 7);
		PartidoCompetencia p3 = partido(3, 14);
		PartidoCompetencia p4 = partido(4, 21);

		jugar(p1, 2, false);
		jugarSin(p2);
		jugar(p3, 1, false);

		assertFalse(sp.estaSuspendidoEnCompetencia(p4, jugador));
	}

	@Test
	void laSuspensionNoSeTrasladaAOtraCompetencia() {
		PartidoCompetencia p1 = partido(1, 0);
		jugar(p1, 0, true);

		Competencia copa = club.getServicioCompetencias().registrarCompetencia("Copa", "Federacion", "2026", futbol,
				Categoria.MAYORES);
		club.getServicioCompetencias().inscribirEquipo(copa, equipo, nomina);
		club.getServicioCompetencias().registrarRival(copa, "Tigres FC");
		club.getServicioCompetencias().definirFase(copa, 1, "Grupos", TipoFase.LIGA, 4);
		PartidoCompetencia enCopa = club.getServicioCompetencias().registrarPartido(copa, equipo, "Tigres FC", 1, 1,
				true, "Estadio", base.plusDays(7));

		assertFalse(sp.estaSuspendidoEnCompetencia(enCopa, jugador));
	}

	@Test
	void laSuspensionSoloAfectaAlJugadorSancionado() {
		PartidoCompetencia p1 = partido(1, 0);
		PartidoCompetencia p2 = partido(2, 7);
		jugar(p1, 0, true);

		assertFalse(sp.estaSuspendidoEnCompetencia(p2, nomina.get(1)));
	}

	@Test
	void deporteSinTarjetasNuncaSuspende() {
		Deporte basket = new Deporte("BASKET", 5, 2, 1, 0, false, false, false);
		club.getServicioConjunto().registrarDeporte(basket);
		Equipo eb = club.getServicioConjunto().crearEquipo("Cestas", basket, Categoria.MAYORES, 20);
		List<Socio> nb = new ArrayList<>();
		for (int i = 1; i <= 5; i++) {
			Socio s = new Socio("b" + i, "b" + i, Usuario.hash("1234"), LocalDate.of(2000, 1, 1));
			club.registrarUsuario(s);
			club.getServicioConjunto().inscribirJugador(eb, s, Posicion.BASE, i);
			nb.add(s);
		}
		Competencia cb = club.getServicioCompetencias().registrarCompetencia("Liga Basket", "Federacion", "2026",
				basket, Categoria.MAYORES);
		club.getServicioCompetencias().inscribirEquipo(cb, eb, nb);
		club.getServicioCompetencias().registrarRival(cb, "Tigres FC");
		club.getServicioCompetencias().definirFase(cb, 1, "Fase regular", TipoFase.LIGA, 4);
		PartidoCompetencia pb = club.getServicioCompetencias().registrarPartido(cb, eb, "Tigres FC", 1, 1, true,
				"Coliseo", base);

		assertFalse(sp.estaSuspendidoEnCompetencia(pb, nb.get(0)));
	}

	@Test
	void parametrosNulosSeRechazan() {
		PartidoCompetencia p1 = partido(1, 0);

		assertThrows(ReglaDeNegocioException.class, () -> sp.estaSuspendidoEnCompetencia(null, jugador));
		assertThrows(ReglaDeNegocioException.class, () -> sp.estaSuspendidoEnCompetencia(p1, null));
		assertThrows(ReglaDeNegocioException.class,
				() -> sp.registrarEstadisticaFutbolCompetencia(null, jugador, 0, 0, 0, false));
	}

	@Test
	void persistencia_laSuspensionSobreviveAGuardarYCargar() throws IOException {
		PartidoCompetencia p1 = partido(1, 0);
		PartidoCompetencia p2 = partido(2, 7);
		jugar(p1, 0, true);

		Path carpeta = Files.createTempDirectory("tarjetas_competencia");
		club.guardar(carpeta);

		ClubSeneca cargado = new ClubSeneca();
		cargado.cargar(carpeta);

		PartidoCompetencia p2Cargado = (PartidoCompetencia) cargado.getServicioPartidos().getPartido(p2.getId());
		Socio jugadorCargado = (Socio) cargado.buscarUsuario(jugador.getLogin());

		assertTrue(cargado.getServicioPartidos().estaSuspendidoEnCompetencia(p2Cargado, jugadorCargado));
	}
}