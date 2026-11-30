package com.cemestre.io;

import com.cemestre.io.CatalogoHorarioLoader.InfoGrupoCatalogo;
import com.cemestre.model.BloqueHorario;
import com.cemestre.model.CombinacionEval;
import com.cemestre.model.CursoEval;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

public class TestIngestaMain {

    public static void main(String[] args) throws Exception {
        Path rutaCatalogo = LocalizadorArchivos.buscarCatalogo()
                .orElseThrow(() -> new IllegalStateException(
                        "No se encontró data/" + LocalizadorArchivos.ARCHIVO_CATALOGO));
        Path rutaPoliticas = LocalizadorArchivos.buscarPoliticas()
                .orElseThrow(() -> new IllegalStateException(
                        "No se encontró data/" + LocalizadorArchivos.ARCHIVO_POLITICAS));

        CatalogoHorarioLoader catalogoLoader = new CatalogoHorarioLoader();
        Map<String, InfoGrupoCatalogo> mapaGrupos = catalogoLoader.cargarMapaGrupos(rutaCatalogo);

        ResultadoPoliticasLoader politicasLoader = new ResultadoPoliticasLoader();
        List<CombinacionEval> combinaciones = politicasLoader.cargarYUnificar(rutaPoliticas, mapaGrupos);

        System.out.println("Grupos indexados desde C: " + mapaGrupos.size());
        System.out.println("Combinaciones cargadas desde Prolog: " + combinaciones.size());

        for (CombinacionEval comb : combinaciones) {
            System.out.println("--------------------------------------------------");
            System.out.println("ID: " + comb.getIdCombinacion()
                    + " | Cumple: " + comb.isCumplePoliticas()
                    + " | Créditos: " + comb.obtenerTotalCreditos()
                    + " | Razón: " + comb.getRazon());
            for (CursoEval curso : comb.getCursos()) {
                System.out.println("  - [" + curso.getCodigo() + "] " + curso.getNombre()
                        + " (Grupo " + curso.getGrupo() + ", " + curso.getCreditos() + " créd.)");
                for (BloqueHorario b : curso.getBloques()) {
                    System.out.println("      * " + b.getDia() + " "
                            + b.getHoraInicioMin() + " - " + b.getHoraFinMin() + " min");
                }
            }
        }
    }
}