package gestiongastos.servicio;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

import gestiongastos.adapters.repository.CategoriaRepository;
import gestiongastos.adapters.repository.GastoRepository;
import gestiongastos.adapters.repository.exceptions.ElementoExistenteException;
import gestiongastos.adapters.repository.exceptions.ElementoNoEncontradoException;
import gestiongastos.adapters.repository.exceptions.ErrorPersistenciaException;
import gestiongastos.modelo.Categoria;
import gestiongastos.modelo.Gasto;

public class GestionGastos {

    private final GastoRepository gastos;
    private final CategoriaRepository categorias;
    private final SeguimientoGastos seguimiento;

    public GestionGastos(GastoRepository gastos,
            CategoriaRepository categorias,
            SeguimientoGastos seguimiento) {

        this.gastos = Objects.requireNonNull(gastos);
        this.categorias = Objects.requireNonNull(categorias);
        this.seguimiento = Objects.requireNonNull(seguimiento);
    }

    public List<Gasto> getGastos() {
        return List.copyOf(gastos.getGastos());
    }

    public List<Categoria> getCategorias() {
        return List.copyOf(categorias.getCategorias());
    }

    public Gasto buscarGasto(long id)
            throws ElementoNoEncontradoException {

        return gastos.findById(id);
    }

    public Categoria crearCategoria(String nombre)
            throws ElementoExistenteException, ErrorPersistenciaException {

        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException(
                    "El nombre de la categoria es obligatorio");
        }

        String nombreLimpio = nombre.strip();

        for (Categoria categoria : categorias.getCategorias()) {
            if (categoria.getNombre().strip()
                    .equalsIgnoreCase(nombreLimpio)) {

                throw new ElementoExistenteException(
                        "Ya existe una categoria con ese nombre");
            }
        }

        long ultimoId = categorias.getCategorias().stream()
                .mapToLong(Categoria::getId)
                .max()
                .orElse(0);

        Categoria nueva = new Categoria(
                Math.incrementExact(ultimoId), nombreLimpio);

        categorias.addCategoria(nueva);

        return nueva;
    }

    public Gasto registrarGasto(BigDecimal cantidad,
            LocalDate fecha, long categoriaId)
            throws ElementoNoEncontradoException,
            ElementoExistenteException, ErrorPersistenciaException {

        Categoria categoria = categorias.findById(categoriaId);

        long ultimoId = gastos.getGastos().stream()
                .mapToLong(Gasto::getId)
                .max()
                .orElse(0);

        Gasto nuevo = new Gasto(
                Math.incrementExact(ultimoId),
                cantidad,
                fecha,
                categoria
        );

        gastos.addGasto(nuevo);
        comprobarAlertas(nuevo.getFecha());

        return nuevo;
    }

    public Gasto modificarGasto(long id, BigDecimal cantidad,
            LocalDate fecha, long categoriaId)
            throws ElementoNoEncontradoException,
            ErrorPersistenciaException {

        Gasto anterior = gastos.findById(id);
        LocalDate fechaAnterior = anterior.getFecha();

        Categoria categoria = categorias.findById(categoriaId);

        Gasto modificado = new Gasto(
                id,
                cantidad,
                fecha,
                categoria
        );

        if (anterior.getCuenta() != null) {
            modificado.asignarCuenta(anterior.getCuenta(), anterior.getPagador());
        }

        Gasto guardado = gastos.updateGasto(modificado);

        comprobarAlertas(fechaAnterior, guardado.getFecha());

        return guardado;
    }

    public void eliminarGasto(long id)
            throws ElementoNoEncontradoException,
            ErrorPersistenciaException {

        Gasto gasto = gastos.findById(id);
        LocalDate fechaAfectada = gasto.getFecha();

        gastos.removeGasto(gasto);

        comprobarAlertas(fechaAfectada);
    }
    
    private void comprobarAlertas(LocalDate... fechas)
            throws ErrorActualizacionAlertasException {

        try {
            seguimiento.gastosGuardados(List.of(fechas));

        } catch (ErrorPersistenciaException | IllegalStateException error) {
            throw new ErrorActualizacionAlertasException(error);
        }
    }
    
}