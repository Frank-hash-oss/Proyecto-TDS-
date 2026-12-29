package gestiongastos.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import gestiongastos.adapters.repository.impl.AlertaRepositorySQLite;
import gestiongastos.modelo.Categoria;
import gestiongastos.modelo.Gasto;
import gestiongastos.modelo.alertas.AlertaGasto;
import gestiongastos.modelo.alertas.NotificacionGasto;
import gestiongastos.modelo.alertas.PeriodicidadAlerta;
import gestiongastos.modelo.alertas.PeriodoAlerta;

class ServicioAlertasTest {
    private static final Clock RELOJ = Clock.fixed(Instant.parse("2027-01-03T10:00:00Z"), ZoneOffset.UTC);
    private static final LocalDate DOMINGO = LocalDate.of(2027, 1, 3);

    @TempDir
    Path directorio;

    private Path archivo;
    private ServicioAlertas servicio;
    private final Categoria transporte = new Categoria(1, "Transporte");
    private final Categoria comida = new Categoria(2, "Alimentación");

    @BeforeEach
    void setUp() throws Exception {
        archivo = directorio.resolve("gastos.db");
        servicio = new ServicioAlertas(new AlertaRepositorySQLite(archivo), RELOJ);
    }

    @Test
    void laSemanaIncluyeSusExtremosYNotificaSoloAlSuperarElLimite() throws Exception {
        servicio.crear(PeriodicidadAlerta.SEMANAL, new BigDecimal("50.00"), null);
        Gasto lunes = gasto(1, "30.00", DOMINGO.minusDays(6), transporte);
        Gasto domingo = gasto(2, "20.00", DOMINGO, comida);
        Gasto siguiente = gasto(3, "100.00", DOMINGO.plusDays(1), transporte);

        servicio.evaluar(List.of(lunes, domingo, siguiente), List.of(DOMINGO));
        assertTrue(servicio.getHistorial().isEmpty());

        Gasto extra = gasto(4, "0.01", DOMINGO, transporte);
        servicio.evaluar(List.of(lunes, domingo, siguiente, extra), List.of(DOMINGO));
        NotificacionGasto aviso = servicio.getHistorial().getFirst();

        assertEquals(new BigDecimal("50.01"), aviso.total());
        assertEquals(new PeriodoAlerta(DOMINGO.minusDays(6), DOMINGO), aviso.periodo());
        assertEquals(RELOJ.instant(), aviso.registradaEn());
    }

    @Test
    void calculaElMesNaturalYSoloSumaLaCategoriaConfigurada() throws Exception {
        LocalDate referencia = LocalDate.of(2028, 2, 15);
        LocalDate primero = LocalDate.of(2028, 2, 1);
        LocalDate ultimo = LocalDate.of(2028, 2, 29);
        servicio.crear(PeriodicidadAlerta.MENSUAL, new BigDecimal("10.00"), transporte.getId());

        servicio.evaluar(List.of(gasto(1, "6.00", primero, transporte),
                gasto(2, "5.00", ultimo, new Categoria(1, "Transporte")),
                gasto(3, "100.00", referencia, comida), gasto(4, "25.00", ultimo.plusDays(1), transporte)),
                List.of(referencia));

        NotificacionGasto aviso = servicio.getHistorial().getFirst();
        assertEquals(new BigDecimal("11.00"), aviso.total());
        assertEquals(new PeriodoAlerta(primero, ultimo), aviso.periodo());
        assertEquals(transporte.getId(), aviso.categoriaId().longValue());
    }

    @Test
    void elHistorialPersisteYReevaluarNoDuplicaNiCambiaElEstadoDeLectura() throws Exception {
        AlertaGasto alerta = servicio.crear(PeriodicidadAlerta.SEMANAL, new BigDecimal("10.00"), null);
        List<Gasto> gastos = List.of(gasto(1, "15.00", DOMINGO, transporte));
        servicio.evaluar(gastos, List.of(DOMINGO, DOMINGO.minusDays(1)));
        NotificacionGasto original = servicio.getHistorial().getFirst();
        assertFalse(original.leida());
        servicio.marcarLeida(original.id());

        ServicioAlertas reabierto = new ServicioAlertas(new AlertaRepositorySQLite(archivo), RELOJ);
        reabierto.evaluar(gastos, List.of(DOMINGO));

        assertEquals(List.of(alerta), reabierto.getAlertas());
        assertEquals(1, reabierto.getHistorial().size());
        assertEquals(original.id(), reabierto.getHistorial().getFirst().id());
        assertTrue(reabierto.getHistorial().getFirst().leida());
    }

    @Test
    void compruebaCadaPeriodoAfectadoYConservaElHistorialDeAlertasDesactivadas() throws Exception {
        AlertaGasto alerta = servicio.crear(PeriodicidadAlerta.SEMANAL, new BigDecimal("10.00"), null);
        LocalDate siguiente = DOMINGO.plusDays(1);
        LocalDate tercera = siguiente.plusWeeks(1);
        List<Gasto> gastos = List.of(gasto(1, "15.00", DOMINGO, transporte),
                gasto(2, "12.00", siguiente, transporte), gasto(3, "11.00", tercera, transporte));
        servicio.evaluar(gastos, List.of(DOMINGO, siguiente));
        assertEquals(2, servicio.getHistorial().size());

        servicio.desactivar(alerta.id());
        servicio.evaluar(gastos, List.of(tercera));

        assertFalse(servicio.getAlertas().getFirst().activa());
        assertEquals(2, servicio.getHistorial().size());
    }

    @Test
    void rechazaLimitesNoPositivosOMenoresQueUnCentimo() {
        assertThrows(IllegalArgumentException.class,
                () -> servicio.crear(PeriodicidadAlerta.SEMANAL, BigDecimal.ZERO, null));
        assertThrows(IllegalArgumentException.class,
                () -> servicio.crear(PeriodicidadAlerta.MENSUAL, new BigDecimal("0.001"), null));
    }

    private Gasto gasto(long id, String cantidad, LocalDate fecha, Categoria categoria) {
        return new Gasto(id, new BigDecimal(cantidad), fecha, categoria);
    }
}
