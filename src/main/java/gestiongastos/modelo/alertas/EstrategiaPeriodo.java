package gestiongastos.modelo.alertas;

import java.time.LocalDate;

public interface EstrategiaPeriodo {
    PeriodoAlerta periodoDe(LocalDate fecha);
}
