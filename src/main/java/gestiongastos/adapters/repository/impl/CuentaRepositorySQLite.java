package gestiongastos.adapters.repository.impl;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import gestiongastos.adapters.repository.CuentaRepository;
import gestiongastos.adapters.repository.exceptions.ErrorPersistenciaException;
import gestiongastos.modelo.CuentaCompartida;
import gestiongastos.modelo.Gasto;

public class CuentaRepositorySQLite implements CuentaRepository {

    private final ConexionSQLite baseDatos;

    public CuentaRepositorySQLite(Path archivo) throws ErrorPersistenciaException {
        baseDatos = new ConexionSQLite(archivo);
    }

    static void crearTablas(ConexionSQLite baseDatos) throws ErrorPersistenciaException {
        try (Connection conexion = baseDatos.abrir(); Statement sentencia = conexion.createStatement()) {
            sentencia.execute("""
                    CREATE TABLE IF NOT EXISTS cuentas (
                        nombre TEXT PRIMARY KEY COLLATE NOCASE)
                    """);
            sentencia.execute("""
                    CREATE TABLE IF NOT EXISTS participantes (
                        cuenta TEXT NOT NULL REFERENCES cuentas(nombre),
                        nombre TEXT NOT NULL,
                        porcentaje TEXT,
                        posicion INTEGER NOT NULL,
                        PRIMARY KEY(cuenta, nombre))
                    """);
        } catch (SQLException error) {
            throw new ErrorPersistenciaException(error);
        }
    }

    @Override
    public List<CuentaCompartida> getCuentas() {
        List<CuentaCompartida> cuentas = new ArrayList<>();
        String sql = "SELECT nombre, porcentaje FROM participantes WHERE cuenta = ? ORDER BY posicion";
        try (Connection conexion = baseDatos.abrir();
                Statement sentencia = conexion.createStatement();
                ResultSet filas = sentencia.executeQuery("SELECT nombre FROM cuentas ORDER BY nombre");
                PreparedStatement consulta = conexion.prepareStatement(sql)) {
            while (filas.next()) {
                String cuenta = filas.getString("nombre");
                List<String> personas = new ArrayList<>();
                List<BigDecimal> porcentajes = new ArrayList<>();
                consulta.setString(1, cuenta);
                try (ResultSet resultado = consulta.executeQuery()) {
                    while (resultado.next()) {
                        personas.add(resultado.getString("nombre"));
                        String porcentaje = resultado.getString("porcentaje");
                        if (porcentaje != null) {
                            porcentajes.add(new BigDecimal(porcentaje));
                        }
                    }
                }
                cuentas.add(new CuentaCompartida(cuenta, personas, porcentajes));
            }
            return cuentas;
        } catch (SQLException e) {
            throw new IllegalStateException("No se pudieron leer las cuentas", e);
        }
    }

    @Override
    public void guardar(List<CuentaCompartida> nuevas, List<Gasto> gastos) throws ErrorPersistenciaException {
        try (Connection conexion = baseDatos.abrir()) {
            conexion.setAutoCommit(false);
            try {
                for (CuentaCompartida cuenta : nuevas) {
                    guardarCuenta(conexion, cuenta);
                }
                for (Gasto gasto : gastos) {
                    guardarGasto(conexion, gasto);
                }
                conexion.commit();
            } catch (SQLException | RuntimeException e) {
                conexion.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new ErrorPersistenciaException(e);
        }
    }

    private void guardarCuenta(Connection conexion, CuentaCompartida cuenta) throws SQLException {
        String sql = "INSERT INTO participantes(cuenta, nombre, porcentaje, posicion) VALUES (?, ?, ?, ?)";
        try (PreparedStatement insertar = conexion.prepareStatement("INSERT INTO cuentas(nombre) VALUES (?)");
                PreparedStatement persona = conexion.prepareStatement(sql)) {
            insertar.setString(1, cuenta.getNombre());
            insertar.executeUpdate();
            for (int i = 0; i < cuenta.getPersonas().size(); i++) {
                persona.setString(1, cuenta.getNombre());
                persona.setString(2, cuenta.getPersonas().get(i));
                persona.setString(3, cuenta.getPorcentajes().isEmpty() ? null :
                        cuenta.getPorcentajes().get(i).toPlainString());
                persona.setInt(4, i);
                persona.executeUpdate();
            }
        }
    }

    private void guardarGasto(Connection conexion, Gasto gasto) throws SQLException {
        String nombre = gasto.getCategoria().getNombre().strip();
        long categoriaId = buscarOCrearCategoria(conexion, nombre);
        GastoRepositorySQLite.insertar(conexion, gasto, null, categoriaId);
    }

    private long buscarOCrearCategoria(Connection conexion, String nombre) throws SQLException {
        try (Statement consulta = conexion.createStatement();
                ResultSet filas = consulta.executeQuery("SELECT id, nombre FROM categorias")) {
            while (filas.next()) {
                if (nombre.equalsIgnoreCase(filas.getString("nombre").strip())) {
                    return filas.getLong("id");
                }
            }
        }
        String sql = "INSERT INTO categorias(nombre) VALUES (?) RETURNING id";
        try (PreparedStatement insertar = conexion.prepareStatement(sql)) {
            insertar.setString(1, nombre);
            try (ResultSet fila = insertar.executeQuery()) {
                fila.next();
                return fila.getLong(1);
            }
        }
    }
}
