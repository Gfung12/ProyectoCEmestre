package com.cemestre.io;

import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Busca los archivos de entrada (salidas de C y Prolog) dentro de la carpeta
 * {@code data/} del proyecto, sin depender de rutas absolutas de una máquina.
 *
 * Orden de búsqueda:
 * <ol>
 *   <li>Desde la carpeta de trabajo actual y hasta 3 carpetas hacia arriba
 *       (sirve al correr desde la raíz, desde etapa4_java o desde IntelliJ).</li>
 *   <li>Desde la ubicación del .jar o de las clases compiladas y hasta 4 carpetas
 *       hacia arriba (sirve al hacer doble clic en el .jar o correrlo desde otra carpeta).</li>
 * </ol>
 */
public final class LocalizadorArchivos {

    public static final String CARPETA_DATOS = "data";
    public static final String ARCHIVO_POLITICAS = "resultado_politicas.json";
    public static final String ARCHIVO_CATALOGO = "output_schedule.json";

    private static final int NIVELES_DESDE_TRABAJO = 3;
    private static final int NIVELES_DESDE_JAR = 4;

    private LocalizadorArchivos() {
        // Clase utilitaria: no se instancia
    }

    /** Busca {@code data/<nombreArchivo>}; vacío si no lo encuentra en ninguna carpeta candidata. */
    public static Optional<Path> buscarArchivoDatos(String nombreArchivo) {
        for (Path base : carpetasBase()) {
            Path candidato = base.resolve(CARPETA_DATOS).resolve(nombreArchivo).normalize();
            if (Files.isRegularFile(candidato)) {
                return Optional.of(candidato);
            }
        }
        return Optional.empty();
    }

    public static Optional<Path> buscarPoliticas() {
        return buscarArchivoDatos(ARCHIVO_POLITICAS);
    }

    public static Optional<Path> buscarCatalogo() {
        return buscarArchivoDatos(ARCHIVO_CATALOGO);
    }

    /** Carpetas donde se intentará encontrar {@code data/}, en orden de prioridad. */
    private static List<Path> carpetasBase() {
        List<Path> bases = new ArrayList<>();
        agregarConPadres(bases, Path.of("").toAbsolutePath(), NIVELES_DESDE_TRABAJO);
        ubicacionDelPrograma().ifPresent(p -> agregarConPadres(bases, p, NIVELES_DESDE_JAR));
        return bases;
    }

    private static void agregarConPadres(List<Path> destino, Path inicio, int niveles) {
        Path actual = inicio;
        for (int i = 0; i <= niveles && actual != null; i++) {
            if (!destino.contains(actual)) {
                destino.add(actual);
            }
            actual = actual.getParent();
        }
    }

    /** Carpeta que contiene el .jar (o la carpeta raíz de las clases compiladas). */
    private static Optional<Path> ubicacionDelPrograma() {
        try {
            Path origen = Path.of(LocalizadorArchivos.class.getProtectionDomain()
                    .getCodeSource().getLocation().toURI());
            return Optional.ofNullable(Files.isRegularFile(origen) ? origen.getParent() : origen);
        } catch (URISyntaxException | SecurityException | NullPointerException e) {
            return Optional.empty();
        }
    }
}
