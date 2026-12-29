package gestiongastos.servicio;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;

import gestiongastos.adapters.repository.AlertaRepository;
import gestiongastos.adapters.repository.exceptions.ErrorPersistenciaException;
import gestiongastos.modelo.Gasto;
import gestiongastos.modelo.alertas.AlertaGasto;
import gestiongastos.modelo.alertas.EstrategiaPeriodo;
import gestiongastos.modelo.alertas.NotificacionGasto;
import gestiongastos.modelo.alertas.PeriodicidadAlerta;
import gestiongastos.modelo.alertas.PeriodoAlerta;

public class ServicioAlertas {
    private final AlertaRepository repositorio;
    private final Clock reloj;

    public ServicioAlertas(AlertaRepository repositorio, Clock reloj) {
        this.repositorio = Objects.requireNonNull(repositorio);
        this.reloj = Objects.requireNonNull(reloj);
    }

    public AlertaGasto crear(PeriodicidadAlerta periodicidad, BigDecimal limite, Long categoriaId)
            throws ErrorPersistenciaException {
        return repositorio.addAlerta(new AlertaGasto(0, periodicidad, limite, categoriaId, true));
    }

    public void desactivar(long id) throws ErrorPersistenciaException {
        repositorio.desactivar(id);
    }

    public List<AlertaGasto> getAlertas() throws ErrorPersistenciaException {
        return repositorio.getAlertas();
    }

    public List<NotificacionGasto> getHistorial() throws ErrorPersistenciaException {
        return repositorio.getNotificaciones();
    }

    public void marcarLeida(long id) throws ErrorPersistenciaException {
        repositorio.marcarLeida(id);
    }

    /**
     * Reevalúa los periodos indicados con el estado de los gastos ya guardados.
     * En una edición se deben indicar las fechas anterior y nueva.
     */
    public void evaluar(List<? extends Gasto> gastos, Collection<LocalDate> fechas) throws ErrorPersistenciaException {
        List<LocalDate> fechasAfectadas = List.copyOf(fechas);
        if (fechasAfectadas.isEmpty()) {
            return;
        }

        Instant ahora = reloj.instant();
        List<NotificacionGasto> nuevas = new ArrayList<>();
        for (AlertaGasto alerta : repositorio.getAlertas()) {
            if (alerta.activa()) {
                EstrategiaPeriodo estrategia = alerta.periodicidad();
                List<PeriodoAlerta> periodos = fechasAfectadas.stream()
                        .map(estrategia::periodoDe)
                        .distinct()
                        .toList();
                for (PeriodoAlerta periodo : periodos) {
                    BigDecimal total = gastos.stream()
                            .filter(alerta::incluye)
                            .filter(gasto -> periodo.contiene(gasto.getFecha()))
                            .map(Gasto::getCantidad)
                            .reduce(BigDecimal.ZERO, BigDecimal::add);
                    if (total.compareTo(alerta.limite()) > 0) {
                        nuevas.add(new NotificacionGasto(0, alerta.id(), alerta.periodicidad(),
                                alerta.categoriaId(), periodo, alerta.limite(), total, ahora, false));
                    }
                }
            }
        }
        repositorio.registrarNotificaciones(nuevas);
    }
}
