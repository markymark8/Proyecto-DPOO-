package club.gui.individual;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.axis.NumberAxis;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.data.category.DefaultCategoryDataset;

import club.gui.PanelModulo;
import club.gui.VentanaPrincipal;
import club.modelo.individual.*;
import club.modelo.usuarios.Administrador;
import club.modelo.usuarios.Socio;
import club.modelo.usuarios.Usuario;
import club.servicios.ClubSeneca;
import club.servicios.ReglaDeNegocioException;
import club.servicios.ServicioIndividual;

x
public class PanelIndividual extends PanelModulo {

    private static final long serialVersionUID = 1L;

    private final ServicioIndividual servicio;

    public PanelIndividual(ClubSeneca club, Usuario usuario, VentanaPrincipal ventana) {

        super("DEPORTES INDIVIDUALES", club, usuario, ventana);
        this.servicio = club.getServicioIndividual();

        JTabbedPane pestanas = new JTabbedPane();

        if (usuario instanceof Administrador) {
            pestanas.addTab("Instalaciones", instalaciones());
            pestanas.addTab("Partidos", partidos(null));
        } else if (usuario instanceof Socio) {
            Socio socio = (Socio) usuario;
            pestanas.addTab("Mi academia", miAcademia(socio));
            pestanas.addTab("Reservas", reservas(socio));
            pestanas.addTab("Partidos", partidos(socio));
            pestanas.addTab("Ranking", ranking(socio));
        }
        setContenido(pestanas);
    }

   
    static class Lista<T> extends JPanel {
        private static final long serialVersionUID = 1L;
        final DefaultTableModel modelo;
        final JTable tabla;
        final JPanel botones = new JPanel(new FlowLayout(FlowLayout.LEFT));
        final List<T> datos = new ArrayList<>();
        final Supplier<List<T>> fuente;
        final Function<T, Object[]> fila;

        Lista(String[] columnas, Supplier<List<T>> fuente, Function<T, Object[]> fila) {
            super(new BorderLayout(8, 8));
            this.fuente = fuente;
            this.fila = fila;
            modelo = new DefaultTableModel(columnas, 0) {
                private static final long serialVersionUID = 1L;

                @Override
                public boolean isCellEditable(int f, int c) {
                    return false;
                }
            };
            tabla = new JTable(modelo);
            add(new JScrollPane(tabla), BorderLayout.CENTER);
            add(botones, BorderLayout.SOUTH);
            recargar();
        }

        void recargar() {
            modelo.setRowCount(0);
            datos.clear();
            datos.addAll(fuente.get());
            for (T t : datos) {
                modelo.addRow(fila.apply(t));
            }
        }

        
        void boton(String texto, Runnable accion) {
            JButton b = new JButton(texto);
            b.addActionListener(e -> {
                try {
                    accion.run();
                } catch (ReglaDeNegocioException | IllegalArgumentException ex) {
                    JOptionPane.showMessageDialog(this, ex.getMessage(), "No se pudo completar", JOptionPane.WARNING_MESSAGE);
                } catch (DateTimeException ex) {
                    JOptionPane.showMessageDialog(this, "Fecha u hora inválida (use aaaa-mm-dd y HH:mm)",
                            "No se pudo completar", JOptionPane.WARNING_MESSAGE);
                }
                recargar();
            });
            botones.add(b);
        }

        T seleccionado() {
            int f = tabla.getSelectedRow();
            if (f < 0) {
                throw new ReglaDeNegocioException("Seleccione una fila de la tabla");
            }
            return datos.get(f);
        }
    }

    
    static boolean formulario(java.awt.Component padre, String titulo, Object... etiquetasYCampos) {
        JPanel panel = new JPanel(new GridLayout(0, 2, 6, 6));
        for (int i = 0; i < etiquetasYCampos.length; i += 2) {
            panel.add(new JLabel((String) etiquetasYCampos[i]));
            panel.add((JComponent) etiquetasYCampos[i + 1]);
        }
        return JOptionPane.showConfirmDialog(padre, panel, titulo, JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION;
    }

    static void aviso(java.awt.Component padre, String mensaje) {
        JOptionPane.showMessageDialog(padre, mensaje, "Deportes individuales", JOptionPane.INFORMATION_MESSAGE);
    }

    private BloqueHorario bloque(JTextField fecha, JTextField inicio, JTextField fin) {
        return new BloqueHorario(LocalDate.parse(fecha.getText().trim()), LocalTime.parse(inicio.getText().trim()),
                LocalTime.parse(fin.getText().trim()));
    }

    private int entero(JTextField campo) {
        return Integer.parseInt(campo.getText().trim());
    }

    private List<Socio> socios(String logins) {
        List<Socio> lista = new ArrayList<>();
        for (String login : logins.split(",")) {
            Usuario u = club.buscarUsuario(login.trim());
            if (!(u instanceof Socio)) {
                throw new ReglaDeNegocioException("No existe el socio '" + login.trim() + "'");
            }
            lista.add((Socio) u);
        }
        return lista;
    }

    private JComboBox<String> comboInstalaciones(List<Instalacion> lista) {
        JComboBox<String> combo = new JComboBox<>();
        for (Instalacion i : lista) {
            combo.addItem(i.getNombre() + " (" + i.getDisciplina() + ")");
        }
        return combo;
    }

    private List<Instalacion> habilitadas() {
        List<Instalacion> lista = new ArrayList<>();
        for (Instalacion i : servicio.getInstalaciones()) {
            if (i.isHabilitada()) {
                lista.add(i);
            }
        }
        return lista;
    }

    private static String logins(List<Socio> socios) {
        StringBuilder sb = new StringBuilder();
        for (Socio s : socios) {
            sb.append(sb.length() == 0 ? "" : ", ").append(s.getLogin());
        }
        return sb.toString();
    }

   

    private JPanel miAcademia(Socio socio) {

        Lista<InscripcionAcademia> lista = new Lista<>(
                new String[] { "Disciplina", "Nivel", "Puntaje ranking", "Partidos jugados" },
                () -> servicio.getInscripcionesDe(socio),
                i -> new Object[] { i.getAcademia().getDisciplina(), i.getNivel(), i.getPuntajeRanking(),
                        i.getHistorial().size() });

        lista.boton("Inscribirme a una academia", () -> {
            JComboBox<Disciplina> combo = new JComboBox<>();
            for (Academia a : servicio.getAcademias()) {
                if (!a.estaInscrito(socio)) {
                    combo.addItem(a.getDisciplina());
                }
            }
            if (combo.getItemCount() == 0) {
                throw new ReglaDeNegocioException("Ya estás inscrito en todas las academias");
            }
            if (formulario(this, "Inscribirme (nivel inicial: principiante)", "Disciplina:", combo)) {
                servicio.inscribirEnAcademia(socio, (Disciplina) combo.getSelectedItem());
            }
        });
        return lista;
    }

    private JPanel reservas(Socio socio) {

        Lista<Reserva> lista = new Lista<>(new String[] { "ID", "Instalación", "Fecha", "Horario", "Tipo", "Estado" },
                () -> {
                    List<Reserva> todas = new ArrayList<>(servicio.getReservasDe(socio));
                    for (PartidoPractica p : servicio.getPartidosDe(socio)) {
                        if (!todas.contains(p)) {
                            todas.add(p);
                        }
                    }
                    return todas;
                },
                r -> new Object[] { r.getId(), r.getInstalacion().getNombre(), r.getBloque().getFecha(),
                        r.getBloque().getHoraInicio() + "-" + r.getBloque().getHoraFin(),
                        r instanceof PartidoPractica ? "Partido" : "Reserva", r.getEstado() });

        lista.boton("Reservar", () -> {
            List<Instalacion> opciones = habilitadas();
            JComboBox<String> inst = comboInstalaciones(opciones);
            JTextField fecha = new JTextField(LocalDate.now().plusDays(1).toString());
            JTextField inicio = new JTextField("16:00");
            JTextField fin = new JTextField("17:00");
            JTextField jugadores = new JTextField("2");
            JComboBox<Modalidad> modalidad = new JComboBox<>(Modalidad.values());
            if (formulario(this, "Reservar instalación", "Instalación:", inst, "Fecha (aaaa-mm-dd):", fecha,
                    "Hora inicio (HH:mm):", inicio, "Hora fin (HH:mm):", fin, "Jugadores:", jugadores, "Modalidad:",
                    modalidad)) {
                Reserva r = servicio.reservar(socio, opciones.get(inst.getSelectedIndex()), bloque(fecha, inicio, fin),
                        entero(jugadores), (Modalidad) modalidad.getSelectedItem());
                aviso(this, "Reserva #" + r.getId() + " confirmada.");
            }
        });
        lista.boton("Cancelar reserva", () -> servicio.cancelarReserva(socio, lista.seleccionado()));
        lista.boton("Registrar ingreso", () -> {
            servicio.registrarIngreso(socio, lista.seleccionado(), LocalDateTime.now());
            aviso(this, "Ingreso registrado.");
        });
        return lista;
    }

    private JPanel ranking(Socio socio) {

        JPanel panel = new JPanel(new BorderLayout(8, 8));

        List<Disciplina> mias = new ArrayList<>();
        for (InscripcionAcademia i : servicio.getInscripcionesDe(socio)) {
            mias.add(i.getAcademia().getDisciplina());
        }
        if (mias.isEmpty()) {
            panel.add(new JLabel("Todavía no estás inscrito en ninguna academia.", JLabel.CENTER));
            return panel;
        }

        JComboBox<Disciplina> combo = new JComboBox<>(mias.toArray(new Disciplina[0]));
        Lista<InscripcionAcademia> tabla = new Lista<>(new String[] { "Jugador", "Nivel", "Puntaje" },
                () -> servicio.getRankingDeDisciplina((Disciplina) combo.getSelectedItem()),
                i -> new Object[] { i.getSocio().getLogin() + (i.getSocio() == socio ? " (yo)" : ""), i.getNivel(),
                        i.getPuntajeRanking() });
        JPanel grafica = new JPanel(new BorderLayout());

        Runnable actualizar = () -> {
            tabla.recargar();
            InscripcionAcademia mia = servicio.getAcademia((Disciplina) combo.getSelectedItem())
                    .getInscripcionDe(socio);
            DefaultCategoryDataset datos = new DefaultCategoryDataset();
            List<RegistroRanking> historial = mia.getHistorial();
            datos.addValue(historial.isEmpty() ? mia.getPuntajeRanking() : historial.get(0).getPuntajeAnterior(),
                    "Puntaje", "Inicio");
            int n = 1;
            for (RegistroRanking r : historial) {
                datos.addValue(r.getPuntajeNuevo(), "Puntaje", "p" + n++);
            }
            JFreeChart chart = ChartFactory.createLineChart("Evolución de mi puntaje", "Partido", "Puntaje", datos,
                    PlotOrientation.VERTICAL, false, true, false);
            NumberAxis eje = (NumberAxis) chart.getCategoryPlot().getRangeAxis();
            eje.setAutoRangeIncludesZero(false);
            eje.setAutoRangeMinimumSize(100);
            eje.setStandardTickUnits(NumberAxis.createIntegerTickUnits());
            grafica.removeAll();
            grafica.add(new ChartPanel(chart));
            grafica.revalidate();
        };
        combo.addActionListener(e -> actualizar.run());
        actualizar.run();

        JPanel arriba = new JPanel(new FlowLayout(FlowLayout.LEFT));
        arriba.add(new JLabel("Disciplina:"));
        arriba.add(combo);

        JPanel centro = new JPanel(new GridLayout(1, 2, 8, 0));
        centro.add(tabla);
        centro.add(grafica);

        panel.add(arriba, BorderLayout.NORTH);
        panel.add(centro, BorderLayout.CENTER);
        return panel;
    }
//xx
    
    private JPanel partidos(Socio socio) {

        Lista<PartidoPractica> lista = new Lista<>(
                new String[] { "ID", "Fecha", "Instalación", "Lado A", "Lado B", "Estado" },
                () -> socio == null ? servicio.getHistorialPartidosPractica() : servicio.getPartidosDe(socio),
                p -> new Object[] { p.getId(), p.getBloque().getFecha(), p.getInstalacion().getNombre(),
                        logins(p.getLadoA()), logins(p.getLadoB()), p.isJugado() ? "Jugado" : p.getEstado() });

        if (socio != null) {
            lista.boton("Programar partido", () -> {
                List<Instalacion> opciones = habilitadas();
                JComboBox<String> inst = comboInstalaciones(opciones);
                JTextField fecha = new JTextField(LocalDate.now().plusDays(1).toString());
                JTextField inicio = new JTextField("10:00");
                JTextField fin = new JTextField("11:00");
                JTextField ladoA = new JTextField(socio.getLogin());
                JTextField ladoB = new JTextField();
                if (formulario(this, "Programar partido de práctica", "Instalación:", inst, "Fecha (aaaa-mm-dd):",
                        fecha, "Hora inicio (HH:mm):", inicio, "Hora fin (HH:mm):", fin, "Lado A (logins, coma):",
                        ladoA, "Lado B (logins, coma):", ladoB)) {
                    PartidoPractica p = servicio.programarPartido(socio, opciones.get(inst.getSelectedIndex()),
                            bloque(fecha, inicio, fin), socios(ladoA.getText()), socios(ladoB.getText()));
                    aviso(this, "Partido programado con ID " + p.getId() + ".");
                }
            });
        } else {
            lista.boton("Registrar resultado", () -> {
                PartidoPractica p = lista.seleccionado();
                List<Socio> jugadores = new ArrayList<>(p.getLadoA());
                jugadores.addAll(p.getLadoB());
                List<JTextField> sets = new ArrayList<>();
                List<Object> campos = new ArrayList<>();
                for (Socio s : jugadores) {
                    JTextField campo = new JTextField("0");
                    sets.add(campo);
                    campos.add("Sets de " + s.getLogin() + ":");
                    campos.add(campo);
                }
                if (formulario(this, "Resultado del partido " + p.getId(), campos.toArray())) {
                    boolean mesa = p.getInstalacion().getDisciplina().equals(Disciplina.TENIS_DE_MESA.name());
                    List<EstadisticaIndividual> estadisticas = new ArrayList<>();
                    for (int i = 0; i < jugadores.size(); i++) {
                        int s = entero(sets.get(i));
                        estadisticas.add(mesa ? new EstadisticaTenisDeMesa(jugadores.get(i), p, s, 0)
                                : new EstadisticaTenisPadel(jugadores.get(i), p, s, 0, 0, 0));
                    }
                    servicio.registrarResultado(p, estadisticas);
                    StringBuilder sb = new StringBuilder("Resultado registrado. Ranking:");
                    for (RegistroRanking r : p.getRegistros()) {
                        sb.append("\n").append(r.getSocio().getLogin()).append(": ").append(r.getPuntajeAnterior())
                                .append(" -> ").append(r.getPuntajeNuevo());
                    }
                    aviso(this, sb.toString());
                }
            });
        }
        return lista;
    }

    

    private JPanel instalaciones() {

        Lista<Instalacion> lista = new Lista<>(
                new String[] { "Código", "Nombre", "Disciplina", "Capacidad", "Techada", "Estado" },
                servicio::getInstalaciones,
                i -> new Object[] { i.getCodigo(), i.getNombre(), i.getDisciplina(), i.getCapacidad(),
                        i.isTechada() ? "Sí" : "No", i.isHabilitada() ? "Habilitada" : "Deshabilitada" });

        lista.boton("Registrar instalación", () -> {
            JTextField codigo = new JTextField(String.valueOf(servicio.getInstalaciones().size() + 1));
            JTextField nombre = new JTextField();
            JComboBox<Disciplina> disciplina = new JComboBox<>(Disciplina.values());
            JTextField capacidad = new JTextField("2");
            javax.swing.JCheckBox techada = new javax.swing.JCheckBox("Techada");
            if (formulario(this, "Registrar instalación", "Código:", codigo, "Nombre:", nombre, "Disciplina:",
                    disciplina, "Capacidad (2 o 4):", capacidad, "", techada)) {
                servicio.registrarInstalacion(entero(codigo), nombre.getText().trim(),
                        ((Disciplina) disciplina.getSelectedItem()).name(), entero(capacidad), techada.isSelected());
            }
        });
        lista.boton("Habilitar / deshabilitar", () -> {
            Instalacion i = lista.seleccionado();
            servicio.habilitarInstalacion(i, !i.isHabilitada());
        });
        return lista;
    }
}
