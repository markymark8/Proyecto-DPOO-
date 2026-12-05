package club.gui.individual;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JTextField;

import club.gui.PanelModulo;
import club.gui.VentanaPrincipal;
import club.gui.individual.PanelIndividual.Lista;
import club.modelo.individual.BloqueHorario;
import club.modelo.individual.Disciplina;
import club.modelo.individual.EstadoAsistencia;
import club.modelo.individual.InscripcionAcademia;
import club.modelo.individual.Instalacion;
import club.modelo.individual.Nivel;
import club.modelo.individual.SesionEntrenamiento;
import club.modelo.individual.TipoSesion;
import club.modelo.usuarios.Entrenador;
import club.modelo.usuarios.Socio;
import club.modelo.usuarios.Usuario;
import club.servicios.ClubSeneca;
import club.servicios.ReglaDeNegocioException;
import club.servicios.ServicioIndividual;

public class PanelEntrenamientos extends PanelModulo {

    private static final long serialVersionUID = 1L;

    private final ServicioIndividual servicio;

    public PanelEntrenamientos(ClubSeneca club, Usuario usuario, VentanaPrincipal ventana) {

        super("ENTRENAMIENTOS", club, usuario, ventana);
        this.servicio = club.getServicioIndividual();

        if (!(usuario instanceof Entrenador)) {
            setContenido(new JLabel("Este módulo es solo para entrenadores", JLabel.CENTER));
            return;
        }
        Entrenador entrenador = (Entrenador) usuario;

        Lista<SesionEntrenamiento> lista = new Lista<>(
                new String[] { "ID", "Fecha", "Horario", "Instalación", "Tipo", "Convocados", "Estado" },
                () -> servicio.getSesionesDe(entrenador),
                s -> new Object[] { s.getId(), s.getBloque().getFecha(),
                        s.getBloque().getHoraInicio() + "-" + s.getBloque().getHoraFin(),
                        s.getInstalacion().getNombre(), s.getTipo(), s.getConvocados().size(), s.getEstado() });

        lista.boton("Planear sesión", () -> planear(lista, entrenador));
        lista.boton("Asistencia y feedback", () -> feedback(lista.seleccionado(), entrenador));
        lista.boton("Cancelar sesión", () -> servicio.cancelarReserva(entrenador, lista.seleccionado()));
        lista.boton("Asignar nivel", () -> asignarNivel(entrenador));

        setContenido(lista);
    }

    /** Un login = sesion individual; varios logins = sesion grupal pequena. */
    private void planear(Lista<SesionEntrenamiento> lista, Entrenador entrenador) {

        List<Instalacion> opciones = new ArrayList<>();
        JComboBox<String> inst = new JComboBox<>();
        for (Instalacion i : servicio.getInstalaciones()) {
            if (i.isHabilitada()) {
                opciones.add(i);
                inst.addItem(i.getNombre() + " (" + i.getDisciplina() + ")");
            }
        }
        JTextField fecha = new JTextField(LocalDate.now().plusDays(1).toString());
        JTextField inicio = new JTextField("16:00");
        JTextField fin = new JTextField("17:00");
        JTextField convocados = new JTextField();

        if (!PanelIndividual.formulario(this, "Planear sesión", "Instalación:", inst, "Fecha (aaaa-mm-dd):", fecha,
                "Hora inicio (HH:mm):", inicio, "Hora fin (HH:mm):", fin, "Convocados (logins, coma):", convocados)) {
            return;
        }

        List<Socio> socios = new ArrayList<>();
        for (String login : convocados.getText().split(",")) {
            Usuario u = club.buscarUsuario(login.trim());
            if (!(u instanceof Socio)) {
                throw new ReglaDeNegocioException("No existe el socio '" + login.trim() + "'");
            }
            socios.add((Socio) u);
        }

        SesionEntrenamiento s = servicio.planificarSesion(entrenador, opciones.get(inst.getSelectedIndex()),
                new BloqueHorario(LocalDate.parse(fecha.getText().trim()), LocalTime.parse(inicio.getText().trim()),
                        LocalTime.parse(fin.getText().trim())),
                socios.size() == 1 ? TipoSesion.INDIVIDUAL : TipoSesion.GRUPAL_PEQUENA, socios);
        PanelIndividual.aviso(this, "Sesión " + s.getId() + " planeada.");
    }

    /** Pide asistencia, nota y comentario de cada convocado que todavia no tiene feedback. */
    private void feedback(SesionEntrenamiento sesion, Entrenador entrenador) {

        boolean habiaPendientes = false;

        for (Socio socio : sesion.getConvocados()) {

            boolean registrado = sesion.getFeedbacks().stream()
                    .anyMatch(f -> f.getSocio().getLogin().equals(socio.getLogin()));
            if (registrado) {
                continue;
            }
            habiaPendientes = true;

            JComboBox<EstadoAsistencia> asistencia = new JComboBox<>(EstadoAsistencia.values());
            JTextField nota = new JTextField();
            JTextField comentario = new JTextField();

            if (!PanelIndividual.formulario(this, "Feedback de " + socio.getLogin(), "Asistencia:", asistencia,
                    "Nota (1-5, opcional):", nota, "Comentario:", comentario)) {
                return;
            }
            Integer valor = nota.getText().trim().isEmpty() ? null : Integer.parseInt(nota.getText().trim());
            servicio.registrarFeedback(entrenador, sesion, socio, (EstadoAsistencia) asistencia.getSelectedItem(),
                    valor, comentario.getText().trim());
        }

        if (!habiaPendientes) {
            PanelIndividual.aviso(this, "Todos los convocados ya tienen feedback.");
        }
    }

    private void asignarNivel(Entrenador entrenador) {

        JComboBox<Disciplina> disciplina = new JComboBox<>(Disciplina.values());
        JTextField login = new JTextField();
        JComboBox<Nivel> nivel = new JComboBox<>(Nivel.values());

        if (PanelIndividual.formulario(this, "Asignar nivel", "Disciplina:", disciplina, "Socio (login):", login,
                "Nuevo nivel:", nivel)) {

            Usuario u = club.buscarUsuario(login.getText().trim());
            Disciplina d = (Disciplina) disciplina.getSelectedItem();

            if (!(u instanceof Socio) || !servicio.getAcademia(d).estaInscrito((Socio) u)) {
                throw new ReglaDeNegocioException("El socio no existe o no está inscrito en " + d);
            }
            servicio.asignarNivel(entrenador, (Socio) u, d, (Nivel) nivel.getSelectedItem());
            PanelIndividual.aviso(this, "Nivel asignado.");
        }
    }
}
