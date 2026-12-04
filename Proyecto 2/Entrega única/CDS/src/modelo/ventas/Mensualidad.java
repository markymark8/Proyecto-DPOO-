package modelo.ventas;

import java.time.LocalDate;
import java.time.YearMonth;

import club.modelo.usuarios.Socio;
import club.servicios.ReglaDeNegocioException;

public class Mensualidad {

    private final Socio socio;
    private final YearMonth periodo;
    private final LocalDate fechaPago;
    private final double totalPagado;
    private final double valorImpuesto;

    public Mensualidad(Socio socio, YearMonth periodo, LocalDate fechaPago,
                       double totalPagado, double valorImpuesto) {

        if (socio == null || periodo == null || fechaPago == null) {
            throw new ReglaDeNegocioException(
                    "Indica el socio, el período y la fecha del pago."
            );
        }

        if (!Double.isFinite(totalPagado) || totalPagado <= 0) {
            throw new ReglaDeNegocioException(
                    "El total pagado debe ser un valor positivo."
            );
        }

        if (!Double.isFinite(valorImpuesto)
                || valorImpuesto < 0 || valorImpuesto > totalPagado) {
            throw new ReglaDeNegocioException(
                    "El impuesto debe estar entre cero y el total pagado."
            );
        }

        this.socio = socio;
        this.periodo = periodo;
        this.fechaPago = fechaPago;
        this.totalPagado = totalPagado;
        this.valorImpuesto = valorImpuesto;
    }

    public double calcularIngresoNeto() {
        return totalPagado - valorImpuesto;
    }

    public Socio getSocio() {
        return socio;
    }

    public YearMonth getPeriodo() {
        return periodo;
    }

    public LocalDate getFechaPago() {
        return fechaPago;
    }

    public double getTotalPagado() {
        return totalPagado;
    }

    public double getValorImpuesto() {
        return valorImpuesto;
    }
}