package club.servicios;

import java.time.LocalDate;

public record IngresoDiario(
        LocalDate fecha,
        double tienda,
        double cafeteria,
        double mensualidades
) {
}