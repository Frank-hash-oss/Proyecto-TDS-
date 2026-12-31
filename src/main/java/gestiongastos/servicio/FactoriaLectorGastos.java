package gestiongastos.servicio;

import gestiongastos.adapters.importacion.LectorGastos;

public abstract class FactoriaLectorGastos {

    public abstract LectorGastos crearLector();
}
