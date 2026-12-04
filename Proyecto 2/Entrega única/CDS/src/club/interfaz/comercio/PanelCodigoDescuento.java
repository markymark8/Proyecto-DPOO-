package club.interfaz.comercio;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;

import club.modelo.usuarios.Comprador;
import club.modelo.usuarios.Empleado;
import club.modelo.usuarios.Socio;

public class PanelCodigoDescuento extends JPanel {

    public PanelCodigoDescuento(Comprador comprador) {
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        JLabel titulo = new JLabel("Mi código de descuento");
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 22f));
        add(titulo, BorderLayout.NORTH);

        String codigo = obtenerCodigo(comprador);
        boolean tieneCodigo = codigo != null && !codigo.isBlank();

        JLabel etiquetaCodigo = new JLabel();
        etiquetaCodigo.setFont(etiquetaCodigo.getFont().deriveFont(Font.BOLD, 26f));

        if (tieneCodigo) {
            etiquetaCodigo.setText(codigo);
        } else {
            etiquetaCodigo.setText("Sin código vinculado");
        }

        JButton botonCopiar = new JButton("Copiar código");
        botonCopiar.setEnabled(tieneCodigo);

        JLabel mensaje = new JLabel();

        if (comprador instanceof Empleado) {
            mensaje.setText(
                "Tu descuento en tienda es del 15 %. Comparte tu código para que un socio reciba el 8 %."
            );
        } else {
            mensaje.setText(
                "Ingresa el código compartido en el resumen de tienda para aplicar el 8 %."
            );
        }

        botonCopiar.addActionListener(evento -> {
            StringSelection texto = new StringSelection(codigo);

            try {
                Toolkit.getDefaultToolkit().getSystemClipboard()
                       .setContents(texto, null);
                mensaje.setText("Código copiado.");
            } catch (IllegalStateException e) {
                mensaje.setText("El portapapeles está ocupado. Intenta copiarlo otra vez.");
            }
        });

        JPanel filaCodigo = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 30));
        filaCodigo.add(etiquetaCodigo);
        filaCodigo.add(botonCopiar);

        add(filaCodigo, BorderLayout.CENTER);
        add(mensaje, BorderLayout.SOUTH);
    }

    private String obtenerCodigo(Comprador comprador) {
        if (comprador instanceof Empleado empleado) {
            return empleado.getCodigoDescuento();
        }

        if (comprador instanceof Socio socio && socio.getEmpleado() != null) {
            return socio.getEmpleado().getCodigoDescuento();
        }

        return "";
    }
}