package gestiongastos.ui;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import gestiongastos.adapters.repository.exceptions.ElementoExistenteException;
import gestiongastos.adapters.repository.exceptions.ElementoNoEncontradoException;
import gestiongastos.adapters.repository.exceptions.ErrorPersistenciaException;
import gestiongastos.modelo.Categoria;
import gestiongastos.servicio.ErrorActualizacionAlertasException;
import gestiongastos.servicio.GestionGastos;
import javafx.geometry.Insets;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBar.ButtonData;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.stage.Window;
import gestiongastos.modelo.Gasto;

public class FormularioGasto {

	public static boolean mostrar(Window ventana, GestionGastos gestion) {
	    return mostrarFormulario(ventana, gestion, null);
	}

	public static boolean editar(
	        Window ventana, GestionGastos gestion, Gasto gasto) {

	    if (gasto == null) {
	        mostrarMensaje(
	                ventana,
	                Alert.AlertType.INFORMATION,
	                "Selecciona un gasto de la tabla para editarlo.");

	        return false;
	    }

	    return mostrarFormulario(ventana, gestion, gasto);
	}

	private static boolean mostrarFormulario(
	        Window ventana, GestionGastos gestion, Gasto gasto) {

	    boolean edicion = gasto != null;

	    try {
            ComboBox<Categoria> categorias = new ComboBox<>();
            categorias.getItems().setAll(gestion.getCategorias());

            if (categorias.getItems().isEmpty()) {
                mostrarMensaje(
                        ventana,
                        Alert.AlertType.INFORMATION,
                        "Crea primero una categoria para registrar gastos.");

                return false;
            }

            if (edicion) {
                for (Categoria categoria : categorias.getItems()) {
                    if (categoria.getId() == gasto.getCategoria().getId()) {
                        categorias.setValue(categoria);
                        break;
                    }
                }
            } else {
                categorias.getSelectionModel().selectFirst();
            }
            categorias.setMaxWidth(Double.MAX_VALUE);

            TextField importe = new TextField();
            importe.setPromptText("Ejemplo: 25,50");
            if (edicion) {
                importe.setText(gasto.getCantidad().toPlainString());
            }

            DatePicker fecha = new DatePicker(
                    edicion ? gasto.getFecha() : LocalDate.now());
            fecha.setEditable(false);

            GridPane campos = new GridPane();
            campos.setHgap(10);
            campos.setVgap(12);
            campos.setPadding(new Insets(15));

            campos.add(new Label("Importe (€):"), 0, 0);
            campos.add(importe, 1, 0);

            campos.add(new Label("Fecha:"), 0, 1);
            campos.add(fecha, 1, 1);

            campos.add(new Label("Categoria:"), 0, 2);
            campos.add(categorias, 1, 2);

            ButtonType guardar = new ButtonType(
                    "Guardar", ButtonData.OK_DONE);

            Dialog<ButtonType> formulario = new Dialog<>();
            formulario.initOwner(ventana);
            formulario.setTitle(edicion ? "Editar gasto" : "Nuevo gasto");

            formulario.setHeaderText(
                    edicion ? "Modificar los datos del gasto"
                            : "Registrar un gasto personal");
            formulario.getDialogPane().setContent(campos);
            formulario.getDialogPane().getButtonTypes().addAll(
                    guardar, ButtonType.CANCEL);

            Optional<ButtonType> respuesta = formulario.showAndWait();

            if (respuesta.isEmpty() || respuesta.get() != guardar) {
                return false;
            }

            BigDecimal cantidad = new BigDecimal(
                    importe.getText().strip().replace(',', '.'));

            Categoria categoria = categorias.getValue();

            if (categoria == null) {
                throw new IllegalArgumentException(
                        "Selecciona una categoria");
            }

            if (edicion) {
                gestion.modificarGasto(
                        gasto.getId(),
                        cantidad,
                        fecha.getValue(),
                        categoria.getId());
            } else {
                gestion.registrarGasto(
                        cantidad,
                        fecha.getValue(),
                        categoria.getId());
            }

            return true;

        } catch (ErrorActualizacionAlertasException error) {
            mostrarMensaje(
                    ventana,
                    Alert.AlertType.WARNING,
                    "El cambio del gasto se ha guardado, pero no se pudieron "
                    		+ "comprobar las alertas. No repitas la operacion.");

            return true;

        } catch (NumberFormatException error) {
            mostrarMensaje(
                    ventana,
                    Alert.AlertType.ERROR,
                    "Introduce un importe valido, por ejemplo 25,50.");

        } catch (IllegalArgumentException error) {
            mostrarMensaje(
                    ventana, Alert.AlertType.ERROR, error.getMessage());

        } catch (ElementoExistenteException
                | ElementoNoEncontradoException error) {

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
        aviso.setTitle("Gestion de gastos");
        aviso.setHeaderText(null);
        aviso.setContentText(mensaje);
        aviso.showAndWait();
    }
}