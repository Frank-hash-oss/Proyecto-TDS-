package gestiongastos.modelo.alertas;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

import gestiongastos.modelo.Gasto;

public record AlertaGasto(long id, PeriodicidadAlerta periodicidad, BigDecimal limite,
        Long categoriaId, boolean activa) {

    public AlertaGasto {
        Objects.requireNonNull(periodicidad, "Selecciona la periodicidad");
        Objects.requireNonNull(limite, "Introduce el límite");
        if (limite.signum() <= 0) {
            throw new IllegalArgumentException("El límite debe ser positivo");
        }
        try {
            limite = limite.setScale(2, RoundingMode.UNNECESSARY);
            limite.movePointRight(2).longValueExact();
        } catch (ArithmeticException error) {
            throw new IllegalArgumentException("Introduce un límite representable en céntimos", error);
        }
    }

    public boolean incluye(Gasto gasto) {
        return categoriaId == null || gasto.getCategoria().getId() == categoriaId;
    }
}
