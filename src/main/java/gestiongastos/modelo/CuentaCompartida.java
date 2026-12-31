package gestiongastos.modelo;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class CuentaCompartida {

    private final String nombre;
    private final List<String> personas;
    private final List<BigDecimal> porcentajes;

    public CuentaCompartida(String nombre, List<String> personas) {
        this(nombre, personas, List.of());
    }

    public CuentaCompartida(String nombre, List<String> personas, List<BigDecimal> porcentajes) {
        if (nombre == null || nombre.isBlank() || nombre.trim().equalsIgnoreCase("Personal")) {
            throw new IllegalArgumentException("Indica un nombre de cuenta distinto de Personal");
        }
        this.nombre = nombre.trim();
        this.personas = personas.stream().map(String::trim).toList();
        if (personas.size() < 2 || this.personas.stream().anyMatch(String::isEmpty)
                || this.personas.stream().map(String::toLowerCase).distinct().count() != personas.size()) {
            throw new IllegalArgumentException("Introduce al menos dos nombres distintos, sin huecos");
        }

        if (!porcentajes.isEmpty()) {
            BigDecimal suma = porcentajes.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
            if (porcentajes.size() != personas.size() || suma.compareTo(new BigDecimal("100")) != 0
                    || porcentajes.stream().anyMatch(p -> p.signum() < 0)) {
                throw new IllegalArgumentException("Los porcentajes deben ser no negativos y sumar 100");
            }
        }
        this.porcentajes = List.copyOf(porcentajes);
    }

    public String getNombre() {
        return nombre;
    }

    public List<String> getPersonas() {
        return personas;
    }

    public List<BigDecimal> getPorcentajes() {
        return porcentajes;
    }

    public Map<String, BigDecimal> calcularSaldos(List<Gasto> gastos) {
        Map<String, BigDecimal> saldos = new LinkedHashMap<>();
        for (String persona : personas) {
            saldos.put(persona, new BigDecimal("0.00"));
        }

        for (Gasto gasto : gastos) {
            if (nombre.equals(gasto.getCuenta())) {
                String pagador = gasto.getPagador();
                BigDecimal cantidad = gasto.getCantidad();
                saldos.put(pagador, saldos.get(pagador).add(cantidad));
                repartir(cantidad, saldos);
            }
        }
        return saldos;
    }

    private void repartir(BigDecimal cantidad, Map<String, BigDecimal> saldos) {
        BigDecimal anterior = BigDecimal.ZERO;
        BigDecimal porcentaje = BigDecimal.ZERO;
        for (int i = 0; i < personas.size(); i++) {
            BigDecimal acumulado;
            if (porcentajes.isEmpty()) {
                acumulado = cantidad.multiply(BigDecimal.valueOf(i + 1))
                        .divide(BigDecimal.valueOf(personas.size()), 2, RoundingMode.HALF_UP);
            } else {
                porcentaje = porcentaje.add(porcentajes.get(i));
                acumulado = cantidad.multiply(porcentaje).movePointLeft(2).setScale(2, RoundingMode.HALF_UP);
            }
            String persona = personas.get(i);
            BigDecimal parte = acumulado.subtract(anterior);
            saldos.put(persona, saldos.get(persona).subtract(parte));
            anterior = acumulado;
        }
    }

    @Override
    public String toString() {
        return nombre;
    }
}
