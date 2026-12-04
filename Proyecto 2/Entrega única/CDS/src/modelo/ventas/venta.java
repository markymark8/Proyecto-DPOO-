package modelo.ventas;
import java.util.Date;
import club.modelo.usuarios.Socio;
import club.modelo.usuarios.Empleado;

public class venta {
	
	private Date fecha;
	private double total;
	private double descuento;
	private double puntos;
	private Socio socio;
	private Empleado empleado;
	
	public venta(Date fecha, double total, double descuento, double puntos, Socio socio, Empleado empleado) {
		super();
		this.fecha = fecha;
		this.total = total;
		this.descuento = descuento;
		this.puntos = puntos;
		this.socio = socio;
	    this.empleado = empleado;
	}
	

public Date getFecha() {
    return fecha;
}

public double getTotal() {
    return total;
}

public double getDescuento() {
    return descuento;
}

public double getPuntos() {
    return puntos;
}

public Socio getSocio() {
    return socio;
}

public Empleado getEmpleado() {
    return empleado;
}

public void setTotal(double total) {
    if (!Double.isFinite(total) || total < 0) {
        throw new IllegalArgumentException(
            "El total no puede ser negativo ni invalido");
    }

    this.total = total;
}

public void setDescuento(double descuento) {
    if (!Double.isFinite(descuento) || descuento < 0) {
        throw new IllegalArgumentException(
            "El descuento no puede ser negativo ni invalido");
    }

    this.descuento = descuento;
}

public void setPuntos(double puntos) {
    if (!Double.isFinite(puntos) || puntos < 0) {
        throw new IllegalArgumentException(
            "Los puntos no pueden ser negativos ni invalidos");
    }

    this.puntos = puntos;
}

public void setSocio(Socio socio) {
    this.socio = socio;
}

public void setEmpleado(Empleado empleado) {
    this.empleado = empleado;
}

public record ResumenCobro(
	    String seccion,
	    double subtotal,
	    double impuesto,
	    double propina,
	    int puntosRedimidos
	) {
	}

public double calcularIngresoNeto() {
    ResumenCobro resumen = getResumenCobro();

    if (resumen == null) {
        throw new IllegalStateException("La venta no tiene resumen de cobro.");
    }

    double pagado = getTotal();
    double totalAntesDePuntos = pagado + resumen.puntosRedimidos();

    if (totalAntesDePuntos == 0) {
        return 0;
    }

    double productosConDescuento = resumen.subtotal() - getDescuento();
    double proporcionPagada = pagado / totalAntesDePuntos;

    return productosConDescuento * proporcionPagada;
}

	private ResumenCobro resumenCobro;
	
	
	protected void registrarResumenCobro(String seccion, double subtotal,
            double impuesto, double propina,
            int puntosRedimidos) {
if (resumenCobro != null) {
throw new IllegalStateException(
"Esta venta ya tiene un resumen de cobro."
);
}

resumenCobro = new ResumenCobro(
seccion, subtotal, impuesto, propina, puntosRedimidos
);
}

public ResumenCobro getResumenCobro() {
return resumenCobro;
}

public static venta restaurar(Date fecha, double totalPagado,
        double descuento, int puntosGanados,
        Socio socio, Empleado empleado,
        ResumenCobro resumen) {

venta compra = new venta(
fecha, totalPagado, descuento, puntosGanados, socio, empleado
);

compra.registrarResumenCobro(
resumen.seccion(),
resumen.subtotal(),
resumen.impuesto(),
resumen.propina(),
resumen.puntosRedimidos()
);

return compra;
}
	

}
