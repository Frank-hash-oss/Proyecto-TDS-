package gestiongastos.adapters.repository;

import java.util.List;
import gestiongastos.modelo.CuentaCompartida;
import gestiongastos.modelo.Gasto;
import gestiongastos.adapters.repository.exceptions.ErrorPersistenciaException;

public interface CuentaRepository {
    List<CuentaCompartida> getCuentas();
    void guardar(List<CuentaCompartida> nuevas, List<Gasto> gastos) throws ErrorPersistenciaException;
}
