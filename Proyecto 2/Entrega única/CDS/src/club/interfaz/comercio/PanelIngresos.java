package club.interfaz.comercio;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;

import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.data.category.DefaultCategoryDataset;

import club.servicios.ClubSeneca;
import club.servicios.IngresoDiario;

public class PanelIngresos extends JPanel {

    private static final long serialVersionUID = 1L;

    private final ClubSeneca club;
    private final JTextField campoInicio;
    private final DefaultCategoryDataset datos;

    public PanelIngresos(ClubSeneca club) {
        this.club = club;
        setLayout(new BorderLayout(8, 8));

        // Al abrir el panel se muestran hoy y los cuatro días anteriores.
        campoInicio = new JTextField(LocalDate.now().minusDays(4).toString(), 10);
        JButton botonActualizar = new JButton("Actualizar");

        JPanel controles = new JPanel(new FlowLayout(FlowLayout.LEFT));
        controles.add(new JLabel("Fecha inicial (AAAA-MM-DD)"));
        controles.add(campoInicio);
        controles.add(botonActualizar);
        add(controles, BorderLayout.NORTH);

        datos = new DefaultCategoryDataset();

        JFreeChart grafica = ChartFactory.createBarChart(
                "Ingresos netos en cinco días",
                "Fecha",
                "Ingreso neto (COP)",
                datos,
                PlotOrientation.VERTICAL,
                true,
                true,
                false
        );

        add(new ChartPanel(grafica), BorderLayout.CENTER);

        botonActualizar.addActionListener(evento -> actualizarGrafica());
        campoInicio.addActionListener(evento -> actualizarGrafica());

        actualizarGrafica();
    }

    public void actualizarGrafica() {
        LocalDate inicio;

        try {
            inicio = LocalDate.parse(campoInicio.getText().strip());
        } catch (DateTimeParseException e) {
            JOptionPane.showMessageDialog(
                    this,
                    "Escribe una fecha válida, por ejemplo 2026-12-01.",
                    "Revisar fecha",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        var ingresos = club.getServicioComercio().calcularIngresosCincoDias(inicio);

        datos.clear();

        for (IngresoDiario dia : ingresos) {
            String fecha = dia.fecha().toString();

            datos.addValue(dia.tienda(), "Tienda", fecha);
            datos.addValue(dia.cafeteria(), "Cafetería", fecha);
            datos.addValue(dia.mensualidades(), "Mensualidades", fecha);
        }
    }
}