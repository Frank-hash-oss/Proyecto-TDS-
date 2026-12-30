package gestiongastos.adapters.repository.impl;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Objects;

public class ConexionSQLite {

    private final String url;

    public ConexionSQLite(Path archivo) {
        Objects.requireNonNull(archivo, "El archivo es obligatorio");

        url = "jdbc:sqlite:" + archivo.toAbsolutePath().normalize();
    }

    public Connection abrir() throws SQLException {
        Connection conexion = DriverManager.getConnection(url);

        try (Statement sentencia = conexion.createStatement()) {
            sentencia.execute("PRAGMA foreign_keys = ON");
            sentencia.execute("PRAGMA busy_timeout = 5000");
        } catch (SQLException error) {
            try {
                conexion.close();
            } catch (SQLException errorCierre) {
                error.addSuppressed(errorCierre);
            }

            throw error;
        }

        return conexion;
    }
}