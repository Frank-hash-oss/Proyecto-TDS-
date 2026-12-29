package gestiongastos.modelo.alertas;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;

public enum PeriodicidadAlerta implements EstrategiaPeriodo {
    SEMANAL("Semanal") {
        @Override
        public PeriodoAlerta periodoDe(LocalDate fecha) {
            LocalDate lunes = fecha.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            return new PeriodoAlerta(lunes, lunes.plusDays(6));
        }
    },
    MENSUAL("Mensual") {
        @Override
        public PeriodoAlerta periodoDe(LocalDate fecha) {
            return new PeriodoAlerta(fecha.withDayOfMonth(1), fecha.with(TemporalAdjusters.lastDayOfMonth()));
        }
    };

    private final String nombre;

    PeriodicidadAlerta(String nombre) {
        this.nombre = nombre;
    }

    @Override
    public String toString() {
        return nombre;
    }
}
