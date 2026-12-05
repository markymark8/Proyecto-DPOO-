package club.pruebas;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import club.modelo.conjunto.Categoria;
import club.modelo.conjunto.Deporte;
import club.modelo.conjunto.Equipo;
import club.modelo.conjunto.Partido;
import club.modelo.conjunto.PartidoInterno;
import club.modelo.conjunto.Posicion;
import club.modelo.usuarios.Socio;
import club.servicios.ReglaDeNegocioException;
import club.servicios.ServicioPartidos;

public class MisPartidosTest {

    private final Deporte futbol = new Deporte("FUTBOL", 7, 3, 1, 0, true, false, true);

    private Socio socio(String login) {
        return new Socio(login, login, "hash", LocalDate.of(2000, 1, 1));
    }

    private Equipo equipo(String id) {
        return new Equipo(id, "Equipo " + id, futbol, Categoria.MAYORES, 20);
    }

    @Test
    public void partidoProgramadoEsDeLosIntegrantesActivosDeAmbosEquipos() {
        ServicioPartidos servicio = new ServicioPartidos();
        Equipo a = equipo("EQ-001");
        Equipo b = equipo("EQ-002");
        Socio ana = socio("ana");
        Socio beto = socio("beto");
        Socio carla = socio("carla");
        a.agregarIntegrante(ana, Posicion.DELANTERO, 9);
        b.agregarIntegrante(beto, Posicion.DELANTERO, 9);

        servicio.agregarPartidoCargado(new PartidoInterno("PT-001", a, b, LocalDate.now().plusDays(3)));

        assertEquals(1, servicio.getPartidosDe(ana).size());
        assertEquals(1, servicio.getPartidosDe(beto).size());
        assertTrue(servicio.getPartidosDe(carla).isEmpty());
    }

    @Test
    public void partidoJugadoSoloEsDeQuienTieneEstadistica() {
        ServicioPartidos servicio = new ServicioPartidos();
        Equipo a = equipo("EQ-001");
        Equipo b = equipo("EQ-002");
        Socio ana = socio("ana");
        Socio dani = socio("dani");
        a.agregarIntegrante(ana, Posicion.DELANTERO, 9);
        a.agregarIntegrante(dani, Posicion.DEFENSA, 4);

        PartidoInterno partido = new PartidoInterno("PT-001", a, b, LocalDate.now());
        servicio.agregarPartidoCargado(partido);
        servicio.registrarEstadisticaFutbol(partido, ana, 1, 0);
        partido.cerrar(1, 0);

        assertEquals(1, servicio.getPartidosDe(ana).size());
        assertTrue(servicio.getPartidosDe(dani).isEmpty());
    }

    @Test
    public void partidosQuedanOrdenadosPorFecha() {
        ServicioPartidos servicio = new ServicioPartidos();
        Equipo a = equipo("EQ-001");
        Equipo b = equipo("EQ-002");
        Socio ana = socio("ana");
        a.agregarIntegrante(ana, Posicion.DELANTERO, 9);

        servicio.agregarPartidoCargado(new PartidoInterno("PT-001", a, b, LocalDate.now().plusDays(10)));
        servicio.agregarPartidoCargado(new PartidoInterno("PT-002", a, b, LocalDate.now().plusDays(2)));

        List<Partido> lista = servicio.getPartidosDe(ana);

        assertEquals(2, lista.size());
        assertEquals("PT-002", lista.get(0).getId());
        assertEquals("PT-001", lista.get(1).getId());
    }

    @Test
    public void socioNuloNoEsValido() {
        ServicioPartidos servicio = new ServicioPartidos();

        assertThrows(ReglaDeNegocioException.class, () -> servicio.getPartidosDe(null));
    }
}