package gestiongastos.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Month;
import java.util.List;

import org.junit.jupiter.api.Test;

import gestiongastos.modelo.Categoria;
import gestiongastos.modelo.Gasto;

class FiltroGastosTest {

	@Test
	void filtraPorMes() {
		Categoria transporte = new Categoria(2L, "Transporte");

		Gasto julio = new Gasto(1L, new BigDecimal("10.00"), LocalDate.of(2026, 7, 1), transporte);
		Gasto septiembre = new Gasto(2L, new BigDecimal("8.00"), LocalDate.of(2026, 9, 15), transporte);

		List<Gasto> resultado = new FiltroGastos().filtrar(List.of(julio, septiembre), List.of(Month.JULY), List.of(),
				null, null);

		assertEquals(1, resultado.size());
		assertEquals(1L, resultado.get(0).getId());
	}

	@Test
	void filtraMesCategYFecha() {
		Categoria transporte = new Categoria(2L, "Transporte");
		Categoria alimentacion = new Categoria(3L, "Alimentación");
		BigDecimal importe = new BigDecimal("10.00");

		Gasto g1 = new Gasto(1L, importe, LocalDate.of(2026, 7, 1), transporte);
		Gasto g2 = new Gasto(2L, importe, LocalDate.of(2026, 8, 31), transporte);
		Gasto g3 = new Gasto(3L, importe, LocalDate.of(2026, 7, 15), alimentacion);
		Gasto g4 = new Gasto(4L, importe, LocalDate.of(2026, 9, 15), transporte);
		Gasto g5 = new Gasto(5L, importe, LocalDate.of(2025, 7, 15), transporte);

		List<Gasto> resultado = new FiltroGastos().filtrar(List.of(g1, g2, g3, g4, g5),
				List.of(Month.JULY, Month.AUGUST), List.of(transporte.getId()), LocalDate.of(2026, 7, 1),
				LocalDate.of(2026, 8, 31));

		assertEquals(2, resultado.size());
		assertEquals(1L, resultado.get(0).getId());
		assertEquals(2L, resultado.get(1).getId());
	}

}