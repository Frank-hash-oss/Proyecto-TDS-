package gestiongastos.ui;

import gestiongastos.adapters.repository.exceptions.ElementoNoEncontradoException;
import gestiongastos.adapters.repository.exceptions.ErrorPersistenciaException;
import gestiongastos.modelo.Gasto;
import gestiongastos.servicio.ErrorActualizacionAlertasException;
import gestiongastos.servicio.GestionGastos;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.stage.Window;

public class DialogoEliminarGasto {

    public static boolean mostrar(
            Window ventana, GestionGastos gestion, Gasto gasto) {

        if (gasto == null) {
            mostrarMensaje(
                    ventana,
                    Alert.AlertType.INFORMATION,
                    "Selecciona un gasto de la tabla para eliminarlo.");

            return false;
        }

        Alert confirmacion = new Alert(Alert.AlertType.CONFIRMATION);
        confirmacion.initOwner(ventana);
        confirmacion.setTitle("Eliminar gasto");
        confirmacion.setHeaderText("¿Quieres eliminar este gasto?");
        confirmacion.setContentText(
                "Importe: " + gasto.getCantidad().toPlainString() + " €"
                + "\nFecha: " + gasto.getFecha()
                + "\nCategoria: " + gasto.getCategoria().getNombre()
                + "\n\nEsta operacion no se puede deshacer.");

        ButtonType respuesta = confirmacion.showAndWait()
                .orElse(ButtonType.CANCEL);

        if (respuesta != ButtonType.OK) {
            return false;
        }

        try {
            gestion.eliminarGasto(gasto.getId());
            return true;

        } catch (ErrorActualizacionAlertasException error) {
            mostrarMensaje(
                    ventana,
                    Alert.AlertType.WARNING,
                    "El gasto se ha eliminado, pero no se pudieron "
                    + "comprobar las alertas.");

            return true;

        } catch (ElementoNoEncontradoException error) {
            mostrarMensaje(
                    ventana, Alert.AlertType.ERROR, error.getMessage());

        } catch (ErrorPersistenciaException | IllegalStateException error) {
            error.printStackTrace();

            mostrarMensaje(
                    ventana,
                    Alert.AlertType.ERROR,
                    "No se pudo completar la operacion. "
                    + "Consulta la consola para ver el detalle.");
        }

        return false;
    }

    private static void mostrarMensaje(
            Window ventana, Alert.AlertType tipo, String mensaje) {

        Alert aviso = new Alert(tipo);
        aviso.initOwner(ventana);
        aviso.setTitle("Eliminar gasto");
        aviso.setHeaderText(null);
        aviso.setContentText(mensaje);
        aviso.showAndWait();
    }
}