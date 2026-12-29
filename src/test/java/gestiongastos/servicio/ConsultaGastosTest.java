package gestiongastos.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Month;
import java.util.List;

import org.junit.jupiter.api.Test;

import gestiongastos.modelo.Categoria;
import gestiongastos.modelo.Gasto;

class ConsultaGastosTest {

    @Test
    void laTablaYLaGraficaUsanLosMismosGastosFiltrados() {
        Categoria transporte = new Categoria(1, "Transporte");
        Categoria comida = new Categoria(2, "Alimentación");
        Gasto bus = new Gasto(1, new BigDecimal("2.50"), LocalDate.of(2026, 7, 1), transporte);
        Gasto tren = new Gasto(2, new BigDecimal("11.00"), LocalDate.of(2026, 8, 31), transporte);
        Gasto cena = new Gasto(3, new BigDecimal("20.00"), LocalDate.of(2026, 7, 10), comida);
        Gasto antiguo = new Gasto(4, new BigDecimal("17.00"), LocalDate.of(2025, 7, 1), transporte);

        ConsultaGastos consulta = new ConsultaGastos(
                () -> List.of(bus, tren, cena, antiguo), () -> List.of(transporte, comida));

        ConsultaGastos.Resultado resultado = consulta.consultar(List.of(Month.JULY, Month.AUGUST),
                List.of(transporte.getId()), LocalDate.of(2026, 7, 1), LocalDate.of(2026, 8, 31));

        assertEquals(List.of(bus, tren), resultado.gastos());
        assertEquals(List.of(new ConsultaGastos.TotalCategoria(transporte, new BigDecimal("13.50"))),
                resultado.totales());
    }

    @Test
    void agrupaPorIdentificadorConInstanciasDistintasDeLaMismaCategoria() {
        Categoria transporte = new Categoria(1, "Transporte");
        Categoria otraInstancia = new Categoria(1, "Transporte");
        Categoria otraCategoria = new Categoria(2, "Transporte");
        LocalDate hoy = LocalDate.of(2026, 7, 1);
        ConsultaGastos consulta = new ConsultaGastos(() -> List.of(
                new Gasto(1, new BigDecimal("2.50"), hoy, transporte),
                new Gasto(2, new BigDecimal("3.00"), hoy, otraInstancia),
                new Gasto(3, new BigDecimal("4.00"), hoy, otraCategoria)),
                () -> List.of(transporte, otraCategoria));

        ConsultaGastos.Resultado resultado = consulta.consultar(List.of(), List.of(), null, null);

        assertEquals(2, resultado.totales().size());
        assertEquals(new BigDecimal("5.50"), resultado.totales().get(0).importe());
        assertEquals(new BigDecimal("4.00"), resultado.totales().get(1).importe());
    }
}
