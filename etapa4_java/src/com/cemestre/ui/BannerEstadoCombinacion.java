package com.cemestre.ui;

import com.cemestre.model.CombinacionEval;

import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * Franja encima del horario que dice claramente si la combinación elegida es
 * válida o fue rechazada y, en ese caso, la razón exacta que emitió Prolog.
 *
 * Solo muestra lo que viene en resultado_politicas.json: no vuelve a validar reglas.
 */
public class BannerEstadoCombinacion extends JPanel {

    private enum Estado {
        SIN_SELECCION(new Color(236, 238, 241), new Color(190, 195, 201), new Color(90, 98, 108)),
        VALIDA(new Color(225, 245, 232), new Color(46, 160, 87), new Color(22, 92, 48)),
        RECHAZADA(new Color(253, 232, 232), new Color(214, 69, 69), new Color(130, 28, 28));

        final Color fondo;
        final Color acento;
        final Color texto;

        Estado(Color fondo, Color acento, Color texto) {
            this.fondo = fondo;
            this.acento = acento;
            this.texto = texto;
        }
    }

    private final JLabel lblTitulo = new JLabel();
    private final JLabel lblDetalle = new JLabel();

    public BannerEstadoCombinacion() {
        super(new BorderLayout(4, 2));
        lblTitulo.setFont(new Font("SansSerif", Font.BOLD, 15));
        lblTitulo.setIconTextGap(10);
        lblDetalle.setFont(new Font("SansSerif", Font.PLAIN, 12));
        // Alinea el detalle con el texto del título (ancho del ícono + separación)
        lblDetalle.setBorder(BorderFactory.createEmptyBorder(0, IconoEstado.TAMANO + 10, 0, 0));

        add(lblTitulo, BorderLayout.NORTH);
        add(lblDetalle, BorderLayout.SOUTH);
        mostrar(null);
    }

    /** Actualiza la franja según la combinación seleccionada (null = ninguna). */
    public void mostrar(CombinacionEval combinacion) {
        if (combinacion == null) {
            aplicarEstilo(Estado.SIN_SELECCION);
            lblTitulo.setText("Ninguna combinación seleccionada");
            lblDetalle.setText("Elige una combinación de la lista para ver si es válida y su horario.");
            return;
        }

        String resumen = "Combinación #" + combinacion.getIdCombinacion()
                + "   ·   " + combinacion.getCursos().size() + " cursos"
                + "   ·   " + combinacion.obtenerTotalCreditos() + " créditos";

        if (combinacion.isCumplePoliticas()) {
            aplicarEstilo(Estado.VALIDA);
            lblTitulo.setText("Horario válido: cumple todas las políticas académicas");
            lblDetalle.setText(resumen);
        } else {
            aplicarEstilo(Estado.RECHAZADA);
            lblTitulo.setText("Horario rechazado: " + razonLegible(combinacion));
            lblDetalle.setText(resumen + "   ·   Razón emitida por Prolog");
        }
    }

    private static String razonLegible(CombinacionEval combinacion) {
        String razon = combinacion.getRazon();
        return (razon == null || razon.isBlank()) ? "sin razón especificada" : razon.trim();
    }

    private void aplicarEstilo(Estado estado) {
        setBackground(estado.fondo);
        // Barra de color a la izquierda + borde fino alrededor + espacio interno
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 6, 1, 1, estado.acento),
                BorderFactory.createEmptyBorder(8, 12, 8, 12)));
        lblTitulo.setForeground(estado.texto);
        lblDetalle.setForeground(estado.texto);
        lblTitulo.setIcon(new IconoEstado(estado));
        // El tooltip permite leer la razón completa si la ventana es angosta
        lblTitulo.setToolTipText(lblTitulo.getText());
    }

    /**
     * Ícono circular dibujado a mano (check, X o guion). Se dibuja con Graphics2D
     * en vez de usar los caracteres ✔/✘ porque no todas las fuentes de Windows los tienen.
     */
    private static final class IconoEstado implements Icon {
        static final int TAMANO = 20;
        private final Estado estado;

        IconoEstado(Estado estado) {
            this.estado = estado;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(estado.acento);
                g2.fillOval(x, y, TAMANO, TAMANO);

                g2.setColor(Color.WHITE);
                g2.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                switch (estado) {
                    case VALIDA -> {
                        g2.drawLine(x + 5, y + 10, x + 9, y + 14);
                        g2.drawLine(x + 9, y + 14, x + 15, y + 6);
                    }
                    case RECHAZADA -> {
                        g2.drawLine(x + 6, y + 6, x + 14, y + 14);
                        g2.drawLine(x + 14, y + 6, x + 6, y + 14);
                    }
                    case SIN_SELECCION -> g2.drawLine(x + 6, y + 10, x + 14, y + 10);
                }
            } finally {
                g2.dispose();
            }
        }

        @Override
        public int getIconWidth() {
            return TAMANO;
        }

        @Override
        public int getIconHeight() {
            return TAMANO;
        }
    }
}
