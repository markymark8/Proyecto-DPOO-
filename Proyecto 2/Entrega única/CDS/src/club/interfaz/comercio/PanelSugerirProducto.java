package club.interfaz.comercio;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;

import club.modelo.usuarios.Empleado;
import club.modelo.usuarios.SugerenciaProducto;
import club.servicios.ReglaDeNegocioException;

public class PanelSugerirProducto extends JPanel {

    private static final long serialVersionUID = 1L;

    private final Empleado empleado;
    private final JTextField campoNombre;
    private final JComboBox<String> selectorArea;
    private final JComboBox<String> selectorTipo;
    private final JTextArea campoMotivo;
    private final JLabel mensajeEstado;

    public PanelSugerirProducto(Empleado empleado) {
        this.empleado = empleado;

        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        JLabel titulo = new JLabel("Sugerir producto");
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 22f));
        add(titulo, BorderLayout.NORTH);

        campoNombre = new JTextField(25);
        selectorArea = new JComboBox<>(new String[] {"Tienda", "Cafetería"});
        selectorTipo = new JComboBox<>();

        campoMotivo = new JTextArea(3, 25);
        campoMotivo.setLineWrap(true);
        campoMotivo.setWrapStyleWord(true);

        actualizarTipos();
        selectorArea.addActionListener(evento -> actualizarTipos());

        JPanel formulario = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 4, 4, 4);
        c.anchor = GridBagConstraints.FIRST_LINE_START;
        c.fill = GridBagConstraints.HORIZONTAL;

        c.gridx = 0;
        c.gridy = 0;
        formulario.add(new JLabel("Nombre del producto"), c);
        c.gridy = 1;
        formulario.add(new JLabel("Área comercial"), c);
        c.gridy = 2;
        formulario.add(new JLabel("Tipo de producto"), c);
        c.gridy = 3;
        formulario.add(new JLabel("¿Por qué debería venderse?"), c);

        c.gridx = 1;
        c.weightx = 1;
        c.gridy = 0;
        formulario.add(campoNombre, c);
        c.gridy = 1;
        formulario.add(selectorArea, c);
        c.gridy = 2;
        formulario.add(selectorTipo, c);
        c.gridy = 3;
        c.weighty = 1;
        c.fill = GridBagConstraints.BOTH;
        formulario.add(new JScrollPane(campoMotivo), c);

        add(formulario, BorderLayout.CENTER);

        JButton botonCancelar = new JButton("Cancelar");
        botonCancelar.addActionListener(evento -> {
            limpiarFormulario();
            mensajeCancelado();
        });

        JButton botonEnviar = new JButton("Enviar sugerencia");
        botonEnviar.addActionListener(evento -> enviarSugerencia());

        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        botones.add(botonCancelar);
        botones.add(botonEnviar);

        mensajeEstado = new JLabel(" ");
        JPanel inferior = new JPanel(new BorderLayout());
        inferior.add(mensajeEstado, BorderLayout.CENTER);
        inferior.add(botones, BorderLayout.SOUTH);
        add(inferior, BorderLayout.SOUTH);
    }

    private void actualizarTipos() {
        selectorTipo.removeAllItems();

        if ("Cafetería".equals(selectorArea.getSelectedItem())) {
            selectorTipo.addItem("Bebida");
            selectorTipo.addItem("Snack");
        } else {
            selectorTipo.addItem("Artículo");
        }
    }

    private void enviarSugerencia() {
        try {
            SugerenciaProducto sugerencia = new SugerenciaProducto(
                    empleado,
                    campoNombre.getText(),
                    (String) selectorArea.getSelectedItem(),
                    (String) selectorTipo.getSelectedItem(),
                    campoMotivo.getText()
            );

            empleado.agregarSugerenciaProducto(sugerencia);
            limpiarFormulario();
            mensajeEstado.setText(
                    "Sugerencia enviada: " + sugerencia.getNombre()
                    + ". Estado: " + sugerencia.getEstado() + "."
            );
        } catch (ReglaDeNegocioException e) {
            mensajeEstado.setText(e.getMessage());
        }
    }

    private void limpiarFormulario() {
        campoNombre.setText("");
        campoMotivo.setText("");
        selectorArea.setSelectedItem("Tienda");
        campoNombre.requestFocusInWindow();
    }

    private void mensajeCancelado() {
        mensajeEstado.setText("Formulario cancelado.");
    }
}