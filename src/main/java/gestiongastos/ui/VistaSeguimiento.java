package gestiongastos.ui;

import java.io.IOException;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.Month;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

import gestiongastos.adapters.repository.exceptions.ErrorPersistenciaException;
import gestiongastos.modelo.Categoria;
import gestiongastos.modelo.Gasto;
import gestiongastos.modelo.alertas.AlertaGasto;
import gestiongastos.modelo.alertas.NotificacionGasto;
import gestiongastos.modelo.alertas.PeriodicidadAlerta;
import gestiongastos.servicio.ConsultaGastos.Resultado;
import gestiongastos.servicio.ConsultaGastos.TotalCategoria;
import gestiongastos.servicio.SeguimientoGastos;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.Tab;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

public class VistaSeguimiento {
    private static final Locale ESPANOL = Locale.forLanguageTag("es-ES");
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/uuuu");
    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm")
            .withZone(ZoneId.systemDefault());

    private final SeguimientoGastos seguimiento;
    private final Parent contenido;

    @FXML private ListView<Month> meses;
    @FXML private ListView<Categoria> categorias;
    @FXML private DatePicker desde;
    @FXML private DatePicker hasta;
    @FXML private TableView<Gasto> tablaGastos;
    @FXML private BarChart<String, Number> grafica;
    @FXML private Label resumen;
    @FXML private TextField limite;
    @FXML private ComboBox<PeriodicidadAlerta> periodicidad;
    @FXML private ComboBox<Categoria> categoriaAlerta;
    @FXML private TableView<AlertaGasto> tablaAlertas;
    @FXML private Button desactivar;
    @FXML private Tab pestanaHistorial;
    @FXML private TableView<NotificacionGasto> tablaHistorial;
    @FXML private Button marcarLeida;

    public VistaSeguimiento(SeguimientoGastos seguimiento) throws IOException {
        this.seguimiento = Objects.requireNonNull(seguimiento);
        FXMLLoader cargador = new FXMLLoader(VistaSeguimiento.class.getResource("seguimiento.fxml"));
        cargador.setController(this);
        contenido = cargador.load();
        actualizar();
    }

    public Parent contenido() {
        return contenido;
    }

    /** Refresca la vista desde los repositorios. Invocar en el hilo de JavaFX. */
    @FXML
    public void actualizar() {
        realizar(() -> {
            cargarCategorias();
            cargarAlertas();
            cargarHistorial();
            cargarGastos();
        });
    }

    @FXML
    private void initialize() {
        meses.getItems().setAll(Month.values());
        meses.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        meses.setCellFactory(lista -> new ListCell<>() {
            @Override
            protected void updateItem(Month mes, boolean vacia) {
                super.updateItem(mes, vacia);
                setText(vacia || mes == null ? null : mes.getDisplayName(TextStyle.FULL, ESPANOL));
            }
        });
        categorias.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        periodicidad.getItems().setAll(PeriodicidadAlerta.values());
        periodicidad.setValue(PeriodicidadAlerta.SEMANAL);

        tablaGastos.getColumns().add(columna("Fecha", Gasto::getFecha, fecha -> fecha.format(FECHA)));
        tablaGastos.getColumns().add(columna("Categoría", gasto -> gasto.getCategoria().getNombre()));
        tablaGastos.getColumns().add(columna("Cuenta", g -> g.getCuenta() == null ? "Personal" : g.getCuenta()));
        tablaGastos.getColumns().add(columna("Pagador", g -> g.getPagador() == null ? "" : g.getPagador()));
        tablaGastos.getColumns().add(columna("Importe", Gasto::getCantidad, VistaSeguimiento::moneda));

        tablaAlertas.getColumns().add(columna("Periodo", alerta -> alerta.periodicidad().toString()));
        tablaAlertas.getColumns().add(columna("Categoría", alerta -> nombreCategoria(alerta.categoriaId())));
        tablaAlertas.getColumns().add(columna("Límite", AlertaGasto::limite, VistaSeguimiento::moneda));
        tablaAlertas.getColumns().add(columna("Estado", alerta -> alerta.activa() ? "Activa" : "Inactiva"));
        desactivar.setDisable(true);
        tablaAlertas.getSelectionModel().selectedItemProperty().addListener((observable, anterior, actual) ->
                desactivar.setDisable(actual == null || !actual.activa()));

        tablaHistorial.getColumns().add(columna("Registrada", aviso -> FECHA_HORA.format(aviso.registradaEn())));
        tablaHistorial.getColumns().add(columna("Periodo", aviso -> aviso.periodicidad().toString()));
        tablaHistorial.getColumns().add(columna("Desde", aviso -> aviso.periodo().inicio().format(FECHA)));
        tablaHistorial.getColumns().add(columna("Hasta", aviso -> aviso.periodo().fin().format(FECHA)));
        tablaHistorial.getColumns().add(columna("Categoría", aviso -> nombreCategoria(aviso.categoriaId())));
        tablaHistorial.getColumns().add(columna("Límite", NotificacionGasto::limite, VistaSeguimiento::moneda));
        tablaHistorial.getColumns().add(columna("Total", NotificacionGasto::total, VistaSeguimiento::moneda));
        tablaHistorial.getColumns().add(columna("Estado", aviso -> aviso.leida() ? "Leída" : "Pendiente"));
        marcarLeida.setDisable(true);
        tablaHistorial.getSelectionModel().selectedItemProperty().addListener((observable, anterior, actual) ->
                marcarLeida.setDisable(actual == null || actual.leida()));

        tablaGastos.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        tablaAlertas.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        tablaHistorial.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
    }

    @FXML
    private void aplicarFiltros() {
        realizar(this::cargarGastos);
    }

    @FXML
    private void limpiarFiltros() {
        meses.getSelectionModel().clearSelection();
        categorias.getSelectionModel().clearSelection();
        desde.setValue(null);
        hasta.setValue(null);
        aplicarFiltros();
    }

    @FXML
    private void quitarCategoriaAlerta() {
        categoriaAlerta.getSelectionModel().clearSelection();
        categoriaAlerta.setValue(null);
    }

    @FXML
    private void crearAlerta() {
        realizar(() -> {
            BigDecimal importe;
            try {
                importe = new BigDecimal(limite.getText().strip().replace(',', '.'));
            } catch (NumberFormatException error) {
                throw new IllegalArgumentException("Introduce un importe válido, por ejemplo 150,00", error);
            }
            Categoria categoria = categoriaAlerta.getValue();
            Long idCategoria = categoria == null ? null : categoria.getId();
            seguimiento.alertas().crear(periodicidad.getValue(), importe, idCategoria);
            limite.clear();
            cargarAlertas();
            seguimiento.comprobarPeriodoActual();
            cargarHistorial();
        });
    }

    @FXML
    private void desactivarAlerta() {
        AlertaGasto alerta = tablaAlertas.getSelectionModel().getSelectedItem();
        if (alerta != null) {
            realizar(() -> {
                seguimiento.alertas().desactivar(alerta.id());
                cargarAlertas();
            });
        }
    }

    @FXML
    private void marcarComoLeida() {
        NotificacionGasto aviso = tablaHistorial.getSelectionModel().getSelectedItem();
        if (aviso != null) {
            realizar(() -> {
                seguimiento.alertas().marcarLeida(aviso.id());
                cargarHistorial();
            });
        }
    }

    @FXML
    private void comprobarAlertas() {
        realizar(() -> {
            seguimiento.comprobarPeriodoActual();
            cargarHistorial();
        });
    }

    private void cargarCategorias() {
        List<Long> seleccion = idsSeleccionados();
        Categoria categoriaAnterior = categoriaAlerta.getValue();
        List<Categoria> disponibles = seguimiento.consulta().getCategorias();
        categorias.getItems().setAll(disponibles);
        categorias.getSelectionModel().clearSelection();
        for (Categoria categoria : disponibles) {
            if (seleccion.contains(categoria.getId())) {
                categorias.getSelectionModel().select(categoria);
            }
        }
        categoriaAlerta.getItems().setAll(disponibles);
        if (categoriaAnterior != null) {
            categoriaAlerta.setValue(disponibles.stream()
                    .filter(categoria -> categoria.getId() == categoriaAnterior.getId())
                    .findFirst().orElse(null));
        }
    }

    private void cargarGastos() {
        Resultado resultado = seguimiento.consulta().consultar(
                List.copyOf(meses.getSelectionModel().getSelectedItems()), idsSeleccionados(),
                desde.getValue(), hasta.getValue());
        tablaGastos.getItems().setAll(resultado.gastos());
        cargarGrafica(resultado.totales());
        BigDecimal total = resultado.totales().stream()
                .map(TotalCategoria::importe)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        int numeroGastos = resultado.gastos().size();
        resumen.setText((numeroGastos == 1 ? "1 gasto" : numeroGastos + " gastos") + " · " + moneda(total));
    }

    private void cargarGrafica(List<TotalCategoria> totales) {
        grafica.getData().clear();
        if (totales.isEmpty()) {
            return;
        }
        Map<String, Long> repeticiones = totales.stream()
                .collect(Collectors.groupingBy(total -> total.categoria().getNombre(), Collectors.counting()));
        XYChart.Series<String, Number> serie = new XYChart.Series<>();
        for (TotalCategoria total : totales) {
            Categoria categoria = total.categoria();
            String nombre = categoria.getNombre();
            String etiqueta = repeticiones.get(nombre) == 1 ? nombre : nombre + " (#" + categoria.getId() + ")";
            serie.getData().add(new XYChart.Data<>(etiqueta, total.importe()));
        }
        grafica.getData().add(serie);
    }

    private void cargarAlertas() throws ErrorPersistenciaException {
        tablaAlertas.getItems().setAll(seguimiento.alertas().getAlertas());
    }

    private void cargarHistorial() throws ErrorPersistenciaException {
        List<NotificacionGasto> historial = seguimiento.alertas().getHistorial();
        tablaHistorial.getItems().setAll(historial);
        long pendientes = historial.stream().filter(aviso -> !aviso.leida()).count();
        pestanaHistorial.setText(pendientes == 0 ? "Historial" : "Historial (" + pendientes + ")");
    }

    private List<Long> idsSeleccionados() {
        return categorias.getSelectionModel().getSelectedItems().stream().map(Categoria::getId).toList();
    }

    private String nombreCategoria(Long id) {
        if (id == null) {
            return "Todas";
        }
        return categorias.getItems().stream().filter(categoria -> categoria.getId() == id)
                .map(Categoria::getNombre).findFirst().orElse("#" + id);
    }

    private static String moneda(BigDecimal importe) {
        return NumberFormat.getCurrencyInstance(ESPANOL).format(importe);
    }

    private static <T> TableColumn<T, String> columna(String titulo, Function<T, String> obtener) {
        return columna(titulo, obtener, Function.identity());
    }

    private static <T, V> TableColumn<T, V> columna(String titulo, Function<T, V> obtener,
            Function<V, String> formatear) {
        TableColumn<T, V> columna = new TableColumn<>(titulo);
        columna.setCellValueFactory(celda -> new ReadOnlyObjectWrapper<>(obtener.apply(celda.getValue())));
        columna.setCellFactory(c -> new TableCell<>() {
            @Override
            protected void updateItem(V valor, boolean vacia) {
                super.updateItem(valor, vacia);
                setText(vacia || valor == null ? null : formatear.apply(valor));
            }
        });
        return columna;
    }

    private void realizar(Accion accion) {
        try {
            accion.ejecutar();
        } catch (IllegalArgumentException error) {
            mostrarError(error.getMessage());
        } catch (ErrorPersistenciaException error) {
            mostrarError("No se pudo completar la operación en la base de datos. " + error.getLocalizedMessage());
        }
    }

    private void mostrarError(String mensaje) {
        Alert dialogo = new Alert(Alert.AlertType.ERROR);
        dialogo.setTitle("Gestión de gastos");
        dialogo.setHeaderText(null);
        dialogo.setContentText(mensaje);
        if (contenido.getScene() != null) {
            dialogo.initOwner(contenido.getScene().getWindow());
        }
        dialogo.showAndWait();
    }

    @FunctionalInterface
    private interface Accion {
        void ejecutar() throws ErrorPersistenciaException;
    }
    
    public Gasto getGastoSeleccionado() {
        return tablaGastos.getSelectionModel().getSelectedItem();
    }
}
