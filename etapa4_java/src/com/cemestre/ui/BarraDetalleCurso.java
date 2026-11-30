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

    private String describirHorario(CursoEval curso) {
        List<BloqueHorario> bloques = new ArrayList<>(curso.getBloques());
        if (bloques.isEmpty()) {
            return "Sin horario en el catálogo";
        }
        bloques.sort(Comparator.comparingInt(BloqueHorario::getHoraInicioMin));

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

    private static String unirDias(List<String> dias) {
        if (dias.size() == 1) {
            return dias.get(0);
        }
        return String.join(", ", dias.subList(0, dias.size() - 1)) + " y " + dias.get(dias.size() - 1);
    }
}
