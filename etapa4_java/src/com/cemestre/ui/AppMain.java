package com.cemestre.ui;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Punto de entrada de la Etapa 4.
 *
 * Uso:
 * <pre>
 *   java -jar CEmestre.jar                                  (busca data/ automáticamente)
 *   java -jar CEmestre.jar &lt;resultado_politicas.json&gt;
 *   java -jar CEmestre.jar &lt;resultado_politicas.json&gt; &lt;output_schedule.json&gt;
 * </pre>
 */
public class AppMain {

    public static void main(String[] args) {
        Path politicas = args.length > 0 ? rutaExistente(args[0]) : null;
        Path catalogo = args.length > 1 ? rutaExistente(args[1]) : null;

        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
                // Usa el LookAndFeel por defecto si el del sistema no está disponible
            }
            VentanaPrincipalUI ventana = new VentanaPrincipalUI(politicas, catalogo);
            ventana.setVisible(true);
        });
    }

    /** Devuelve la ruta si el archivo existe; si no, avisa por consola y devuelve null (se busca en data/). */
    private static Path rutaExistente(String texto) {
        Path ruta = Path.of(texto).toAbsolutePath().normalize();
        if (Files.isRegularFile(ruta)) {
            return ruta;
        }
        System.err.println("Aviso: no existe " + ruta + "; se buscará en la carpeta data/.");
        return null;
    }
}
