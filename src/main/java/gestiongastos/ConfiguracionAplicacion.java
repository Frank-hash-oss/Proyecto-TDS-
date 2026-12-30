package gestiongastos;

import java.nio.file.Path;

import gestiongastos.adapters.repository.CategoriaRepository;
import gestiongastos.adapters.repository.GastoRepository;
import gestiongastos.adapters.repository.exceptions.ErrorPersistenciaException;
import gestiongastos.adapters.repository.impl.CategoriaRepositorySQLite;
import gestiongastos.adapters.repository.impl.GastoRepositorySQLite;
import gestiongastos.servicio.GestionGastos;
import gestiongastos.servicio.SeguimientoGastos;
import gestiongastos.adapters.repository.exceptions.ElementoExistenteException;

public class ConfiguracionAplicacion {

    private static ConfiguracionAplicacion instancia;

    private final Path baseDatos;
    private final GestionGastos gestion;
    private final SeguimientoGastos seguimiento;

    private ConfiguracionAplicacion() throws ErrorPersistenciaException {
        baseDatos = Path.of("gastos.db").toAbsolutePath().normalize();

        CategoriaRepository categorias =
                new CategoriaRepositorySQLite(baseDatos);

        GastoRepository gastos =
                new GastoRepositorySQLite(baseDatos);

        seguimiento = new SeguimientoGastos(
                gastos, categorias, baseDatos);

        gestion = new GestionGastos(
                gastos, categorias, seguimiento);
        
        crearCategoriasIniciales();
    }

    public static synchronized ConfiguracionAplicacion getInstancia()
            throws ErrorPersistenciaException {

        if (instancia == null) {
            instancia = new ConfiguracionAplicacion();
        }

        return instancia;
    }

    public GestionGastos getGestion() {
        return gestion;
    }

    public SeguimientoGastos getSeguimiento() {
        return seguimiento;
    }

    public Path getBaseDatos() {
        return baseDatos;
    }
    
    private void crearCategoriasIniciales()
            throws ErrorPersistenciaException {

        if (!gestion.getCategorias().isEmpty()) {
            return;
        }

        try {
            gestion.crearCategoria("Alimentación");
            gestion.crearCategoria("Transporte");
            gestion.crearCategoria("Ocio");

        } catch (ElementoExistenteException error) {
            throw new ErrorPersistenciaException(error);
        }
    }
}