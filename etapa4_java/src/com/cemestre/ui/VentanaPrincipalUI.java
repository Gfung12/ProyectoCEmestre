package com.cemestre.ui;

import com.cemestre.io.CatalogoHorarioLoader;
import com.cemestre.io.CatalogoHorarioLoader.InfoGrupoCatalogo;
import com.cemestre.io.LocalizadorArchivos;
import com.cemestre.io.ResultadoPoliticasLoader;
import com.cemestre.model.CombinacionEval;
import com.cemestre.service.FiltroService;
import com.cemestre.service.OrdenamientoService;
import com.cemestre.service.factory.CriterioOrdenamientoFactory;
import com.cemestre.service.filter.FiltroCodigoCurso;
import com.cemestre.service.filter.FiltroCombinacion;
import com.cemestre.service.filter.FiltroEstadoPoliticas;
import com.cemestre.service.strategy.CriterioOrdenamiento;
import com.cemestre.service.strategy.OrdenHoraPromedioInicio;
import com.cemestre.service.strategy.OrdenMenosDias;
import com.cemestre.service.strategy.OrdenMenosHuecos;
import com.cemestre.service.strategy.TipoCriterio;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class VentanaPrincipalUI extends JFrame {

    // Índice de la columna que muestra el valor del criterio de orden elegido
    private static final int COLUMNA_CRITERIO = 3;

    private final CatalogoHorarioLoader catalogoLoader = new CatalogoHorarioLoader();
    private final ResultadoPoliticasLoader politicasLoader = new ResultadoPoliticasLoader();
    private final FiltroService filtroService = new FiltroService();
    private final OrdenamientoService ordenamientoService = new OrdenamientoService(TipoCriterio.MENOS_HUECOS);

    private List<CombinacionEval> combinacionesOriginales = new ArrayList<>();
    private List<CombinacionEval> combinacionesMostradas = new ArrayList<>();

    private Path rutaCatalogoActual;
    private Path rutaPoliticasActual;

    private JComboBox<TipoCriterio> comboCriterio;
    private JComboBox<String> comboEstado;
    private JTextField txtFiltroCodigo;
    private JLabel lblArchivosCargados;
    private JLabel lblResumenEstados;

    private DefaultTableModel modeloTablaCombinaciones;
    private JTable tablaCombinaciones;

    // Vista de la combinación elegida (pasos 1, 2 y 3)
    private BannerEstadoCombinacion bannerEstado;
    private PanelHorarioSemanal panelHorario;
    private BarraDetalleCurso barraDetalle;

    /** Abre la ventana buscando los archivos en la carpeta data/ del proyecto. */
    public VentanaPrincipalUI() {
        this(null, null);
    }

    /**
     * Abre la ventana con rutas indicadas (por ejemplo, desde la línea de comandos).
     * Si alguna es null, esa se busca en la carpeta data/ del proyecto.
     */
    public VentanaPrincipalUI(Path rutaPoliticas, Path rutaCatalogo) {
        super("CEmestre - Constructor de Horarios (Etapa 4)");
        inicializarComponentes();
        intentarCargaInicialAutomatica(rutaPoliticas, rutaCatalogo);
    }

    private void inicializarComponentes() {
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1280, 780);
        setMinimumSize(new Dimension(1024, 650));
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(10, 10));

        JPanel contenedorPrincipal = new JPanel(new BorderLayout(10, 10));
        contenedorPrincipal.setBorder(new EmptyBorder(10, 10, 10, 10));
        setContentPane(contenedorPrincipal);

        contenedorPrincipal.add(crearPanelSuperior(), BorderLayout.NORTH);
        contenedorPrincipal.add(crearPanelCentralDividido(), BorderLayout.CENTER);
        contenedorPrincipal.add(crearPanelInferiorEstado(), BorderLayout.SOUTH);
    }

    private JPanel crearPanelSuperior() {
        JPanel panelTop = new JPanel(new BorderLayout(8, 8));

        JPanel filaArchivosYOrden = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        JButton btnCargarPoliticas = new JButton("Cargar resultado_politicas.json");
        JButton btnCargarCatalogo = new JButton("Cargar output_schedule.json");
        JButton btnRecargar = new JButton("Recargar");

        btnCargarPoliticas.addActionListener(e -> seleccionarArchivoPoliticas());
        btnCargarCatalogo.addActionListener(e -> seleccionarArchivoCatalogo());
        btnRecargar.addActionListener(e -> cargarDatos(rutaPoliticasActual, rutaCatalogoActual));

        comboCriterio = new JComboBox<>(TipoCriterio.values());
        // Muestra "Menos huecos" en vez de MENOS_HUECOS: la Factory crea la estrategia
        // y cada estrategia sabe decir su propio nombre (polimorfismo con getNombre()).
        comboCriterio.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof TipoCriterio tipo) {
                    setText(CriterioOrdenamientoFactory.crearCriterio(tipo).getNombre());
                }
                return this;
            }
        });
        comboCriterio.setSelectedItem(TipoCriterio.MENOS_HUECOS);
        comboCriterio.addActionListener(e -> aplicarOrdenYFiltros());

        filaArchivosYOrden.add(btnCargarPoliticas);
        filaArchivosYOrden.add(btnCargarCatalogo);
        filaArchivosYOrden.add(btnRecargar);
        filaArchivosYOrden.add(new JSeparator(SwingConstants.VERTICAL));
        filaArchivosYOrden.add(new JLabel("Ordenar por:"));
        filaArchivosYOrden.add(comboCriterio);

        JPanel filaFiltros = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        comboEstado = new JComboBox<>(new String[]{"TODAS", "VALIDAS", "RECHAZADAS"});
        comboEstado.addActionListener(e -> aplicarOrdenYFiltros());

        txtFiltroCodigo = new JTextField(10);
        txtFiltroCodigo.setToolTipText("Ej: CE1107");
        JButton btnBuscar = new JButton("Filtrar");
        JButton btnLimpiar = new JButton("Limpiar");

        btnBuscar.addActionListener(e -> aplicarOrdenYFiltros());
        txtFiltroCodigo.addActionListener(e -> aplicarOrdenYFiltros());
        btnLimpiar.addActionListener(e -> {
            comboEstado.setSelectedItem("TODAS");
            txtFiltroCodigo.setText("");
            aplicarOrdenYFiltros();
        });

        filaFiltros.add(new JLabel("Estado:"));
        filaFiltros.add(comboEstado);
        filaFiltros.add(new JLabel("Código curso:"));
        filaFiltros.add(txtFiltroCodigo);
        filaFiltros.add(btnBuscar);
        filaFiltros.add(btnLimpiar);

        panelTop.add(filaArchivosYOrden, BorderLayout.NORTH);
        panelTop.add(filaFiltros, BorderLayout.SOUTH);
        return panelTop;
    }

    private JSplitPane crearPanelCentralDividido() {
        String[] columnas = {"ID", "Estado", "Créditos", "Criterio", "Razón / Detalle"};
        modeloTablaCombinaciones = new DefaultTableModel(columnas, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tablaCombinaciones = new JTable(modeloTablaCombinaciones);
        tablaCombinaciones.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tablaCombinaciones.setRowHeight(26);
        tablaCombinaciones.getColumnModel().getColumn(0).setMaxWidth(55);
        tablaCombinaciones.getColumnModel().getColumn(1).setMaxWidth(95);
        tablaCombinaciones.getColumnModel().getColumn(2).setMaxWidth(75);
        tablaCombinaciones.getColumnModel().getColumn(COLUMNA_CRITERIO).setMaxWidth(95);
        tablaCombinaciones.getColumnModel().getColumn(COLUMNA_CRITERIO).setPreferredWidth(85);

        tablaCombinaciones.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                                                           boolean isSelected, boolean hasFocus,
                                                           int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                if (!isSelected && row >= 0 && row < combinacionesMostradas.size()) {
                    CombinacionEval comb = combinacionesMostradas.get(row);
                    if (comb.isCumplePoliticas()) {
                        c.setBackground(new Color(232, 248, 238));
                        c.setForeground(new Color(20, 70, 35));
                    } else {
                        c.setBackground(new Color(253, 235, 235));
                        c.setForeground(new Color(120, 25, 25));
                    }
                } else if (isSelected) {
                    c.setBackground(table.getSelectionBackground());
                    c.setForeground(table.getSelectionForeground());
                }
                return c;
            }
        });

        tablaCombinaciones.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                actualizarVistaSeleccionada();
            }
        });

        JScrollPane scrollTabla = new JScrollPane(tablaCombinaciones);
        scrollTabla.setPreferredSize(new Dimension(420, 500));

        // Resumen debajo de la tabla: cuántas válidas/rechazadas y por qué se rechazaron
        lblResumenEstados = new JLabel(" ");
        lblResumenEstados.setBorder(new EmptyBorder(6, 4, 2, 4));
        lblResumenEstados.setVerticalAlignment(SwingConstants.TOP);

        JPanel panelIzquierdo = new JPanel(new BorderLayout());
        panelIzquierdo.setBorder(BorderFactory.createTitledBorder("Combinaciones evaluadas"));
        panelIzquierdo.add(scrollTabla, BorderLayout.CENTER);
        panelIzquierdo.add(lblResumenEstados, BorderLayout.SOUTH);

        JPanel panelDerecho = new JPanel(new BorderLayout(6, 6));
        panelDerecho.setBorder(BorderFactory.createTitledBorder("Horario semanal de la combinación elegida"));

        // Arriba: ¿válida o rechazada? (paso 3)
        bannerEstado = new BannerEstadoCombinacion();

        // Centro: calendario semanal (paso 1), con scroll vertical
        panelHorario = new PanelHorarioSemanal();
        JScrollPane scrollHorario = new JScrollPane(panelHorario);
        scrollHorario.getVerticalScrollBar().setUnitIncrement(16);
        scrollHorario.setBorder(BorderFactory.createLineBorder(new Color(220, 224, 228)));

        // Abajo: detalle del curso clickeado (paso 2). La barra observa al panel.
        barraDetalle = new BarraDetalleCurso();
        panelHorario.agregarOyenteSeleccion(barraDetalle);

        panelDerecho.add(bannerEstado, BorderLayout.NORTH);
        panelDerecho.add(scrollHorario, BorderLayout.CENTER);
        panelDerecho.add(barraDetalle, BorderLayout.SOUTH);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, panelIzquierdo, panelDerecho);
        split.setDividerLocation(440);
        return split;
    }

    private JPanel crearPanelInferiorEstado() {
        JPanel panelBottom = new JPanel(new BorderLayout());
        panelBottom.setBorder(new EmptyBorder(4, 2, 0, 2));
        lblArchivosCargados = new JLabel("Sin archivos cargados.");
        panelBottom.add(lblArchivosCargados, BorderLayout.WEST);
        return panelBottom;
    }

    /**
     * Carga los archivos al abrir la ventana. Si vienen rutas por argumento se usan esas;
     * si no, se buscan en la carpeta data/ del proyecto.
     */
    private void intentarCargaInicialAutomatica(Path politicasIndicadas, Path catalogoIndicado) {
        Path pol = politicasIndicadas != null
                ? politicasIndicadas
                : LocalizadorArchivos.buscarPoliticas().orElse(null);
        Path cat = catalogoIndicado != null
                ? catalogoIndicado
                : LocalizadorArchivos.buscarCatalogo().orElse(null);

        if (pol != null && cat != null) {
            cargarDatos(pol, cat);
        } else {
            lblArchivosCargados.setText("No se encontró data/" + LocalizadorArchivos.ARCHIVO_POLITICAS
                    + " o data/" + LocalizadorArchivos.ARCHIVO_CATALOGO
                    + ". Usa los botones de carga para elegirlos.");
        }
    }

    private void seleccionarArchivoPoliticas() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Seleccionar resultado_politicas.json");
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            Path elegida = chooser.getSelectedFile().toPath();
            if (rutaCatalogoActual == null) {
                // Primero junto al archivo elegido; si no, en la carpeta data/ del proyecto
                Path junto = elegida.getParent() == null ? null
                        : elegida.getParent().resolve(LocalizadorArchivos.ARCHIVO_CATALOGO);
                Path catAuto = (junto != null && Files.isRegularFile(junto))
                        ? junto
                        : LocalizadorArchivos.buscarCatalogo().orElse(null);
                if (catAuto != null) {
                    cargarDatos(elegida, catAuto);
                    return;
                }
            }
            rutaPoliticasActual = elegida;
            if (rutaCatalogoActual != null) {
                cargarDatos(rutaPoliticasActual, rutaCatalogoActual);
            } else {
                lblArchivosCargados.setText("Políticas seleccionadas: " + elegida + " | Falta catálogo output_schedule.json");
            }
        }
    }

    private void seleccionarArchivoCatalogo() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Seleccionar output_schedule.json");
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            Path elegida = chooser.getSelectedFile().toPath();
            rutaCatalogoActual = elegida;
            if (rutaPoliticasActual != null) {
                cargarDatos(rutaPoliticasActual, rutaCatalogoActual);
            } else {
                lblArchivosCargados.setText("Catálogo seleccionado: " + elegida + " | Falta resultado_politicas.json");
            }
        }
    }

    public void cargarDatos(Path rutaPoliticas, Path rutaCatalogo) {
        if (rutaPoliticas == null || rutaCatalogo == null) {
            JOptionPane.showMessageDialog(
                    this,
                    "Debes indicar tanto resultado_politicas.json como output_schedule.json.",
                    "Archivos faltantes",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        try {
            Map<String, InfoGrupoCatalogo> mapaGrupos = catalogoLoader.cargarMapaGrupos(rutaCatalogo);
            List<CombinacionEval> cargadas = politicasLoader.cargarYUnificar(rutaPoliticas, mapaGrupos);

            this.rutaPoliticasActual = rutaPoliticas;
            this.rutaCatalogoActual = rutaCatalogo;
            this.combinacionesOriginales = new ArrayList<>(cargadas);

            // Cada curso recibe un color fijo para todas las combinaciones
            Set<String> codigos = new LinkedHashSet<>();
            for (CombinacionEval c : combinacionesOriginales) {
                c.getCursos().forEach(curso -> codigos.add(curso.getCodigo()));
            }
            panelHorario.definirCursosConocidos(codigos);
            actualizarResumenEstados();

            lblArchivosCargados.setText(
                    "Políticas: " + rutaPoliticas.getFileName() +
                            " | Catálogo: " + rutaCatalogo.getFileName() +
                            " | Total combinaciones: " + combinacionesOriginales.size()
            );

            aplicarOrdenYFiltros();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(
                    this,
                    "Error al cargar o unificar los datos:\n" + ex.getMessage(),
                    "Error de carga",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }

    private void aplicarOrdenYFiltros() {
        TipoCriterio criterioElegido = (TipoCriterio) comboCriterio.getSelectedItem();
        if (criterioElegido != null) {
            ordenamientoService.setCriterio(criterioElegido);
        }

        FiltroCombinacion filtroActivo = null;

        String estadoSel = (String) comboEstado.getSelectedItem();
        if ("VALIDAS".equals(estadoSel)) {
            filtroActivo = new FiltroEstadoPoliticas(true);
        } else if ("RECHAZADAS".equals(estadoSel)) {
            filtroActivo = new FiltroEstadoPoliticas(false);
        }

        String codigoTexto = txtFiltroCodigo.getText() != null ? txtFiltroCodigo.getText().trim() : "";
        if (!codigoTexto.isEmpty()) {
            FiltroCombinacion filtroCodigo = new FiltroCodigoCurso(codigoTexto);
            filtroActivo = (filtroActivo == null) ? filtroCodigo : filtroActivo.and(filtroCodigo);
        }

        List<CombinacionEval> filtradas = (filtroActivo == null)
                ? new ArrayList<>(combinacionesOriginales)
                : filtroService.filtrar(combinacionesOriginales, filtroActivo);

        this.combinacionesMostradas = ordenamientoService.ordenar(filtradas);
        refrescarTablaCombinaciones();
    }

    private String formatearRazon(CombinacionEval comb) {
        String r = comb.getRazon();
        if (r == null || r.isBlank()) {
            return comb.isCumplePoliticas() ? "Ninguna" : "Sin razón especificada";
        }
        return r.trim();
    }

    /** "50 válidas · 12 rechazadas" + las razones de rechazo más comunes (sobre todos los datos). */
    private void actualizarResumenEstados() {
        long validas = combinacionesOriginales.stream().filter(CombinacionEval::isCumplePoliticas).count();
        long rechazadas = combinacionesOriginales.size() - validas;

        StringBuilder html = new StringBuilder("<html><b><font color='#1e7a3c'>")
                .append(validas).append(" válidas</font></b> &nbsp;·&nbsp; <b><font color='#a12a2a'>")
                .append(rechazadas).append(" rechazadas</font></b>");

        Map<String, List<CombinacionEval>> porRazon =
                ordenamientoService.agruparRechazadasPorRazon(combinacionesOriginales);
        int mostradas = 0;
        for (Map.Entry<String, List<CombinacionEval>> entrada : porRazon.entrySet()) {
            if (mostradas++ == 3) {
                html.append("<br/>…");
                break;
            }
            html.append("<br/>• ").append(entrada.getKey())
                    .append(" (").append(entrada.getValue().size()).append(")");
        }
        lblResumenEstados.setText(html.append("</html>").toString());
    }

    /** Texto del encabezado de la columna del criterio. */
    private String encabezadoCriterio(CriterioOrdenamiento criterio) {
        if (criterio instanceof OrdenMenosDias) return "Días";
        if (criterio instanceof OrdenMenosHuecos) return "Huecos";
        if (criterio instanceof OrdenHoraPromedioInicio) return "Inicio prom.";
        return "Créditos";
    }

    /** Valor de la combinación según el criterio, para que se entienda por qué quedó en ese orden. */
    private String valorCriterio(CriterioOrdenamiento criterio, CombinacionEval c) {
        if (criterio instanceof OrdenMenosDias dias) {
            return String.valueOf(dias.contarDiasUnicos(c));
        }
        if (criterio instanceof OrdenMenosHuecos huecos) {
            return formatearDuracion(huecos.calcularTotalHuecosMin(c));
        }
        if (criterio instanceof OrdenHoraPromedioInicio promedio) {
            double minutos = promedio.calcularPromedioInicio(c);
            return minutos == Double.MAX_VALUE ? "—" : PanelHorarioSemanal.formatearHora((int) Math.round(minutos));
        }
        return String.valueOf(c.obtenerTotalCreditos());
    }

    /** 100 -> "1 h 40 min", 0 -> "0 min". */
    private static String formatearDuracion(int minutos) {
        if (minutos < 60) {
            return minutos + " min";
        }
        int resto = minutos % 60;
        return (minutos / 60) + " h" + (resto == 0 ? "" : " " + resto + " min");
    }

    private void refrescarTablaCombinaciones() {
        // Recordar qué combinación estaba seleccionada para no perderla al reordenar/filtrar
        Integer idAnterior = null;
        int filaAnterior = tablaCombinaciones.getSelectedRow();
        if (filaAnterior >= 0 && filaAnterior < modeloTablaCombinaciones.getRowCount()) {
            idAnterior = (Integer) modeloTablaCombinaciones.getValueAt(filaAnterior, 0);
        }

        CriterioOrdenamiento criterio = ordenamientoService.getCriterioActual();
        tablaCombinaciones.getColumnModel().getColumn(COLUMNA_CRITERIO)
                .setHeaderValue(encabezadoCriterio(criterio));
        tablaCombinaciones.getTableHeader().repaint();

        modeloTablaCombinaciones.setRowCount(0);
        int filaASeleccionar = 0;
        for (int i = 0; i < combinacionesMostradas.size(); i++) {
            CombinacionEval c = combinacionesMostradas.get(i);
            String estadoStr = c.isCumplePoliticas() ? "VÁLIDA" : "RECHAZADA";
            modeloTablaCombinaciones.addRow(new Object[]{
                    c.getIdCombinacion(),
                    estadoStr,
                    c.obtenerTotalCreditos(),
                    valorCriterio(criterio, c),
                    formatearRazon(c)
            });
            if (idAnterior != null && c.getIdCombinacion() == idAnterior) {
                filaASeleccionar = i;
            }
        }

        if (!combinacionesMostradas.isEmpty()) {
            tablaCombinaciones.setRowSelectionInterval(filaASeleccionar, filaASeleccionar);
            tablaCombinaciones.scrollRectToVisible(tablaCombinaciones.getCellRect(filaASeleccionar, 0, true));
            actualizarVistaSeleccionada();
        } else {
            bannerEstado.mostrar(null);
            panelHorario.limpiar();
        }
    }

    private void actualizarVistaSeleccionada() {
        int fila = tablaCombinaciones.getSelectedRow();
        if (fila < 0 || fila >= combinacionesMostradas.size()) {
            return;
        }
        CombinacionEval seleccionada = combinacionesMostradas.get(fila);

        bannerEstado.mostrar(seleccionada);
        panelHorario.mostrarCombinacion(seleccionada);
    }
}
