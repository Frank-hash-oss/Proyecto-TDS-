package gestiongastos;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import gestiongastos.adapters.repository.exceptions.ErrorPersistenciaException;
import gestiongastos.adapters.repository.impl.GastoRepositorySQLite;
import gestiongastos.adapters.repository.impl.CategoriaRepositorySQLite;
import gestiongastos.servicio.SeguimientoGastos;
import gestiongastos.servicio.GestionGastos;
import gestiongastos.modelo.alertas.PeriodicidadAlerta;
import org.junit.jupiter.api.BeforeEach;
import gestiongastos.adapters.repository.impl.CuentaRepositorySQLite;
import gestiongastos.servicio.GestionCuentas;
import gestiongastos.modelo.Categoria;
import gestiongastos.modelo.CuentaCompartida;
import gestiongastos.modelo.Gasto;
import gestiongastos.servicio.FactoriaLectorCSV;

class CuentasTest {

    @TempDir Path carpeta;
    private final List<String> personas = List.of("Raquel", "Luis", "María");
    private final List<BigDecimal> partes = List.of(new BigDecimal("40"), new BigDecimal("30"), new BigDecimal("30"));

    private SeguimientoGastos seguimiento;
    private GestionGastos gestion;
    private CuentaRepositorySQLite repositorio;

    @BeforeEach
    void preparar() throws Exception {
        Path archivo = carpeta.resolve("prueba.db");
        CategoriaRepositorySQLite categorias = new CategoriaRepositorySQLite(archivo);
        GastoRepositorySQLite gastos = new GastoRepositorySQLite(archivo);
        seguimiento = new SeguimientoGastos(gastos, categorias, archivo);
        gestion = new GestionGastos(gastos, categorias, seguimiento);
        repositorio = new CuentaRepositorySQLite(archivo);
    }

    private Gasto gasto(String importe, String pagador) {
        Gasto gasto = new Gasto(0, new BigDecimal(importe), LocalDate.now(), new Categoria(1, "Comida"));
        gasto.asignarCuenta("Piso", pagador);
        return gasto;
    }

    @Test
    void ejemploDelEnunciado() {
        CuentaCompartida cuenta = new CuentaCompartida("Piso", personas);
        Gasto primero = gasto("30.00", "Raquel");
        Gasto segundo = gasto("9.00", "Luis");
        Map<String, BigDecimal> saldos = cuenta.calcularSaldos(List.of(primero, segundo));
        assertEquals(new BigDecimal("17.00"), saldos.get("Raquel"));
        assertEquals(new BigDecimal("-4.00"), saldos.get("Luis"));
        assertEquals(new BigDecimal("-13.00"), saldos.get("María"));
    }

    @Test
    void noPierdeCentimos() {
        CuentaCompartida cuenta = new CuentaCompartida("Piso", personas);
        Map<String, BigDecimal> saldos = cuenta.calcularSaldos(List.of(gasto("10.00", "Luis")));
        assertEquals(new BigDecimal("0.00"), saldos.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add));
    }

    @Test
    void validaPersonasYPorcentajes() {
        CuentaCompartida cuenta = new CuentaCompartida("Piso", personas);
        assertThrows(UnsupportedOperationException.class, () -> cuenta.getPersonas().add("Ana"));
        assertThrows(IllegalArgumentException.class, () -> new CuentaCompartida("Piso", List.of("Ana", "ana")));
        assertThrows(IllegalArgumentException.class, () -> new CuentaCompartida("Piso", personas,
                List.of(BigDecimal.TEN, BigDecimal.TEN, BigDecimal.TEN)));
    }

    @Test
    void recuperaRepartoPorcentual() throws Exception {
        GestionCuentas controlador = new GestionCuentas(repositorio, seguimiento);
        controlador.crearCuenta("Piso", personas, partes);
        controlador.registrarGasto(controlador.getCuentas().get(0), "Raquel",
                new BigDecimal("30"), LocalDate.now(), "Transporte");
        GestionCuentas otro = new GestionCuentas(repositorio, seguimiento);
        CuentaCompartida cuenta = otro.getCuentas().get(0);
        assertEquals(partes, cuenta.getPorcentajes());
        assertEquals(new BigDecimal("18.00"), cuenta.calcularSaldos(otro.getGastos()).get("Raquel"));
    }

    @Test
    void importaEjemplo() throws Exception {
        GestionCuentas controlador = new GestionCuentas(repositorio, seguimiento);
        seguimiento.alertas().crear(PeriodicidadAlerta.MENSUAL, BigDecimal.TEN, null);
        gestion.crearCategoria("ocio");
        assertEquals(29, controlador.importar(Path.of("ejemplo.csv"),
                new FactoriaLectorCSV().crearLector()));
        assertEquals(2, seguimiento.alertas().getHistorial().size());
        assertEquals(1, gestion.getCategorias().stream().filter(c -> c.getNombre().equalsIgnoreCase("Ocio")).count());
        List<Gasto> gastos = gestion.getGastos();
        assertEquals(2, controlador.getCuentas().size());
        assertEquals(11, gastos.stream().filter(g -> g.getCuenta() == null).count());
        assertEquals(new BigDecimal("410.76"), gastos.stream().map(Gasto::getCantidad)
                .reduce(BigDecimal.ZERO, BigDecimal::add));
        assertEquals(LocalDate.of(2022, 3, 2), gestion.buscarGasto(1).getFecha());
        assertEquals("Comida", gestion.buscarGasto(1).getCategoria().getNombre());
    }

    @Test
    void rechazaArchivoIncorrecto() throws Exception {
        Path archivo = carpeta.resolve("error.csv");
        Files.writeString(archivo, Files.readString(Path.of("ejemplo.csv")) + "\nmal,formado");
        GestionCuentas controlador = new GestionCuentas(repositorio, seguimiento);
        assertThrows(IOException.class, () -> controlador.importar(archivo,
                new FactoriaLectorCSV().crearLector()));
        assertTrue(controlador.getGastos().isEmpty());
    }

    @Test
    void revierteSiElPagadorNoExiste() {
        CuentaCompartida cuenta = new CuentaCompartida("Piso", personas);
        assertThrows(ErrorPersistenciaException.class, () -> repositorio.guardar(List.of(cuenta),
                List.of(gasto("10", "Raquel"), gasto("12", "Pedro"))));
        assertTrue(repositorio.getCuentas().isEmpty());
        assertTrue(gestion.getGastos().isEmpty());
    }

    @Test
    void recalculaAlModificarYBorrar() throws Exception {
        GestionCuentas cuentas = new GestionCuentas(repositorio, seguimiento);
        cuentas.crearCuenta("Piso", personas, List.of());
        CuentaCompartida cuenta = cuentas.getCuentas().get(0);
        cuentas.registrarGasto(cuenta, "Raquel", new BigDecimal("30"), LocalDate.now(), "Comida");
        Gasto gasto = gestion.getGastos().get(0);
        long categoria = gasto.getCategoria().getId();
        Gasto cambio = gestion.modificarGasto(gasto.getId(), new BigDecimal("15"), LocalDate.now(), categoria);
        assertEquals("Raquel", cambio.getPagador());
        assertEquals(new BigDecimal("10.00"), cuenta.calcularSaldos(cuentas.getGastos()).get("Raquel"));
        gestion.eliminarGasto(gasto.getId());
        assertTrue(cuentas.getGastos().isEmpty());
        Gasto personal = gestion.registrarGasto(BigDecimal.TEN, LocalDate.now(), categoria);
        assertNull(gestion.buscarGasto(personal.getId()).getCuenta());
    }
}
