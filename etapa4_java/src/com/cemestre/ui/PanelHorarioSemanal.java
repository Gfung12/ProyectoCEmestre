package com.cemestre.ui;

import com.cemestre.model.BloqueHorario;
import com.cemestre.model.CombinacionEval;
import com.cemestre.model.CursoEval;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

/**
 * Vista del horario semanal estilo calendario (similar al del Tec-Digital).
 *
 * Dibuja una cuadrícula con los días en columnas y las horas en filas, y coloca
 * cada bloque de clase en su posición real según su hora de inicio y de fin.
 * Esta clase solo dibuja: no valida reglas ni recalcula choques.
 */
public class PanelHorarioSemanal extends JPanel {

    // ---- Rango de horas visible (en minutos desde las 00:00) ----
    private static final int MINUTO_INICIO = 7 * 60;   // 07:00
    private static final int MINUTO_FIN = 21 * 60;     // 21:00

    // ---- Medidas de la cuadrícula (en píxeles) ----
    private static final double PIXELES_POR_MINUTO = 0.75; // 45 px por hora
    private static final int ANCHO_EJE_HORAS = 60;
    private static final int ALTO_ENCABEZADO = 40;
    private static final int MARGEN = 10;
    private static final int SEPARACION_BLOQUE = 3;

    // Clave interna (como la genera CatalogoHorarioLoader) y texto a mostrar
    private static final String[] DIAS_CLAVE = {"LUNES", "MARTES", "MIERCOLES", "JUEVES", "VIERNES"};
    private static final String[] DIAS_TEXTO = {"Lunes", "Martes", "Miércoles", "Jueves", "Viernes"};

    // ---- Colores ----
    private static final Color COLOR_FONDO = Color.WHITE;
    private static final Color COLOR_TEXTO_ENCABEZADO = new Color(60, 60, 60);
    private static final Color COLOR_LINEA_HORA = new Color(200, 200, 200);
    private static final Color COLOR_LINEA_MEDIA_HORA = new Color(215, 215, 215);
    private static final Color COLOR_LINEA_DIA = new Color(170, 170, 170);
    private static final Color COLOR_TEXTO_BLOQUE = new Color(35, 35, 35);

    /** Colores pastel bien distintos entre sí; cada curso de la combinación toma uno. */
    private static final Color[] PALETA_CURSOS = {
            new Color(173, 203, 250), // azul
            new Color(178, 230, 190), // verde
            new Color(252, 214, 160), // naranja
            new Color(222, 196, 245), // morado
            new Color(250, 190, 200), // rosado
            new Color(170, 225, 230), // celeste
            new Color(240, 232, 160), // amarillo
            new Color(210, 210, 210)  // gris
    };

    // ---- Fuentes ----
    private static final Font FUENTE_DIA = new Font("SansSerif", Font.BOLD, 14);
    private static final Font FUENTE_HORA = new Font("SansSerif", Font.BOLD, 12);
    private static final Font FUENTE_RANGO = new Font("SansSerif", Font.BOLD, 11);
    private static final Font FUENTE_CURSO = new Font("SansSerif", Font.PLAIN, 11);
    private static final Font FUENTE_GRUPO = new Font("SansSerif", Font.BOLD, 11);

    /** Combinación que se está mostrando (null = nada seleccionado). */
    private CombinacionEval combinacion;

    /** Bloques dibujados en el último repintado; sirven para saber qué bloque se clickeó. */
    private final List<BloqueDibujado> bloquesDibujados = new ArrayList<>();

    /** Color fijo de cada curso (código -> color), igual en todas las combinaciones. */
    private final Map<String, Color> coloresPorCurso = new HashMap<>();

    /** Curso que el usuario seleccionó con un clic (null = ninguno). */
    private CursoEval cursoSeleccionado;

    /** Quienes quieren enterarse cuando cambia el curso seleccionado (ej. la barra de detalle). */
    private final List<OyenteSeleccionCurso> oyentes = new ArrayList<>();

    /** Contrato para reaccionar a la selección de un curso en el horario. */
    public interface OyenteSeleccionCurso {
        /** @param curso curso seleccionado, o null si se quitó la selección */
        void cursoSeleccionado(CursoEval curso);
    }

    public PanelHorarioSemanal() {
        setBackground(COLOR_FONDO);
        setToolTipText(""); // activa los tooltips; el texto real lo da getToolTipText(MouseEvent)

        MouseAdapter manejadorMouse = new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                BloqueDibujado tocado = buscarBloqueEn(e.getX(), e.getY());
                seleccionarCurso(tocado == null ? null : tocado.curso());
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                boolean sobreBloque = buscarBloqueEn(e.getX(), e.getY()) != null;
                setCursor(Cursor.getPredefinedCursor(sobreBloque ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
            }
        };
        addMouseListener(manejadorMouse);
        addMouseMotionListener(manejadorMouse);
    }

    // =====================================================================
    // API pública
    // =====================================================================

    /** Cambia la combinación mostrada y vuelve a dibujar el panel. */
    public void mostrarCombinacion(CombinacionEval nuevaCombinacion) {
        this.combinacion = nuevaCombinacion;
        seleccionarCurso(null); // la selección anterior no aplica a otra combinación
        repaint();
    }

    /** Marca un curso como seleccionado, lo resalta y avisa a los oyentes. */
    public void seleccionarCurso(CursoEval curso) {
        this.cursoSeleccionado = curso;
        for (OyenteSeleccionCurso oyente : oyentes) {
            oyente.cursoSeleccionado(curso);
        }
        repaint();
    }

    /**
     * Asigna un color de la paleta a cada curso, en orden alfabético de código.
     * Así un curso se ve del mismo color sin importar qué combinación se mire.
     */
    public void definirCursosConocidos(Collection<String> codigos) {
        coloresPorCurso.clear();
        int i = 0;
        for (String codigo : new TreeSet<>(codigos)) {
            coloresPorCurso.put(codigo, PALETA_CURSOS[i % PALETA_CURSOS.length]);
            i++;
        }
        repaint();
    }

    public CursoEval getCursoSeleccionado() {
        return cursoSeleccionado;
    }

    public void agregarOyenteSeleccion(OyenteSeleccionCurso oyente) {
        if (oyente != null) {
            oyentes.add(oyente);
        }
    }

    /** Tooltip al pasar el mouse sobre un bloque. */
    @Override
    public String getToolTipText(MouseEvent e) {
        BloqueDibujado bloque = buscarBloqueEn(e.getX(), e.getY());
        if (bloque == null) {
            return null;
        }
        CursoEval curso = bloque.curso();
        return "<html><b>" + curso.getCodigo() + "</b> – " + curso.getNombre()
                + "<br/>Grupo " + curso.getGrupo() + " · " + curso.getCreditos() + " créditos"
                + "<br/>" + textoDia(bloque.bloque().getDia()) + " "
                + formatearHora(bloque.bloque().getHoraInicioMin()) + " - "
                + formatearHora(bloque.bloque().getHoraFinMin()) + "</html>";
    }

    /** Devuelve el bloque dibujado que contiene el punto (x, y), o null si no hay ninguno. */
    private BloqueDibujado buscarBloqueEn(int x, int y) {
        for (BloqueDibujado b : bloquesDibujados) {
            if (b.area().contains(x, y)) {
                return b;
            }
        }
        return null;
    }

    /** Deja el horario vacío. */
    public void limpiar() {
        mostrarCombinacion(null);
    }

    public CombinacionEval getCombinacion() {
        return combinacion;
    }

    public List<BloqueDibujado> getBloquesDibujados() {
        return Collections.unmodifiableList(bloquesDibujados);
    }

    @Override
    public Dimension getPreferredSize() {
        int altoGrilla = (int) Math.round((MINUTO_FIN - MINUTO_INICIO) * PIXELES_POR_MINUTO);
        // Ancho mínimo razonable; el panel se estira hasta llenar el espacio disponible
        return new Dimension(600, ALTO_ENCABEZADO + altoGrilla + 2 * MARGEN);
    }

    // =====================================================================
    // Dibujo
    // =====================================================================

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            dibujarEncabezadoDias(g2);
            dibujarLineasDeHoras(g2);
            dibujarSeparadoresDeDias(g2);

            bloquesDibujados.clear();
            if (combinacion == null) {
                dibujarMensajeCentral(g2, "Selecciona una combinación para ver su horario.");
            } else {
                dibujarBloques(g2);
            }
        } finally {
            g2.dispose();
        }
    }

    private void dibujarEncabezadoDias(Graphics2D g2) {
        g2.setFont(FUENTE_DIA);
        g2.setColor(COLOR_TEXTO_ENCABEZADO);
        FontMetrics fm = g2.getFontMetrics();
        double anchoColumna = getAnchoColumna();

        for (int i = 0; i < DIAS_TEXTO.length; i++) {
            int xCentro = (int) (xDeColumna(i) + anchoColumna / 2);
            int anchoTexto = fm.stringWidth(DIAS_TEXTO[i]);
            g2.drawString(DIAS_TEXTO[i], xCentro - anchoTexto / 2, MARGEN + ALTO_ENCABEZADO / 2 + fm.getAscent() / 2);
        }
    }

    private void dibujarLineasDeHoras(Graphics2D g2) {
        int xIzquierda = MARGEN + ANCHO_EJE_HORAS;
        int xDerecha = getWidth() - MARGEN;

        Stroke original = g2.getStroke();
        Stroke punteada = new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER,
                10f, new float[]{2f, 2f}, 0f);

        g2.setFont(FUENTE_HORA);
        FontMetrics fm = g2.getFontMetrics();

        for (int minuto = MINUTO_INICIO; minuto <= MINUTO_FIN; minuto += 30) {
            int y = yDeMinuto(minuto);
            boolean esHoraEnPunto = minuto % 60 == 0;

            if (esHoraEnPunto) {
                // Línea continua + etiqueta "07:00"
                g2.setStroke(original);
                g2.setColor(COLOR_LINEA_HORA);
                g2.drawLine(xIzquierda, y, xDerecha, y);

                String etiqueta = String.format("%02d:00", minuto / 60);
                g2.setColor(COLOR_TEXTO_ENCABEZADO);
                int xTexto = MARGEN + ANCHO_EJE_HORAS - 8 - fm.stringWidth(etiqueta);
                g2.drawString(etiqueta, xTexto, y + fm.getAscent() / 2 - 1);
            } else {
                // Línea punteada en la media hora
                g2.setStroke(punteada);
                g2.setColor(COLOR_LINEA_MEDIA_HORA);
                g2.drawLine(xIzquierda, y, xDerecha, y);
            }
        }
        g2.setStroke(original);
    }

    private void dibujarSeparadoresDeDias(Graphics2D g2) {
        g2.setColor(COLOR_LINEA_DIA);
        g2.setStroke(new BasicStroke(1.5f));
        int yArriba = yDeMinuto(MINUTO_INICIO);
        int yAbajo = yDeMinuto(MINUTO_FIN);

        for (int i = 0; i <= DIAS_CLAVE.length; i++) {
            int x = (int) xDeColumna(i);
            g2.drawLine(x, yArriba, x, yAbajo);
        }
    }

    private void dibujarBloques(Graphics2D g2) {
        List<CursoEval> cursos = combinacion.getCursos();
        for (int indiceCurso = 0; indiceCurso < cursos.size(); indiceCurso++) {
            CursoEval curso = cursos.get(indiceCurso);
            // Color fijo del curso; si no se conoce, se usa su posición en la combinación
            Color colorCurso = coloresPorCurso.getOrDefault(curso.getCodigo(),
                    PALETA_CURSOS[indiceCurso % PALETA_CURSOS.length]);

            for (BloqueHorario bloque : curso.getBloques()) {
                int columna = indiceDeDia(bloque.getDia());
                if (columna < 0) {
                    continue; // día fuera de Lunes-Viernes: no se dibuja
                }
                int inicio = Math.max(bloque.getHoraInicioMin(), MINUTO_INICIO);
                int fin = Math.min(bloque.getHoraFinMin(), MINUTO_FIN);
                if (fin <= inicio) {
                    continue; // bloque fuera del rango visible
                }

                int x = (int) xDeColumna(columna) + SEPARACION_BLOQUE;
                int y = yDeMinuto(inicio) + 1;
                int ancho = (int) getAnchoColumna() - 2 * SEPARACION_BLOQUE;
                int alto = yDeMinuto(fin) - y - 1;
                Rectangle area = new Rectangle(x, y, ancho, alto);

                dibujarBloque(g2, area, curso, bloque, colorCurso);
                bloquesDibujados.add(new BloqueDibujado(area, curso, bloque));
            }
        }
    }

    private void dibujarBloque(Graphics2D g2, Rectangle area, CursoEval curso,
                               BloqueHorario bloque, Color colorCurso) {
        // Fondo y borde redondeados
        g2.setColor(colorCurso);
        g2.fillRoundRect(area.x, area.y, area.width, area.height, 10, 10);
        boolean seleccionado = curso == cursoSeleccionado;
        g2.setColor(seleccionado ? colorCurso.darker().darker() : colorCurso.darker());
        g2.setStroke(new BasicStroke(seleccionado ? 3f : 1f));
        g2.drawRoundRect(area.x, area.y, area.width, area.height, 10, 10);

        // Texto recortado al área del bloque para que nunca se salga
        Shape clipAnterior = g2.getClip();
        g2.clipRect(area.x, area.y, area.width, area.height);

        int xTexto = area.x + 7;
        int anchoDisponible = area.width - 14;
        int y = area.y + 4;
        g2.setColor(COLOR_TEXTO_BLOQUE);

        String rango = formatearHora(bloque.getHoraInicioMin()) + " - " + formatearHora(bloque.getHoraFinMin());
        y = dibujarLinea(g2, rango, FUENTE_RANGO, xTexto, y, anchoDisponible, area);
        y = dibujarLinea(g2, curso.getCodigo(), FUENTE_GRUPO, xTexto, y, anchoDisponible, area);
        y = dibujarLinea(g2, curso.getNombre(), FUENTE_CURSO, xTexto, y, anchoDisponible, area);
        dibujarLinea(g2, "Grupo " + curso.getGrupo(), FUENTE_GRUPO, xTexto, y, anchoDisponible, area);

        g2.setClip(clipAnterior);
    }

    /** Dibuja una línea de texto si cabe verticalmente y devuelve la siguiente posición y. */
    private int dibujarLinea(Graphics2D g2, String texto, Font fuente, int x, int y,
                             int anchoDisponible, Rectangle area) {
        g2.setFont(fuente);
        FontMetrics fm = g2.getFontMetrics();
        int baseLinea = y + fm.getAscent();
        if (baseLinea + fm.getDescent() > area.y + area.height) {
            return y; // no hay espacio para esta línea
        }
        g2.drawString(recortarConPuntos(texto, fm, anchoDisponible), x, baseLinea);
        return y + fm.getHeight() + 1;
    }

    private void dibujarMensajeCentral(Graphics2D g2, String mensaje) {
        g2.setFont(FUENTE_CURSO.deriveFont(Font.ITALIC, 13f));
        g2.setColor(Color.GRAY);
        FontMetrics fm = g2.getFontMetrics();
        int x = (getWidth() - fm.stringWidth(mensaje)) / 2;
        int y = (yDeMinuto(MINUTO_INICIO) + yDeMinuto(MINUTO_FIN)) / 2;
        g2.drawString(mensaje, x, y);
    }

    // =====================================================================
    // Cálculos de posición
    // =====================================================================

    private double getAnchoColumna() {
        int anchoUtil = getWidth() - 2 * MARGEN - ANCHO_EJE_HORAS;
        return Math.max(anchoUtil, 0) / (double) DIAS_CLAVE.length;
    }

    /** Coordenada x del borde izquierdo de la columna indicada (0 = Lunes). */
    private double xDeColumna(int columna) {
        return MARGEN + ANCHO_EJE_HORAS + columna * getAnchoColumna();
    }

    /** Convierte un minuto del día (ej. 450 = 7:30) en la coordenada y de la cuadrícula. */
    private int yDeMinuto(int minutoDelDia) {
        return MARGEN + ALTO_ENCABEZADO + (int) Math.round((minutoDelDia - MINUTO_INICIO) * PIXELES_POR_MINUTO);
    }

    private int indiceDeDia(String dia) {
        String normalizado = normalizarDia(dia);
        for (int i = 0; i < DIAS_CLAVE.length; i++) {
            if (DIAS_CLAVE[i].equals(normalizado)) {
                return i;
            }
        }
        return -1;
    }

    // =====================================================================
    // Utilidades de formato y color
    // =====================================================================

    /** "MIERCOLES" -> "Miércoles". Si el día no es Lunes-Viernes devuelve el texto tal cual. */
    static String textoDia(String dia) {
        String normalizado = normalizarDia(dia);
        for (int i = 0; i < DIAS_CLAVE.length; i++) {
            if (DIAS_CLAVE[i].equals(normalizado)) {
                return DIAS_TEXTO[i];
            }
        }
        return dia;
    }

    /** 450 -> "7:30" (sin cero a la izquierda, como en el Tec-Digital). */
    static String formatearHora(int minutos) {
        return (minutos / 60) + ":" + String.format("%02d", minutos % 60);
    }

    private static String recortarConPuntos(String texto, FontMetrics fm, int anchoMaximo) {
        if (fm.stringWidth(texto) <= anchoMaximo) {
            return texto;
        }
        String puntos = "…";
        int fin = texto.length();
        while (fin > 0 && fm.stringWidth(texto.substring(0, fin) + puntos) > anchoMaximo) {
            fin--;
        }
        return texto.substring(0, fin) + puntos;
    }

    private static String normalizarDia(String dia) {
        if (dia == null) {
            return "";
        }
        return dia.trim().toUpperCase()
                .replace('Á', 'A')
                .replace('É', 'E')
                .replace('Í', 'I')
                .replace('Ó', 'O')
                .replace('Ú', 'U');
    }

    // =====================================================================
    // Tipo auxiliar
    // =====================================================================

    /** Un bloque ya dibujado: su rectángulo en pantalla y a qué curso pertenece. */
    public record BloqueDibujado(Rectangle area, CursoEval curso, BloqueHorario bloque) { }
}
