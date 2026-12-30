package gestiongastos.ui;

import java.util.Optional;

import gestiongastos.adapters.repository.exceptions.ElementoExistenteException;
import gestiongastos.adapters.repository.exceptions.ErrorPersistenciaException;
import gestiongastos.servicio.GestionGastos;
import javafx.scene.control.Alert;
import javafx.scene.control.TextInputDialog;
import javafx.stage.Window;

public class FormularioCategoria {

    public static boolean mostrar(Window ventana, GestionGastos gestion) {
        TextInputDialog formulario = new TextInputDialog();

        formulario.initOwner(ventana);
        formulario.setTitle("Nueva categoria");
        formulario.setHeaderText("Crear una categoria de gastos");
        formulario.setContentText("Nombre:");

        Optional<String> respuesta = formulario.showAndWait();

        if (respuesta.isEmpty()) {
            return false;
        }

        try {
            gestion.crearCategoria(respuesta.get());
            return true;

        } catch (ElementoExistenteException error) {
            mostrarError(ventana, error.getMessage());

        } catch (IllegalArgumentException error) {
            mostrarError(ventana, error.getMessage());

        } catch (ErrorPersistenciaException | IllegalStateException error) {
            error.printStackTrace();

            mostrarError(
                    ventana,
                    "No se pudo completar el guardado de la categoria. "
                    + "Consulta la consola para ver el detalle.");
        }

        return false;
    }

    private static void mostrarError(Window ventana, String mensaje) {
        Alert aviso = new Alert(Alert.AlertType.ERROR);

        aviso.initOwner(ventana);
        aviso.setTitle("Categorias");
        aviso.setHeaderText(null);
        aviso.setContentText(mensaje);
        aviso.showAndWait();
    }
}