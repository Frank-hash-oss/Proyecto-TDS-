package gestiongastos.servicio;

import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

import gestiongastos.adapters.repository.CategoriaRepository;
import gestiongastos.adapters.repository.GastoRepository;
import gestiongastos.adapters.repository.exceptions.ErrorPersistenciaException;
import gestiongastos.adapters.repository.impl.AlertaRepositorySQLite;

/** Punto de entrada común para la interfaz y quienes guardan gastos. */
public class SeguimientoGastos {
    private final ConsultaGastos consulta;
    private final ServicioAlertas alertas;

    public SeguimientoGastos(GastoRepository gastos, CategoriaRepository categorias, Path baseDatos)
            throws ErrorPersistenciaException {
        this(new ConsultaGastos(gastos::getGastos, categorias::getCategorias), baseDatos);
    }

    public SeguimientoGastos(ConsultaGastos consulta, Path baseDatos) throws ErrorPersistenciaException {
        this.consulta = consulta;
        this.alertas = new ServicioAlertas(new AlertaRepositorySQLite(baseDatos), Clock.systemDefaultZone());
    }

    public ConsultaGastos consulta() {
        return consulta;
    }

    public ServicioAlertas alertas() {
        return alertas;
    }

    /**
     * Llamar después de confirmar el guardado. Indicar la fecha del gasto añadido
     * o borrado, las dos fechas de una edición o las fechas del lote importado.
     */
    public void gastosGuardados(Collection<LocalDate> fechasAfectadas) throws ErrorPersistenciaException {
        if (!fechasAfectadas.isEmpty()) {
            alertas.evaluar(consulta.getGastos(), fechasAfectadas);
        }
    }

    public void comprobarPeriodoActual() throws ErrorPersistenciaException {
        gastosGuardados(List.of(LocalDate.now()));
    }
}
