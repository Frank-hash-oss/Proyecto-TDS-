package gestiongastos;

import gestiongastos.ui.FormularioCategoria;
import gestiongastos.ui.VistaSeguimiento;
import gestiongastos.ui.VistaCuentas;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.stage.Stage;
import gestiongastos.ui.FormularioGasto;
import gestiongastos.ui.DialogoEliminarGasto;

public class App extends Application {

    @Override
    public void start(Stage ventana) {
        try {
            ConfiguracionAplicacion configuracion =
                    ConfiguracionAplicacion.getInstancia();

            VistaSeguimiento vista = new VistaSeguimiento(
                    configuracion.getSeguimiento());

            Button nuevaCategoria = new Button("Nueva categoria");

            nuevaCategoria.setOnAction(evento -> {
                boolean guardada = FormularioCategoria.mostrar(
                        ventana,
                        configuracion.getGestion());

                if (guardada) {
                    vista.actualizar();
                }
            });

            Button nuevoGasto = new Button("Nuevo gasto");

            nuevoGasto.setOnAction(evento -> {
                boolean guardado = FormularioGasto.mostrar(
                        ventana,
                        configuracion.getGestion());

                if (guardado) {
                    vista.actualizar();
                }
            });
            
            Button editarGasto = new Button("Editar gasto");

            editarGasto.setOnAction(evento -> {
                boolean guardado = FormularioGasto.editar(
                        ventana,
                        configuracion.getGestion(),
                        vista.getGastoSeleccionado());

                if (guardado) {
                    vista.actualizar();
                }
            });
            
            Button eliminarGasto = new Button("Eliminar gasto");

            eliminarGasto.setOnAction(evento -> {
                boolean eliminado = DialogoEliminarGasto.mostrar(
                        ventana,
                        configuracion.getGestion(),
                        vista.getGastoSeleccionado());

                if (eliminado) {
                    vista.actualizar();
                }
            });
            
            Button cuentas = new Button("Cuentas e importación");
            cuentas.setOnAction(evento -> {
                VistaCuentas.mostrar(ventana, configuracion.getCuentas());
                vista.actualizar();
            });

            HBox barra = new HBox(10);
            barra.setPadding(new Insets(10));
            barra.getChildren().addAll(
                    nuevaCategoria, nuevoGasto, editarGasto, eliminarGasto, cuentas);

            BorderPane contenido = new BorderPane();
            contenido.setTop(barra);
            contenido.setCenter(vista.contenido());

            ventana.setTitle("Gestion de Gastos");
            ventana.setScene(new Scene(contenido));
            ventana.setMinWidth(840);
            ventana.setMinHeight(620);
            ventana.show();

        } catch (Exception error) {
            error.printStackTrace();

            Alert aviso = new Alert(Alert.AlertType.ERROR);
            aviso.setTitle("Error de inicio");
            aviso.setHeaderText("No se pudo iniciar la aplicacion");
            aviso.setContentText(
                    "Consulta la consola para ver el detalle del error.");
            aviso.showAndWait();

            javafx.application.Platform.exit();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}