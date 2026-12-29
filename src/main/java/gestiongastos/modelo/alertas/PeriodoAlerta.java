package gestiongastos.modelo.alertas;

import java.time.LocalDate;
import java.util.Objects;

public record PeriodoAlerta(LocalDate inicio, LocalDate fin) {

    public PeriodoAlerta {
        Objects.requireNonNull(inicio);
        Objects.requireNonNull(fin);
        if (fin.isBefore(inicio)) {
            throw new IllegalArgumentException("La fecha final debe ser igual o posterior a la inicial");
        }
    }

    public boolean contiene(LocalDate fecha) {
        return !fecha.isBefore(inicio) && !fecha.isAfter(fin);
    }
}
