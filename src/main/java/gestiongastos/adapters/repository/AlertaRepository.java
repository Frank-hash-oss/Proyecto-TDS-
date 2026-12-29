package gestiongastos.adapters.repository;

import java.util.List;

import gestiongastos.adapters.repository.exceptions.ErrorPersistenciaException;
import gestiongastos.modelo.alertas.AlertaGasto;
import gestiongastos.modelo.alertas.NotificacionGasto;

public interface AlertaRepository {

    List<AlertaGasto> getAlertas() throws ErrorPersistenciaException;

    AlertaGasto addAlerta(AlertaGasto alerta) throws ErrorPersistenciaException;

    void desactivar(long id) throws ErrorPersistenciaException;

    List<NotificacionGasto> getNotificaciones() throws ErrorPersistenciaException;

    /**
     * Guarda el lote de forma atómica. Una alerta genera como máximo una notificación
     * por fecha de inicio del periodo, incluso si se vuelve a evaluar el mismo lote.
     */
    void registrarNotificaciones(List<NotificacionGasto> notificaciones) throws ErrorPersistenciaException;

    void marcarLeida(long id) throws ErrorPersistenciaException;
}
