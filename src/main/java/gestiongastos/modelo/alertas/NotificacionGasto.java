package gestiongastos.modelo.alertas;

import java.math.BigDecimal;
import java.time.Instant;

public record NotificacionGasto(long id, long alertaId, PeriodicidadAlerta periodicidad,
        Long categoriaId, PeriodoAlerta periodo, BigDecimal limite, BigDecimal total,
        Instant registradaEn, boolean leida) {
}
