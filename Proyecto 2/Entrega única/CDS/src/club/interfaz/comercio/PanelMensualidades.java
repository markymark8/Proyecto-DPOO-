package club.interfaz.comercio;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;

import club.modelo.usuarios.Socio;
import club.servicios.ClubSeneca;
import club.servicios.ReglaDeNegocioException;
import modelo.ventas.Mensualidad;

public class PanelMensualidades extends JPanel {

    private static final long serialVersionUID = 1L;

    private final ClubSeneca club;
    private final JTextField campoLogin = new JTextField();
    private final JTextField campoPeriodo = new JTextField();
    private final JTextField campoFecha = new JTextField();
    private final JTextField campoTotal = new JTextField();
    private final JTextField campoImpuesto = new JTextField();
    private final JLabel mensaje = new JLabel(" ");

    public PanelMensualidades(ClubSeneca club) {
        this.club = club;

        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        add(new JLabel("Registrar pago de mensualidad"), BorderLayout.NORTH);

        LocalDate hoy = LocalDate.now();
        campoPeriodo.setText(YearMonth.from(hoy).toString());
        campoFecha.setText(hoy.toString());

        JPanel campos = new JPanel(new GridLayout(5, 2, 8, 8));
        campos.add(new JLabel("Login del socio"));
        campos.add(campoLogin);
        campos.add(new JLabel("Período que paga (AAAA-MM)"));
        campos.add(campoPeriodo);
        campos.add(new JLabel("Fecha del pago (AAAA-MM-DD)"));
        campos.add(campoFecha);
        campos.add(new JLabel("Total recibido (pesos)"));
        campos.add(campoTotal);
        campos.add(new JLabel("Impuesto incluido (pesos)"));
        campos.add(campoImpuesto);

        JPanel centro = new JPanel(new BorderLayout());
        centro.add(campos, BorderLayout.NORTH);
        add(centro, BorderLayout.CENTER);

        JButton botonRegistrar = new JButton("Registrar pago");
        botonRegistrar.addActionListener(evento -> registrarPago());

        JPanel inferior = new JPanel(new BorderLayout(8, 8));
        inferior.add(mensaje, BorderLayout.CENTER);
        inferior.add(botonRegistrar, BorderLayout.SOUTH);
        add(inferior, BorderLayout.SOUTH);
    }

    private void registrarPago() {
        String login = campoLogin.getText().strip();

        if (login.isEmpty()) {
            mensaje.setText("Escribe el login del socio.");
            return;
        }

        try {
            Socio socio = club.getSocio(login);
            if (socio == null) {
                mensaje.setText("No se encontró un socio con ese login.");
                return;
            }

            YearMonth periodo = YearMonth.parse(campoPeriodo.getText().strip());
            LocalDate fecha = LocalDate.parse(campoFecha.getText().strip());
            double total = leerPesos(campoTotal.getText());
            double impuesto = leerPesos(campoImpuesto.getText());

            Mensualidad pago = new Mensualidad(socio, periodo, fecha, total, impuesto);
            club.getServicioComercio().registrarMensualidad(pago);

            mensaje.setText(String.format(
                    java.util.Locale.forLanguageTag("es-CO"),
                    "Pago registrado para %s. Ingreso neto: $%,.2f",
                    socio.getNombre(), pago.calcularIngresoNeto()
            ));

            campoTotal.setText("");
            campoImpuesto.setText("");

        } catch (DateTimeParseException e) {
            mensaje.setText("Revisa el período (AAAA-MM) y la fecha (AAAA-MM-DD).");
        } catch (NumberFormatException e) {
            mensaje.setText("Escribe los valores en pesos, sin puntos de miles. Ejemplo: 110000.");
        } catch (ReglaDeNegocioException e) {
            mensaje.setText(e.getMessage());
        }
    }

    private double leerPesos(String texto) {
        String valor = texto.strip();
        if (!valor.matches("[0-9]+(,[0-9]{1,2})?")) {
            throw new NumberFormatException();
        }
        return Double.parseDouble(valor.replace(',', '.'));
    }
}