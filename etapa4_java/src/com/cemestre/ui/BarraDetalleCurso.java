package com.cemestre.ui;

import com.cemestre.model.BloqueHorario;
import com.cemestre.model.CursoEval;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.SwingConstants;
import java.awt.Color;
import java.awt.Font;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Barra gris debajo del horario que muestra el detalle del curso seleccionado
 * (equivalente a "Seleccione un curso para ver el grupo" del Tec-Digital).
 *
 * Se registra como oyente de {@link PanelHorarioSemanal}: el panel le avisa
 * cuando el usuario hace clic en un bloque, sin conocer cómo se muestra el detalle.
 */
public class BarraDetalleCurso extends JLabel implements PanelHorarioSemanal.OyenteSeleccionCurso {

    private static final String MENSAJE_INICIAL = "Seleccione un curso para ver el grupo";
    private static final Color COLOR_SIN_SELECCION = new Color(176, 176, 176);
    private static final Color COLOR_CON_SELECCION = new Color(0, 67, 122); // azul del encabezado TEC

    public BarraDetalleCurso() {
        super(MENSAJE_INICIAL, SwingConstants.CENTER);
        setOpaque(true);
        setForeground(Color.WHITE);
        setFont(new Font("SansSerif", Font.BOLD, 13));
        setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
        cursoSeleccionado(null);
    }

    @Override
    public void cursoSeleccionado(CursoEval curso) {
        if (curso == null) {
            setText(MENSAJE_INICIAL);
            setBackground(COLOR_SIN_SELECCION);
            return;
        }
        setText(curso.getCodigo() + " – " + curso.getNombre()
                + "   |   Grupo " + curso.getGrupo()
                + "   |   " + curso.getCreditos() + " créditos"
                + "   |   " + describirHorario(curso));
        setBackground(COLOR_CON_SELECCION);
    }

    /**
     * Agrupa los días que comparten el mismo rango de horas.
     * Ej.: "Martes y Jueves 13:00 - 14:50" o "Lunes 7:30 - 9:20, Miércoles 9:30 - 11:20".
     */
    private String describirHorario(CursoEval curso) {
        List<BloqueHorario> bloques = new ArrayList<>(curso.getBloques());
        if (bloques.isEmpty()) {
            return "Sin horario en el catálogo";
        }
        bloques.sort(Comparator.comparingInt(BloqueHorario::getHoraInicioMin));

        // rango ("13:00 - 14:50") -> días que lo tienen, en orden de aparición
        Map<String, List<String>> diasPorRango = new LinkedHashMap<>();
        for (BloqueHorario b : bloques) {
            String rango = PanelHorarioSemanal.formatearHora(b.getHoraInicioMin())
                    + " - " + PanelHorarioSemanal.formatearHora(b.getHoraFinMin());
            diasPorRango.computeIfAbsent(rango, k -> new ArrayList<>())
                    .add(PanelHorarioSemanal.textoDia(b.getDia()));
        }

        List<String> partes = new ArrayList<>();
        for (Map.Entry<String, List<String>> entrada : diasPorRango.entrySet()) {
            partes.add(unirDias(entrada.getValue()) + " " + entrada.getKey());
        }
        return String.join(", ", partes);
    }

    /** ["Lunes"] -> "Lunes"; ["Lunes","Miércoles","Viernes"] -> "Lunes, Miércoles y Viernes". */
    private static String unirDias(List<String> dias) {
        if (dias.size() == 1) {
            return dias.get(0);
        }
        return String.join(", ", dias.subList(0, dias.size() - 1)) + " y " + dias.get(dias.size() - 1);
    }
}
