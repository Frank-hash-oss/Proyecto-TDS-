package gestiongastos.servicio;

import gestiongastos.adapters.importacion.AdaptadorCSV;
import gestiongastos.adapters.importacion.LectorCSV;
import gestiongastos.adapters.importacion.LectorGastos;

public class FactoriaLectorCSV extends FactoriaLectorGastos {

    @Override
    public LectorGastos crearLector() {
        return new AdaptadorCSV(new LectorCSV());
    }
}
