package club.pruebas;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import club.modelo.conjunto.*;
import club.modelo.usuarios.Socio;
import club.modelo.usuarios.Usuario;
import club.servicios.ClubSeneca;
import club.servicios.ReglaDeNegocioException;
import club.servicios.ServicioEstadisticas;
import club.servicios.ServicioPartidos;

public class ServicioEstadisticasTest {

	private ClubSeneca club;
	private Deporte futbol;
	private LocalDate fecha;
	private ServicioPartidos sp;
	private ServicioEstadisticas se;

	@BeforeEach
	void preparar() {
		club = new ClubSeneca();
		fecha = LocalDate.now().plusDays(10);
		futbol = new Deporte("FUTBOL", 7, 3, 1, 0, true, false, true);
		club.getServicioConjunto().registrarDeporte(futbol);
		sp = club.getServicioPartidos();
		se = club.getServicioEstadisticas();
	}

	private Socio socio(String login) {
		Socio s = new Socio(login, login, Usuario.hash("1234"), LocalDate.of(2000, 1, 1));
		club.registrarUsuario(s);
		return s;
	}

	private Equipo equipoConJugadores(String nombre, String prefijo, int n) {
		Equipo e = club.getServicioConjunto().crearEquipo(nombre, futbol, Categoria.MAYORES, 20);
		for (int i = 1; i <= n; i++) {
			club.getServicioConjunto().inscribirJugador(e, socio(prefijo + i), Posicion.DELANTERO, i);
		}
		return e;
	}

	private List<Socio> nomina(Equipo e, int cantidad) {
		List<Socio> lista = new ArrayList<>();
		for (int i = 0; i < cantidad; i++) {
			lista.add(e.getIntegrantesActivos().get(i).getSocio());
		}
		return lista;
	}

	// resultadosDe

	@Test
	void resultadosCuentaVictoriasEmpatesYDerrotas() {
		Equipo a = equipoConJugadores("Halcones", "a", 7);
		Equipo b = equipoConJugadores("Aguilas", "b", 7);

		sp.registrarResultado(sp.programarPartidoInterno(a, b, fecha), 2, 1);
		sp.registrarResultado(sp.programarPartidoInterno(a, b, fecha.plusDays(1)), 1, 1);
		sp.registrarResultado(sp.programarPartidoInterno(b, a, fecha.plusDays(2)), 3, 0);
		sp.registrarResultado(sp.programarPartidoInterno(a, b, fecha.plusDays(3)), 4, 0);

		assertArrayEquals(new int[] { 2, 1, 1 }, se.resultadosDe(a, null, null, null));
		assertArrayEquals(new int[] { 1, 1, 2 }, se.resultadosDe(b, null, null, null));
	}

	@Test
	void partidoProgramadoNoCuenta() {
		Equipo a = equipoConJugadores("Halcones", "a", 7);
		Equipo b = equipoConJugadores("Aguilas", "b", 7);

		sp.programarPartidoInterno(a, b, fecha);

		assertArrayEquals(new int[] { 0, 0, 0 }, se.resultadosDe(a, null, null, null));
	}

	@Test
	void equipoSinPartidosDevuelveCeros() {

		Equipo a = equipoConJugadores("Halcones", "a", 7);

		assertArrayEquals(new int[] { 0, 0, 0 }, se.resultadosDe(a, null, null, null));

		assertArrayEquals(new int[] { 0, 0 }, se.tarjetasDe(a, null, null, null));

		assertTrue(se.acumuladoPorJugador(a, null, null, null).isEmpty());
	}

	@Test
	void rangoDeFechasEsInclusivoYExcluyeLoDemas() {
		Equipo a = equipoConJugadores("Halcones", "a", 7);
		Equipo b = equipoConJugadores("Aguilas", "b", 7);

		sp.registrarResultado(sp.programarPartidoInterno(a, b, fecha), 2, 1);
		sp.registrarResultado(sp.programarPartidoInterno(a, b, fecha.plusDays(1)), 1, 1);
		sp.registrarResultado(sp.programarPartidoInterno(b, a, fecha.plusDays(2)), 3, 0);
		sp.registrarResultado(sp.programarPartidoInterno(a, b, fecha.plusDays(3)), 4, 0);

		assertArrayEquals(new int[] { 0, 1, 1 }, se.resultadosDe(a, null, fecha.plusDays(1), fecha.plusDays(2)));

		assertArrayEquals(new int[] { 1, 0, 0 }, se.resultadosDe(a, null, fecha.plusDays(3), null));

		assertArrayEquals(new int[] { 1, 0, 0 }, se.resultadosDe(a, null, null, fecha));
	}

	@Test
	void fechasInvertidasYEquipoNuloLanzanExcepcion() {
		Equipo a = equipoConJugadores("Halcones", "a", 7);

		assertThrows(ReglaDeNegocioException.class, () -> se.resultadosDe(a, null, fecha.plusDays(5), fecha));

		assertThrows(ReglaDeNegocioException.class, () -> se.resultadosDe(null, null, null, null));
	}

	@Test
	void filtroPorCompetenciaSoloContabilizaEsaCompetencia() {
		Equipo a = equipoConJugadores("Halcones", "a", 7);
		Equipo b = equipoConJugadores("Aguilas", "b", 7);

		Competencia liga = club.getServicioCompetencias().registrarCompetencia("Liga", "Federacion", "2026", futbol,
				Categoria.MAYORES);
		club.getServicioCompetencias().inscribirEquipo(liga, a, nomina(a, 7));
		club.getServicioCompetencias().registrarRival(liga, "Tigres FC");
		club.getServicioCompetencias().definirFase(liga, 1, "Fase regular", TipoFase.LIGA, 4);

		PartidoCompetencia pc = club.getServicioCompetencias().registrarPartido(liga, a, "Tigres FC", 1, 1, true,
				"Estadio", fecha);
		club.getServicioCompetencias().registrarResultado(pc, 3, 1);

		sp.registrarResultado(sp.programarPartidoInterno(b, a, fecha), 2, 0);

		assertArrayEquals(new int[] { 1, 0, 0 }, se.resultadosDe(a, liga.getId(), null, null));

		assertArrayEquals(new int[] { 1, 0, 1 }, se.resultadosDe(a, null, null, null));
	}

	@Test
	void partidoExternoNoCuentaParaNingunEquipoDelClub() {
		Equipo a = equipoConJugadores("Halcones", "a", 7);

		Competencia liga = club.getServicioCompetencias().registrarCompetencia("Liga", "Federacion", "2026", futbol,
				Categoria.MAYORES);
		club.getServicioCompetencias().registrarRival(liga, "Tigres FC");
		club.getServicioCompetencias().registrarRival(liga, "Leones FC");
		club.getServicioCompetencias().definirFase(liga, 1, "Fase regular", TipoFase.LIGA, 4);

		PartidoExterno pe = club.getServicioCompetencias().registrarPartidoExterno(liga, "Tigres FC", "Leones FC", 1, 1,
				"Estadio", fecha);
		club.getServicioCompetencias().registrarResultadoExterno(pe, 2, 1);

		assertArrayEquals(new int[] { 0, 0, 0 }, se.resultadosDe(a, null, null, null));
	}

	// acumuladoPorJugador

	@Test
	void acumuladoSumaVariosPartidosPorJugador() {
		Equipo a = equipoConJugadores("Halcones", "a", 7);
		Equipo b = equipoConJugadores("Aguilas", "b", 7);
		List<Socio> na = nomina(a, 7);

		PartidoInterno p1 = sp.programarPartidoInterno(a, b, fecha);
		sp.registrarEstadisticaFutbol(p1, na.get(0), 2, 1);
		sp.registrarEstadisticaFutbol(p1, na.get(1), 1, 0);
		sp.registrarResultado(p1, 3, 0);

		PartidoInterno p2 = sp.programarPartidoInterno(a, b, fecha.plusDays(1));
		sp.registrarEstadisticaFutbol(p2, na.get(0), 1, 2);
		sp.registrarResultado(p2, 1, 0);

		List<AcumuladoJugador> lista = se.acumuladoPorJugador(a, null, null, null);

		assertEquals(2, lista.size());
		assertEquals("a1", lista.get(0).getLogin());
		assertEquals(3, lista.get(0).getA());
		assertEquals(3, lista.get(0).getB());
		assertEquals(2, lista.get(0).getPartidos());
		assertEquals("a2", lista.get(1).getLogin());
		assertEquals(1, lista.get(1).getA());
		assertEquals(0, lista.get(1).getB());
		assertEquals(1, lista.get(1).getPartidos());
		assertTrue(se.acumuladoPorJugador(b, null, null, null).isEmpty());
	}

	// tarjetasDe

	@Test
	void tarjetasSumaAmarillasYRojas() {
		Equipo a = equipoConJugadores("Halcones", "a", 8);
		Equipo b = equipoConJugadores("Aguilas", "b", 8);
		List<Socio> na = nomina(a, 8);
		List<Socio> nb = nomina(b, 8);

		PartidoInterno p = sp.programarPartidoInterno(a, b, fecha);

		// las tarjetas se registran antes de las estadísticas
		sp.registrarTarjeta(p, na.get(0), TipoTarjeta.AMARILLA);
		sp.registrarTarjeta(p, na.get(0), TipoTarjeta.AMARILLA);
		sp.registrarTarjeta(p, na.get(1), TipoTarjeta.AMARILLA);
		sp.registrarTarjeta(p, nb.get(0), TipoTarjeta.ROJA);

		sp.registrarEstadisticaFutbol(p, na.get(0), 0, 0);
		sp.registrarEstadisticaFutbol(p, na.get(1), 0, 0);
		sp.registrarEstadisticaFutbol(p, nb.get(0), 0, 0);
		sp.registrarResultado(p, 0, 0);

		// 2 amarillas cuenta también como roja
		assertArrayEquals(new int[] { 3, 1 }, se.tarjetasDe(a, null, null, null));

		assertArrayEquals(new int[] { 0, 1 }, se.tarjetasDe(b, null, null, null));
	}
	
	@Test
	void misEstadisticasSumanSoloMisPartidosJugados() {
		Equipo a = equipoConJugadores("Halcones", "a", 7);
		Equipo b = equipoConJugadores("Aguilas", "b", 7);
		Socio yo = nomina(a, 7).get(0);
		Socio otro = nomina(a, 7).get(1);
 
		PartidoInterno p1 = sp.programarPartidoInterno(a, b, fecha);
		sp.registrarEstadisticaFutbol(p1, yo, 2, 1);
		sp.registrarEstadisticaFutbol(p1, otro, 1, 0);
		sp.registrarResultado(p1, 3, 0);
 
		PartidoInterno p2 = sp.programarPartidoInterno(b, a, fecha.plusDays(1));
		sp.registrarEstadisticaFutbol(p2, yo, 1, 0);
		sp.registrarResultado(p2, 2, 2);
 
		sp.programarPartidoInterno(a, b, fecha.plusDays(2));
 
		AcumuladoJugador mio = se.acumuladoDe(yo, null, null, null, null);
 
		assertEquals(2, mio.getPartidos());
		assertEquals(3, mio.getA());
		assertEquals(1, mio.getB());
	}
 
	@Test
	void misResultadosCuentanDesdeMiEquipoSeaLocalOVisitante() {
		Equipo a = equipoConJugadores("Halcones", "a", 7);
		Equipo b = equipoConJugadores("Aguilas", "b", 7);
		Socio yo = nomina(a, 7).get(0);
 
		PartidoInterno p1 = sp.programarPartidoInterno(a, b, fecha);
		sp.registrarEstadisticaFutbol(p1, yo, 0, 0);
		sp.registrarResultado(p1, 3, 0);
 
		PartidoInterno p2 = sp.programarPartidoInterno(b, a, fecha.plusDays(1));
		sp.registrarEstadisticaFutbol(p2, yo, 0, 0);
		sp.registrarResultado(p2, 2, 2);
 
		PartidoInterno p3 = sp.programarPartidoInterno(b, a, fecha.plusDays(2));
		sp.registrarEstadisticaFutbol(p3, yo, 0, 0);
		sp.registrarResultado(p3, 4, 1);
 
		assertArrayEquals(new int[] { 1, 1, 1 }, se.resultadosDe(yo, null, null, null, null));
	}
 
	@Test
	void misEstadisticasRespetanFiltrosDeFechaYDeporte() {
		Equipo a = equipoConJugadores("Halcones", "a", 7);
		Equipo b = equipoConJugadores("Aguilas", "b", 7);
		Socio yo = nomina(a, 7).get(0);
 
		PartidoInterno p1 = sp.programarPartidoInterno(a, b, fecha);
		sp.registrarEstadisticaFutbol(p1, yo, 1, 0);
		sp.registrarResultado(p1, 1, 0);
 
		PartidoInterno p2 = sp.programarPartidoInterno(a, b, fecha.plusDays(5));
		sp.registrarEstadisticaFutbol(p2, yo, 2, 0);
		sp.registrarResultado(p2, 2, 0);
 
		assertEquals(2, se.partidosJugadosDe(yo, null, null, null, null).size());
		assertEquals(1, se.partidosJugadosDe(yo, null, null, fecha.plusDays(1), null).size());
		assertEquals(1, se.partidosJugadosDe(yo, null, "futbol", null, fecha.plusDays(1)).size());
		assertTrue(se.partidosJugadosDe(yo, null, "BASKET", null, null).isEmpty());
		assertTrue(se.partidosJugadosDe(yo, "CP-999", null, null, null).isEmpty());
 
		assertThrows(ReglaDeNegocioException.class,
				() -> se.partidosJugadosDe(yo, null, null, fecha.plusDays(5), fecha));
	}
 
	@Test
	void misTarjetasSumanAmarillasYRojas() {
		Equipo a = equipoConJugadores("Halcones", "a", 7);
		Equipo b = equipoConJugadores("Aguilas", "b", 7);
		Socio yo = nomina(a, 7).get(0);
 
		PartidoInterno p1 = sp.programarPartidoInterno(a, b, fecha);
		sp.registrarTarjeta(p1, yo, TipoTarjeta.AMARILLA);
		sp.registrarTarjeta(p1, yo, TipoTarjeta.AMARILLA);
		sp.registrarEstadisticaFutbol(p1, yo, 0, 0);
		sp.registrarResultado(p1, 0, 0);
 
		assertArrayEquals(new int[] { 2, 1 }, se.tarjetasDe(yo, null, null, null, null));
	}
 
	@Test
	void misEstadisticasSinPartidosYSocioNulo() {
		Equipo a = equipoConJugadores("Halcones", "a", 7);
		Socio yo = nomina(a, 7).get(0);
 
		assertEquals(0, se.acumuladoDe(yo, null, null, null, null).getPartidos());
		assertArrayEquals(new int[] { 0, 0, 0 }, se.resultadosDe(yo, null, null, null, null));
		assertArrayEquals(new int[] { 0, 0 }, se.tarjetasDe(yo, null, null, null, null));
 
		assertThrows(ReglaDeNegocioException.class, () -> se.partidosJugadosDe(null, null, null, null, null));
	}

	@Test
	void partidosOrdenadosVanDelMasAntiguoAlMasReciente() {
		Equipo a = equipoConJugadores("Halcones", "a", 7);
		Equipo b = equipoConJugadores("Aguilas", "b", 7);

		sp.registrarResultado(sp.programarPartidoInterno(a, b, fecha.plusDays(5)), 1, 0);
		sp.registrarResultado(sp.programarPartidoInterno(a, b, fecha), 2, 2);
		sp.registrarResultado(sp.programarPartidoInterno(a, b, fecha.plusDays(2)), 0, 3);

		List<Partido> orden = se.partidosJugadosOrdenados(a, null, null, null);

		assertEquals(3, orden.size());
		assertEquals(fecha, orden.get(0).getFecha());
		assertEquals(fecha.plusDays(2), orden.get(1).getFecha());
		assertEquals(fecha.plusDays(5), orden.get(2).getFecha());
		assertArrayEquals(new int[] { 2, 2 }, orden.get(0).marcadorDe(a));
		assertArrayEquals(new int[] { 0, 3 }, orden.get(1).marcadorDe(a));
	}

	@Test
	void partidosOrdenadosIgnoranProgramadosYRespetanFiltros() {
		Equipo a = equipoConJugadores("Halcones", "a", 7);
		Equipo b = equipoConJugadores("Aguilas", "b", 7);

		sp.programarPartidoInterno(a, b, fecha);
		sp.registrarResultado(sp.programarPartidoInterno(a, b, fecha.plusDays(1)), 1, 0);
		sp.registrarResultado(sp.programarPartidoInterno(a, b, fecha.plusDays(9)), 1, 1);

		assertEquals(2, se.partidosJugadosOrdenados(a, null, null, null).size());
		assertEquals(1, se.partidosJugadosOrdenados(a, null, null, fecha.plusDays(3)).size());
		assertTrue(se.partidosJugadosOrdenados(a, "NO-EXISTE", null, null).isEmpty());
		assertThrows(ReglaDeNegocioException.class, () -> se.partidosJugadosOrdenados(null, null, null, null));
	}
}