package gestiongastos.servicio;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import gestiongastos.adapters.importacion.LectorGastos;
import gestiongastos.adapters.repository.CuentaRepository;
import gestiongastos.adapters.repository.exceptions.ErrorPersistenciaException;
import gestiongastos.modelo.Categoria;
import gestiongastos.modelo.CuentaCompartida;
import gestiongastos.modelo.Gasto;

public class GestionCuentas {

    private final CuentaRepository repositorio;
    private final SeguimientoGastos seguimiento;

    public GestionCuentas(CuentaRepository repositorio, SeguimientoGastos seguimiento) {
        this.seguimiento = seguimiento;
        this.repositorio = repositorio;
    }

    public List<CuentaCompartida> getCuentas() {
        return repositorio.getCuentas();
    }

    public List<Gasto> getGastos() {
        return seguimiento.consulta().getGastos();
    }

    public void crearCuenta(String nombre, List<String> personas, List<BigDecimal> porcentajes)
            throws ErrorPersistenciaException {
        CuentaCompartida cuenta = new CuentaCompartida(nombre, personas, porcentajes);
        if (getCuentas().stream().anyMatch(c -> c.getNombre().equalsIgnoreCase(cuenta.getNombre()))) {
            throw new IllegalArgumentException("La cuenta ya existe");
        }
        repositorio.guardar(List.of(cuenta), List.of());
    }

    public void registrarGasto(CuentaCompartida cuenta, String pagador, BigDecimal importe,
            LocalDate fecha, String categoria) throws ErrorPersistenciaException {
        if (cuenta == null || pagador == null || !cuenta.getPersonas().contains(pagador)) {
            throw new IllegalArgumentException("Selecciona una cuenta y su pagador");
        }
        Gasto gasto = new Gasto(0, importe.setScale(2), fecha, new Categoria(0, categoria.trim()));
        gasto.asignarCuenta(cuenta.getNombre(), pagador);
        guardar(List.of(), List.of(gasto));
    }

    private void guardar(List<CuentaCompartida> nuevas, List<Gasto> gastos) throws ErrorPersistenciaException {
        repositorio.guardar(nuevas, gastos);
        try {
            seguimiento.gastosGuardados(gastos.stream().map(Gasto::getFecha).distinct().toList());
        } catch (ErrorPersistenciaException | IllegalStateException error) {
            throw new ErrorActualizacionAlertasException(error);
        }
    }

    public int importar(Path fichero, LectorGastos lector)
            throws IOException, ErrorPersistenciaException {
        List<Gasto> gastos = lector.leer(fichero);
        List<CuentaCompartida> existentes = getCuentas();
        Map<String, List<String>> grupos = new LinkedHashMap<>();
        for (Gasto gasto : gastos) {
            if (gasto.getCuenta() != null) {
                grupos.putIfAbsent(gasto.getCuenta(), new ArrayList<>());
                List<String> personas = grupos.get(gasto.getCuenta());
                if (!personas.contains(gasto.getPagador())) {
                    personas.add(gasto.getPagador());
                }
            }
        }

        List<CuentaCompartida> nuevas = new ArrayList<>();
        for (String nombre : grupos.keySet()) {
            CuentaCompartida cuenta = existentes.stream().filter(c -> c.getNombre().equals(nombre))
                    .findFirst().orElse(null);
            if (cuenta == null) {
                if (grupos.get(nombre).size() < 2) {
                    throw new IOException("Crea antes la cuenta " + nombre + ": solo aparece un pagador");
                }
                nuevas.add(new CuentaCompartida(nombre, grupos.get(nombre)));
            } else if (!cuenta.getPersonas().containsAll(grupos.get(nombre))) {
                throw new IOException("Hay pagadores que no pertenecen a " + nombre);
            }
        }
        guardar(nuevas, gastos);
        return gastos.size();
    }
}
