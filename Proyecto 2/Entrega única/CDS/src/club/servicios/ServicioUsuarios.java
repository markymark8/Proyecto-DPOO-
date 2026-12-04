package club.servicios;

import java.util.ArrayList;
import java.util.LinkedHashMap;

import club.modelo.usuarios.Empleado;
import club.modelo.usuarios.Usuario;

public class ServicioUsuarios {

    private final LinkedHashMap<String, Usuario> usuarios;

    public ServicioUsuarios() {
        usuarios = new LinkedHashMap<>();
    }

    public void registrar(Usuario usuario) {
        if (usuario == null) {
            throw new ReglaDeNegocioException(
                "El usuario no puede ser nulo."
            );
        }

        String login = usuario.getLogin();

        if (login == null || login.isBlank()) {
            throw new ReglaDeNegocioException(
                "El login del usuario no puede estar vacío."
            );
        }

        if (usuarios.containsKey(login)) {
            throw new ReglaDeNegocioException(
                "Ya existe un usuario con el login " + login + "."
            );
        }

        usuarios.put(login, usuario);
    }

    public Usuario buscar(String login) {
        return usuarios.get(login);
    }

    public Usuario autenticar(String login, String clave) {
        Usuario usuario = buscar(login);

        if (usuario == null || clave == null
                || !usuario.verificarContrasena(clave)) {
            throw new ReglaDeNegocioException(
                "Usuario o contraseña incorrectos."
            );
        }

        return usuario;
    }

    public ArrayList<Usuario> listar() {
        return new ArrayList<>(usuarios.values());
    }

    public ArrayList<Empleado> empleados() {
        ArrayList<Empleado> empleados = new ArrayList<>();

        for (Usuario usuario : usuarios.values()) {
            if (usuario instanceof Empleado empleado) {
                empleados.add(empleado);
            }
        }

        return empleados;
    }
}