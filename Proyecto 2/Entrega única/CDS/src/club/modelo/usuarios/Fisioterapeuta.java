package club.modelo.usuarios;

public class Fisioterapeuta extends Empleado {

    public Fisioterapeuta(String login, String nombre, String contrasenaHash, String codigoDescuento) {
        super(login, nombre, contrasenaHash, codigoDescuento);
    }
    
    @Override
    public String getTipoEmpleado() {
        return "Fisioterapeuta";
    }
}
