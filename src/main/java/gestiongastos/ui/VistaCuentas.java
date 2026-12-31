package gestiongastos.ui;

import java.io.File;
import java.io.IOException;
import gestiongastos.servicio.ErrorActualizacionAlertasException;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Modality;
import javafx.stage.Stage;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

import gestiongastos.servicio.GestionCuentas;
import gestiongastos.modelo.CuentaCompartida;
import gestiongastos.modelo.Gasto;
import gestiongastos.adapters.importacion.LectorGastos;
import gestiongastos.servicio.FactoriaLectorCSV;
import gestiongastos.servicio.FactoriaLectorGastos;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.stage.FileChooser;

public class VistaCuentas {

    @FXML private TextField nombre;
    @FXML private TextField personas;
    @FXML private TextField porcentajes;
    @FXML private ComboBox<CuentaCompartida> cuentas;
    @FXML private ComboBox<String> pagador;
    @FXML private TextField importe;
    @FXML private TextField categoria;
    @FXML private DatePicker fecha;
    @FXML private ListView<String> saldos;
    @FXML private ListView<String> movimientos;
    @FXML private Label reparto;
    @FXML private Label resumen;

    private GestionCuentas gestion;

    public static void mostrar(Stage principal, GestionCuentas gestion) {
        try {
            FXMLLoader cargador = new FXMLLoader(VistaCuentas.class.getResource("cuentas.fxml"));
            Stage ventana = new Stage();
            ventana.initOwner(principal);
            ventana.initModality(Modality.WINDOW_MODAL);
            ventana.setTitle("Cuentas e importación");
            ventana.setScene(new Scene(cargador.load()));
            VistaCuentas vista = cargador.getController();
            vista.iniciar(gestion);
            ventana.showAndWait();
        } catch (IOException | IllegalStateException error) {
            new Alert(Alert.AlertType.ERROR, "No se pudieron abrir las cuentas: " + error.getMessage()).showAndWait();
        }
    }

    public void iniciar(GestionCuentas gestion) {
        this.gestion = gestion;
        fecha.setValue(LocalDate.now());
        cuentas.setOnAction(evento -> mostrarCuenta());
        cargarCuentas("");
    }

    private void cargarCuentas(String seleccion) {
        cuentas.getItems().setAll(gestion.getCuentas());
        cuentas.getSelectionModel().selectFirst();
        for (CuentaCompartida cuenta : cuentas.getItems()) {
            if (cuenta.getNombre().equals(seleccion)) {
                cuentas.setValue(cuenta);
            }
        }
        mostrarCuenta();
    }

    private void mostrarCuenta() {
        CuentaCompartida cuenta = cuentas.getValue();
        List<Gasto> gastos = gestion.getGastos();
        BigDecimal total = gastos.stream().map(Gasto::getCantidad).reduce(BigDecimal.ZERO, BigDecimal::add);
        resumen.setText("Total personal y compartido: " + gastos.size() + " gastos · " + total + " €");
        saldos.getItems().clear();
        movimientos.getItems().clear();
        if (cuenta == null) {
            return;
        }

        String elegido = pagador.getValue();
        pagador.getItems().setAll(cuenta.getPersonas());
        if (elegido != null && cuenta.getPersonas().contains(elegido)) {
            pagador.setValue(elegido);
        } else {
            pagador.getSelectionModel().selectFirst();
        }
        reparto.setText(cuenta.getPorcentajes().isEmpty() ? "Partes iguales" : "Por porcentajes");
        cuenta.calcularSaldos(gastos).forEach((persona, saldo) -> {
            int posicion = cuenta.getPersonas().indexOf(persona);
            String parte = cuenta.getPorcentajes().isEmpty() ? "" : " (" + cuenta.getPorcentajes().get(posicion) + "%)";
            saldos.getItems().add(persona + parte + "   " + saldo + " €");
        });
        gastos.stream().filter(g -> cuenta.getNombre().equals(g.getCuenta()))
                .forEach(g -> movimientos.getItems().add(g.getFecha() + "   " + g.getCategoria()
                        + "   ·   " + g.getPagador() + "   ·   " + g.getCantidad() + " €"));
    }

    @FXML
    private void crearCuenta() {
        try {
            List<String> nombres = Arrays.asList(personas.getText().split(",", -1));
            List<BigDecimal> partes = List.of();
            if (!porcentajes.getText().isBlank()) {
                partes = Arrays.stream(porcentajes.getText().split(",", -1))
                        .map(String::trim).map(BigDecimal::new).toList();
            }
            gestion.crearCuenta(nombre.getText(), nombres, partes);
            cargarCuentas(nombre.getText().trim());
            nombre.clear();
            personas.clear();
            porcentajes.clear();
        } catch (Exception e) {
            mostrarError(e);
        }
    }

    @FXML
    private void registrar() {
        try {
            BigDecimal cantidad = new BigDecimal(importe.getText().trim().replace(',', '.'));
            gestion.registrarGasto(cuentas.getValue(), pagador.getValue(), cantidad,
                    fecha.getValue(), categoria.getText());
            importe.clear();
            categoria.clear();
            mostrarCuenta();
        } catch (Exception e) {
            mostrarError(e);
        }
    }

    @FXML
    private void importar() {
        FileChooser selector = new FileChooser();
        selector.getExtensionFilters().add(new FileChooser.ExtensionFilter("Gastos CSV", "*.csv"));
        File fichero = selector.showOpenDialog(cuentas.getScene().getWindow());
        if (fichero == null) {
            return;
        }
        Alert aviso = new Alert(Alert.AlertType.CONFIRMATION,
                "Si ya importaste este archivo, se repetirán los gastos. ¿Continuar?");
        aviso.setHeaderText(fichero.getName());
        if (aviso.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) {
            return;
        }
        try {
            FactoriaLectorGastos factoria = new FactoriaLectorCSV();
            LectorGastos lector = factoria.crearLector();
            int numero = gestion.importar(fichero.toPath(), lector);
            cargarCuentas("");
            new Alert(Alert.AlertType.INFORMATION, "Gastos importados: " + numero).showAndWait();
        } catch (Exception e) {
            mostrarError(e);
        }
    }

    private void mostrarError(Exception e) {
        if (e instanceof ErrorActualizacionAlertasException) {
            importe.clear();
            categoria.clear();
            cargarCuentas("");
            new Alert(Alert.AlertType.WARNING, "Los datos se han guardado, pero ha fallado la comprobación "
                    + "de alertas. No repitas la operación.").showAndWait();
            return;
        }
        String mensaje = e.getMessage();
        if (e instanceof NumberFormatException || e instanceof ArithmeticException) {
            mensaje = "Revisa los números. El importe debe tener como máximo dos decimales.";
        }
        new Alert(Alert.AlertType.ERROR, mensaje).showAndWait();
    }
}
