package gestiongastos.servicio;

import java.time.LocalDate;
import java.time.Month;
import java.util.List;
import java.util.stream.Collectors;

import gestiongastos.modelo.Gasto;

public class FiltroGastos {

    public List<Gasto> filtrarPorFechas(List<Gasto> gastos,LocalDate fechaInicio,LocalDate fechaFin) {

        if (gastos==null || fechaInicio==null || fechaFin==null) {
            throw new IllegalArgumentException("La lista de gastos y las fechas son obligatorias");
        }

        if (fechaInicio.isAfter(fechaFin)) {
            throw new IllegalArgumentException("La fecha inicial no puede ser posterior a la final");
        }

        return gastos.stream()
        		.filter(gasto ->!gasto.getFecha().isBefore(fechaInicio) && !gasto.getFecha().isAfter(fechaFin))
        		.collect(Collectors.toList());
    }
    
    public List<Gasto> filtrar(List<Gasto> gastos, List<Month> meses, List<Long> idsCategorias, LocalDate fechaInicio, LocalDate fechaFin){
    	
    	if (gastos == null || meses == null || idsCategorias == null) {
    		throw new IllegalArgumentException("No puede haber gastos ni meses nulos");
    	}
    	
    	if ((fechaInicio == null) != (fechaFin == null)) {
    	    throw new IllegalArgumentException("El intervalo requiere una fecha inicial y una final");
    	}

    	if (fechaInicio != null && fechaInicio.isAfter(fechaFin)) {
    	    throw new IllegalArgumentException("La fecha inicial no puede ser posterior a la final");
    	}

    	
    	return gastos.stream()
    			 .filter(gasto -> meses.isEmpty() || meses.contains(gasto.getFecha().getMonth()))
    			 .filter(gasto -> idsCategorias.isEmpty() || idsCategorias.contains(gasto.getCategoria().getId()))
    			 .filter(gasto -> fechaInicio == null || (!gasto.getFecha().isBefore(fechaInicio)
    					 								&& !gasto.getFecha().isAfter(fechaFin)))    			 
    			 .toList();
    	
    } 
    
}