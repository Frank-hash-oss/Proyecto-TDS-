package gestiongastos.adapters.repository.impl;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import gestiongastos.adapters.repository.AlertaRepository;
import gestiongastos.adapters.repository.exceptions.ErrorPersistenciaException;
import gestiongastos.modelo.alertas.AlertaGasto;
import gestiongastos.modelo.alertas.NotificacionGasto;
import gestiongastos.modelo.alertas.PeriodicidadAlerta;
import gestiongastos.modelo.alertas.PeriodoAlerta;

public class AlertaRepositorySQLite implements AlertaRepository {
    private final String url;

    public AlertaRepositorySQLite(Path archivo) throws ErrorPersistenciaException {
        url = "jdbc:sqlite:" + archivo.toAbsolutePath().normalize();
        ejecutar(conexion -> {
            try (Statement sentencia = conexion.createStatement()) {
                sentencia.executeUpdate("""
                        CREATE TABLE IF NOT EXISTS alertas_gasto (
                            id INTEGER PRIMARY KEY,
                            periodicidad TEXT NOT NULL CHECK (periodicidad IN ('SEMANAL', 'MENSUAL')),
                            limite_centimos INTEGER NOT NULL CHECK (limite_centimos > 0),
                            categoria_id INTEGER,
                            activa INTEGER NOT NULL CHECK (activa IN (0, 1))
                        )
                        """);
                sentencia.executeUpdate("""
                        CREATE TABLE IF NOT EXISTS notificaciones_gasto (
                            id INTEGER PRIMARY KEY,
                            alerta_id INTEGER NOT NULL REFERENCES alertas_gasto(id),
                            periodicidad TEXT NOT NULL,
                            categoria_id INTEGER,
                            periodo_inicio TEXT NOT NULL,
                            periodo_fin TEXT NOT NULL,
                            limite_centimos INTEGER NOT NULL,
                            total_centimos TEXT NOT NULL,
                            registrada_en TEXT NOT NULL,
                            leida INTEGER NOT NULL DEFAULT 0 CHECK (leida IN (0, 1)),
                            UNIQUE (alerta_id, periodo_inicio)
                        )
                        """);
            }
            return null;
        });
    }

    @Override
    public List<AlertaGasto> getAlertas() throws ErrorPersistenciaException {
        return ejecutar(conexion -> {
            List<AlertaGasto> alertas = new ArrayList<>();
            try (Statement consulta = conexion.createStatement();
                    ResultSet filas = consulta.executeQuery("SELECT * FROM alertas_gasto ORDER BY id")) {
                while (filas.next()) {
                    alertas.add(new AlertaGasto(filas.getLong("id"),
                            PeriodicidadAlerta.valueOf(filas.getString("periodicidad")),
                            BigDecimal.valueOf(filas.getLong("limite_centimos"), 2),
                            leerCategoria(filas), filas.getBoolean("activa")));
                }
            }
            return alertas;
        });
    }

    @Override
    public AlertaGasto addAlerta(AlertaGasto alerta) throws ErrorPersistenciaException {
        return ejecutar(conexion -> {
            try (PreparedStatement sentencia = conexion.prepareStatement("""
                    INSERT INTO alertas_gasto (periodicidad, limite_centimos, categoria_id, activa)
                    VALUES (?, ?, ?, ?) RETURNING id
                    """)) {
                sentencia.setString(1, alerta.periodicidad().name());
                sentencia.setLong(2, alerta.limite().movePointRight(2).longValueExact());
                escribirCategoria(sentencia, 3, alerta.categoriaId());
                sentencia.setBoolean(4, alerta.activa());
                try (ResultSet fila = sentencia.executeQuery()) {
                    if (!fila.next()) {
                        throw new SQLException("No se obtuvo el identificador de la alerta");
                    }
                    return new AlertaGasto(fila.getLong("id"), alerta.periodicidad(),
                            alerta.limite(), alerta.categoriaId(), alerta.activa());
                }
            }
        });
    }

    @Override
    public void desactivar(long id) throws ErrorPersistenciaException {
        actualizarEstado("UPDATE alertas_gasto SET activa = 0 WHERE id = ?", id);
    }

    @Override
    public List<NotificacionGasto> getNotificaciones() throws ErrorPersistenciaException {
        return ejecutar(conexion -> {
            List<NotificacionGasto> notificaciones = new ArrayList<>();
            try (Statement consulta = conexion.createStatement();
                    ResultSet filas = consulta.executeQuery("SELECT * FROM notificaciones_gasto ORDER BY id DESC")) {
                while (filas.next()) {
                    PeriodoAlerta periodo = new PeriodoAlerta(
                            LocalDate.parse(filas.getString("periodo_inicio")),
                            LocalDate.parse(filas.getString("periodo_fin")));
                    notificaciones.add(new NotificacionGasto(filas.getLong("id"), filas.getLong("alerta_id"),
                            PeriodicidadAlerta.valueOf(filas.getString("periodicidad")), leerCategoria(filas),
                            periodo, BigDecimal.valueOf(filas.getLong("limite_centimos"), 2),
                            new BigDecimal(filas.getString("total_centimos")).movePointLeft(2),
                            Instant.parse(filas.getString("registrada_en")), filas.getBoolean("leida")));
                }
            }
            return notificaciones;
        });
    }

    @Override
    public void registrarNotificaciones(List<NotificacionGasto> notificaciones) throws ErrorPersistenciaException {
        if (notificaciones.isEmpty()) {
            return;
        }
        ejecutar(conexion -> {
            conexion.setAutoCommit(false);
            try (PreparedStatement sentencia = conexion.prepareStatement("""
                    INSERT INTO notificaciones_gasto (
                        alerta_id, periodicidad, categoria_id, periodo_inicio, periodo_fin,
                        limite_centimos, total_centimos, registrada_en)
                    SELECT id, ?, ?, ?, ?, ?, ?, ? FROM alertas_gasto WHERE id = ? AND activa = 1
                    ON CONFLICT (alerta_id, periodo_inicio) DO NOTHING
                    """)) {
                for (NotificacionGasto aviso : notificaciones) {
                    sentencia.setString(1, aviso.periodicidad().name());
                    escribirCategoria(sentencia, 2, aviso.categoriaId());
                    sentencia.setString(3, aviso.periodo().inicio().toString());
                    sentencia.setString(4, aviso.periodo().fin().toString());
                    sentencia.setLong(5, aviso.limite().movePointRight(2).longValueExact());
                    sentencia.setString(6, aviso.total().movePointRight(2).toBigIntegerExact().toString());
                    sentencia.setString(7, aviso.registradaEn().toString());
                    sentencia.setLong(8, aviso.alertaId());
                    sentencia.addBatch();
                }
                sentencia.executeBatch();
                conexion.commit();
            } catch (SQLException | ArithmeticException error) {
                try {
                    conexion.rollback();
                } catch (SQLException falloRollback) {
                    error.addSuppressed(falloRollback);
                }
                throw error;
            }
            return null;
        });
    }

    @Override
    public void marcarLeida(long id) throws ErrorPersistenciaException {
        actualizarEstado("UPDATE notificaciones_gasto SET leida = 1 WHERE id = ?", id);
    }

    private void actualizarEstado(String sql, long id) throws ErrorPersistenciaException {
        ejecutar(conexion -> {
            try (PreparedStatement sentencia = conexion.prepareStatement(sql)) {
                sentencia.setLong(1, id);
                sentencia.executeUpdate();
            }
            return null;
        });
    }

    private <T> T ejecutar(OperacionSQL<T> operacion) throws ErrorPersistenciaException {
        try (Connection conexion = DriverManager.getConnection(url)) {
            try (Statement configuracion = conexion.createStatement()) {
                configuracion.execute("PRAGMA busy_timeout = 5000");
                configuracion.execute("PRAGMA foreign_keys = ON");
            }
            return operacion.ejecutar(conexion);
        } catch (SQLException | ArithmeticException error) {
            throw new ErrorPersistenciaException(error);
        }
    }

    private static Long leerCategoria(ResultSet filas) throws SQLException {
        long id = filas.getLong("categoria_id");
        return filas.wasNull() ? null : id;
    }

    private static void escribirCategoria(PreparedStatement sentencia, int indice, Long id) throws SQLException {
        if (id == null) {
            sentencia.setNull(indice, Types.BIGINT);
        } else {
            sentencia.setLong(indice, id);
        }
    }

    @FunctionalInterface
    private interface OperacionSQL<T> {
        T ejecutar(Connection conexion) throws SQLException;
    }
}
