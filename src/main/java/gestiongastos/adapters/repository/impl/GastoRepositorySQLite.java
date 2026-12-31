package gestiongastos.adapters.repository.impl;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import gestiongastos.adapters.repository.GastoRepository;
import gestiongastos.adapters.repository.exceptions.ElementoExistenteException;
import gestiongastos.adapters.repository.exceptions.ElementoNoEncontradoException;
import gestiongastos.adapters.repository.exceptions.ErrorPersistenciaException;
import gestiongastos.modelo.Categoria;
import gestiongastos.modelo.Gasto;

public class GastoRepositorySQLite implements GastoRepository {

    private final ConexionSQLite conexion;

    private static final String CONSULTA = """
            SELECT p.cuenta, p.pagador, g.id, g.cantidad_centimos, g.fecha,
                   c.id AS categoria_id, c.nombre AS categoria_nombre
            FROM gastos g
            JOIN categorias c ON g.categoria_id = c.id
            LEFT JOIN pagos_compartidos p ON p.gasto_id = g.id
            """;

    public GastoRepositorySQLite(Path archivo)
            throws ErrorPersistenciaException {

        conexion= new ConexionSQLite(archivo);
        CuentaRepositorySQLite.crearTablas(conexion);
        crearTabla();
    }

    private void crearTabla() throws ErrorPersistenciaException {
        String sql = """
                CREATE TABLE IF NOT EXISTS gastos (
                    id INTEGER PRIMARY KEY,
                    cantidad_centimos INTEGER NOT NULL
                        CHECK (cantidad_centimos > 0),
                    fecha TEXT NOT NULL,
                    categoria_id INTEGER NOT NULL,
                    FOREIGN KEY (categoria_id) REFERENCES categorias(id)
                )
                """;

        try (Connection acceso=conexion.abrir();
                Statement sentencia=acceso.createStatement()) {

            sentencia.executeUpdate(sql);
            sentencia.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS pagos_compartidos (
                        gasto_id INTEGER PRIMARY KEY REFERENCES gastos(id) ON DELETE CASCADE,
                        cuenta TEXT NOT NULL,
                        pagador TEXT NOT NULL,
                        FOREIGN KEY(cuenta, pagador) REFERENCES participantes(cuenta, nombre))
                    """);

        } catch (SQLException error) {
            throw new ErrorPersistenciaException(error);
        }
    }

    
    @Override
    public List<Gasto> getGastos() {
        List<Gasto> gastos = new ArrayList<>();

        String sql = CONSULTA + " ORDER BY g.fecha, g.id";

        try (Connection acceso = conexion.abrir();
                PreparedStatement sentencia = acceso.prepareStatement(sql);
                ResultSet resultado =sentencia.executeQuery()) {

            while (resultado.next()) {
                gastos.add(leerGasto(resultado));
            }

        } catch (SQLException error) {
            throw new IllegalStateException(
                    "No se pudieron consultar los gastos", error);
        }

        return gastos;
    }
    
    

    @Override
    public Gasto findById(long id)
            throws ElementoNoEncontradoException {

        String sql = CONSULTA + " WHERE g.id = ?";

        try (Connection acceso = conexion.abrir();
                PreparedStatement sentencia = acceso.prepareStatement(sql)) {

            sentencia.setLong(1,id);

            try (ResultSet resultado = sentencia.executeQuery()) {
                if (resultado.next()) {
                    return leerGasto(resultado);
                }
            }

        } catch (SQLException error) {
            throw new IllegalStateException(
                    "No se pudo consultar el gasto", error);
        }

        throw new ElementoNoEncontradoException(
                "No existe el gasto con identificador " + id);
    }

    @Override
    public void addGasto(Gasto gasto)
            throws ElementoExistenteException, ErrorPersistenciaException {

        validarGasto(gasto);
        try (Connection acceso = conexion.abrir()) {
            acceso.setAutoCommit(false);
            insertar(acceso, gasto, gasto.getId(), gasto.getCategoria().getId());
            acceso.commit();
        } catch (SQLException error) {
            String mensaje = error.getMessage();

            if (error.getErrorCode() == 19
                    && mensaje != null
                    && mensaje.contains("SQLITE_CONSTRAINT_PRIMARYKEY")) {

                throw new ElementoExistenteException(
                        "Ya existe un gasto con ese identificador");
            }

            throw new ErrorPersistenciaException(error);
        }
    }

    
    static void insertar(Connection acceso, Gasto gasto, Long id, long categoriaId) throws SQLException {
        String sql = """
                INSERT INTO gastos(id, cantidad_centimos, fecha, categoria_id)
                VALUES (?, ?, ?, ?) RETURNING id
                """;
        long guardado;
        try (PreparedStatement sentencia = acceso.prepareStatement(sql)) {
            sentencia.setObject(1, id);
            sentencia.setLong(2, convertirACentimos(gasto.getCantidad()));
            sentencia.setString(3, gasto.getFecha().toString());
            sentencia.setLong(4, categoriaId);
            try (ResultSet resultado = sentencia.executeQuery()) {
                resultado.next();
                guardado = resultado.getLong(1);
            }
        }
        if (gasto.getCuenta() != null) {
            String pago = "INSERT INTO pagos_compartidos(gasto_id, cuenta, pagador) VALUES (?, ?, ?)";
            try (PreparedStatement sentencia = acceso.prepareStatement(pago)) {
                sentencia.setLong(1, guardado);
                sentencia.setString(2, gasto.getCuenta());
                sentencia.setString(3, gasto.getPagador());
                sentencia.executeUpdate();
            }
        }
    }

    @Override
    public Gasto updateGasto(Gasto gasto)
            throws ErrorPersistenciaException {

        validarGasto(gasto);
        long centimos=convertirACentimos(gasto.getCantidad());

        String sql = """
                UPDATE gastos
                SET cantidad_centimos = ?, fecha = ?, categoria_id = ?
                WHERE id = ?
                """;

        try (Connection acceso = conexion.abrir();
                PreparedStatement sentencia = acceso.prepareStatement(sql)) {

            sentencia.setLong(1, centimos);
            sentencia.setString(2, gasto.getFecha().toString());
            sentencia.setLong(3, gasto.getCategoria().getId());
            sentencia.setLong(4, gasto.getId());

            int modificados = sentencia.executeUpdate();

            if (modificados==0) {
                throw new ErrorPersistenciaException(
                        "No existe el gasto que se quiere modificar");
            }

            return gasto;

        } catch (SQLException error) {
            throw new ErrorPersistenciaException(error);
        }
    }

    @Override
    public void removeGasto(Gasto gasto)
            throws ErrorPersistenciaException {

        validarGasto(gasto);

        String sql = "DELETE FROM gastos WHERE id = ?";

        try (Connection acceso = conexion.abrir();
                PreparedStatement sentencia = acceso.prepareStatement(sql)) {

            sentencia.setLong(1, gasto.getId());
            sentencia.executeUpdate();

        } catch (SQLException error) {
            throw new ErrorPersistenciaException(error);
        }
    }

    private Gasto leerGasto(ResultSet resultado) throws SQLException {
        Categoria categoria = new Categoria(
                resultado.getLong("categoria_id"),
                resultado.getString("categoria_nombre")
        );

        BigDecimal cantidad = BigDecimal.valueOf(
                resultado.getLong("cantidad_centimos"), 2);

        LocalDate fecha = LocalDate.parse(resultado.getString("fecha"));

        Gasto gasto = new Gasto(
                resultado.getLong("id"),
                cantidad,
                fecha,
                categoria
        );
        if (resultado.getString("cuenta") != null) {
            gasto.asignarCuenta(resultado.getString("cuenta"), resultado.getString("pagador"));
        }
        return gasto;
    }

    private static long convertirACentimos(BigDecimal cantidad) {
        try {
            return cantidad.movePointRight(2).longValueExact();
        } catch (ArithmeticException error) {
            throw new IllegalArgumentException(
                    "El importe debe poder representarse en centimos "
                    + "y estar dentro del rango admitido",
                    error);
        }
    }

    private void validarGasto(Gasto gasto) {
        if (gasto==null) {
            throw new IllegalArgumentException(
                    "El gasto es obligatorio");
        }
    }
}