package club.persistencia;

import java.nio.file.Path;
import java.util.ArrayList;

import club.modelo.usuarios.Administrador;
import club.modelo.usuarios.Empleado;
import club.modelo.usuarios.Entrenador;
import club.modelo.usuarios.Socio;
import club.modelo.usuarios.Usuario;
import club.servicios.ClubSeneca;
import java.time.LocalDate;
import java.util.List;

import club.modelo.usuarios.Fisioterapeuta;

public class RepositorioUsuarios {

    private static final String ARCHIVO = "usuarios.csv";

    private static final String[] ENCABEZADO = {
        "login",
        "nombre",
        "hash",
        "rol",
        "nacimiento",
        "puntos",
        "activo",
        "bebidaCaliente",
        "codigo",
        "codigoEntrenador",
        "socio"
    };

    private RepositorioUsuarios() {
    }

    public static void guardar(Path carpeta, ClubSeneca club) {
        ArrayList<String[]> filas = new ArrayList<>();

        for (Usuario usuario : club.getServicioUsuarios().listar()) {
            filas.add(crearFila(usuario));
        }

        Path archivo = carpeta.resolve(ARCHIVO);
        Csv.escribir(archivo, ENCABEZADO, filas);
    }

    private static String[] crearFila(Usuario usuario) {
        String rol;
        String nacimiento = "";
        String puntos = "0";
        String activo = "false";
        String bebidaCaliente = "false";
        String codigo = "";
        String codigoEntrenador = "";
        String loginSocio = "";

        if (usuario instanceof Socio socio) {
            rol = "Socio";

            if (socio.getFechaNacimiento() != null) {
                nacimiento = socio.getFechaNacimiento().toString();
            }

            puntos = String.valueOf(socio.getPuntosFidelidad());
            activo = String.valueOf(socio.isActivo());
            bebidaCaliente = String.valueOf(socio.tieneBebidaCaliente());

        } else if (usuario instanceof Empleado empleado) {
            rol = empleado.getTipoEmpleado();
            puntos = String.valueOf(empleado.getPuntosFidelidad());

            if (empleado.getCodigoDescuento() != null) {
                codigo = empleado.getCodigoDescuento();
            }

            if (empleado instanceof Entrenador entrenador) {
                codigoEntrenador = String.valueOf(entrenador.getCodigo());
            }

            if (empleado.getSocio() != null) {
                loginSocio = empleado.getSocio().getLogin();
            }

        } else if (usuario instanceof Administrador) {
            rol = "Administrador";

        } else {
            throw new IllegalArgumentException(
                "Tipo de usuario desconocido: " + usuario.getLogin()
            );
        }

        return new String[] {
            usuario.getLogin(),
            usuario.getNombre(),
            usuario.getContrasenaHash(),
            rol,
            nacimiento,
            puntos,
            activo,
            bebidaCaliente,
            codigo,
            codigoEntrenador,
            loginSocio
        };
    }
    
    public static void cargar(Path carpeta, ClubSeneca club) {
        Path archivo = carpeta.resolve(ARCHIVO);
        List<String[]> filas = Csv.leer(archivo);

        // Primero se crean las cuentas de todos los usuarios.
        for (String[] fila : filas) {
            if (fila.length != ENCABEZADO.length) {
                throw new IllegalArgumentException(
                    "Una fila de usuarios.csv tiene " + fila.length
                    + " columnas. Se esperaban " + ENCABEZADO.length + "."
                );
            }

            Usuario usuario = crearUsuario(fila);
            club.registrarUsuario(usuario);
        }

        // Después se reconstruyen los vínculos entre empleados y socios.
        for (String[] fila : filas) {
            String loginSocio = fila[10];

            if (!loginSocio.isBlank()) {
                Usuario usuario = club.buscarUsuario(fila[0]);

                if (usuario instanceof Empleado empleado) {
                    Socio socio = club.getSocio(loginSocio);
                    empleado.vincularSocio(socio);
                } else {
                    throw new IllegalArgumentException(
                        "Solo un empleado puede tener un socio vinculado. "
                        + "Revise el usuario " + fila[0] + "."
                    );
                }
            }
        }
    }

    private static Usuario crearUsuario(String[] fila) {
        String login = fila[0];
        String nombre = fila[1];
        String hash = fila[2];
        String rol = fila[3];

        if (rol.equals("Administrador")) {
            return new Administrador(login, nombre, hash);
        }

        int puntos = Integer.parseInt(fila[5]);

        if (rol.equals("Socio")) {
            LocalDate nacimiento = null;

            if (!fila[4].isBlank()) {
                nacimiento = LocalDate.parse(fila[4]);
            }

            Socio socio = new Socio(login, nombre, hash, nacimiento);
            socio.setPuntosFidelidad(puntos);
            socio.setActivo(Boolean.parseBoolean(fila[6]));
            socio.marcarBebidaCaliente(Boolean.parseBoolean(fila[7]));

            return socio;
        }

        String codigoDescuento = fila[8];
        Empleado empleado;

        if (rol.equals("Entrenador")) {
            int codigoEntrenador = Integer.parseInt(fila[9]);

            empleado = new Entrenador(
                login, nombre, hash, codigoDescuento, codigoEntrenador
            );

        } else if (rol.equals("Fisioterapeuta")) {
            empleado = new Fisioterapeuta(
                login, nombre, hash, codigoDescuento
            );

        } else if (rol.equals("Empleado")) {
            empleado = new Empleado(
                login, nombre, hash, codigoDescuento
            );

        } else {
            throw new IllegalArgumentException(
                "Rol desconocido en usuarios.csv para "
                + login + ": " + rol
            );
        }

        empleado.setPuntosFidelidad(puntos);
        return empleado;
    }
}