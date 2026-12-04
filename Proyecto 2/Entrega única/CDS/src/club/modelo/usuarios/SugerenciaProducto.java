package club.modelo.usuarios;

import club.servicios.ReglaDeNegocioException;

public class SugerenciaProducto {

    private final Empleado empleado;
    private final String nombre;
    private final String area;
    private final String tipo;
    private final String motivo;
    private String estado;

    public SugerenciaProducto(Empleado empleado, String nombre, String area,
                             String tipo, String motivo) {
        if (empleado == null) {
            throw new ReglaDeNegocioException(
                    "La sugerencia debe tener un empleado asociado."
            );
        }

        if (nombre == null || nombre.isBlank()) {
            throw new ReglaDeNegocioException("Escribe el nombre del producto.");
        }

        if (motivo == null || motivo.isBlank()) {
            throw new ReglaDeNegocioException(
                    "Explica por qué debería venderse este producto."
            );
        }

        boolean esArticulo = "Tienda".equals(area) && "Artículo".equals(tipo);
        boolean esProductoCafeteria = "Cafetería".equals(area)
                && ("Bebida".equals(tipo) || "Snack".equals(tipo));

        if (!esArticulo && !esProductoCafeteria) {
            throw new ReglaDeNegocioException(
                    "El tipo de producto debe corresponder al área comercial."
            );
        }

        this.empleado = empleado;
        this.nombre = nombre.strip();
        this.area = area;
        this.tipo = tipo;
        this.motivo = motivo.strip();
        this.estado = "Pendiente";
    }

    public void resolver(boolean aprobar) {
        if (!"Pendiente".equals(estado)) {
            throw new ReglaDeNegocioException("Esta sugerencia ya fue revisada.");
        }

        if (aprobar) {
            estado = "Aprobada";
        } else {
            estado = "Rechazada";
        }
    }

    public Empleado getEmpleado() {
        return empleado;
    }

    public String getNombre() {
        return nombre;
    }

    public String getArea() {
        return area;
    }

    public String getTipo() {
        return tipo;
    }

    public String getMotivo() {
        return motivo;
    }

    public String getEstado() {
        return estado;
    }
}