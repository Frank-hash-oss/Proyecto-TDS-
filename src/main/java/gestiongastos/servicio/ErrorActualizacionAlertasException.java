package gestiongastos.servicio;

import gestiongastos.adapters.repository.exceptions.ErrorPersistenciaException;

public class ErrorActualizacionAlertasException
        extends ErrorPersistenciaException {

    public ErrorActualizacionAlertasException(Exception causa) {
        super(new Exception(
                "El cambio del gasto ya está guardado, "
                + "pero no se pudieron comprobar las alertas. "
                + "No repitas la operacion de guardado.",
                causa));
    }
}