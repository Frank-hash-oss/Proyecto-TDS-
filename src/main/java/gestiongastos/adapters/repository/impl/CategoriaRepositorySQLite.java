package gestiongastos.adapters.repository.impl;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import gestiongastos.adapters.repository.CategoriaRepository;
import gestiongastos.adapters.repository.exceptions.ElementoExistenteException;
import gestiongastos.adapters.repository.exceptions.ElementoNoEncontradoException;
import gestiongastos.adapters.repository.exceptions.ErrorPersistenciaException;
import gestiongastos.modelo.Categoria;

public class CategoriaRepositorySQLite implements CategoriaRepository {

    private final ConexionSQLite conexion;

    public CategoriaRepositorySQLite(Path archivo)
            throws ErrorPersistenciaException {

        conexion = new ConexionSQLite(archivo);
        crearTabla();
    }

    private void crearTabla() throws ErrorPersistenciaException {
        String sql = """
                CREATE TABLE IF NOT EXISTS categorias (
                    id INTEGER PRIMARY KEY,
                    nombre TEXT NOT NULL
                )
                """;

        try (Connection acceso=conexion.abrir();
                Statement sentencia=acceso.createStatement()) {

            sentencia.executeUpdate(sql);

        } catch (SQLException error) {
            throw new ErrorPersistenciaException(error);
        }
    }

    
    @Override
    public List<Categoria> getCategorias() {
        List<Categoria> categorias = new ArrayList<>();

        String sql = "SELECT id, nombre FROM categorias ORDER BY id";

        try (Connection acceso = conexion.abrir();
                PreparedStatement sentencia=acceso.prepareStatement(sql);
                ResultSet resultado=sentencia.executeQuery()) {

            while (resultado.next()) {
                Categoria categoria = new Categoria(
                        resultado.getLong("id"),
                        resultado.getString("nombre")
                );

                categorias.add(categoria);
            }

        } catch (SQLException error) {
            throw new IllegalStateException(
                    "No se pudieron consultar las categorias", error);
        }

        return categorias;
    }
    

    @Override
    public Categoria findById(long id)
            throws ElementoNoEncontradoException {

        String sql = "SELECT id, nombre FROM categorias WHERE id = ?";

        try (Connection acceso = conexion.abrir();
                PreparedStatement sentencia = acceso.prepareStatement(sql)) {

            sentencia.setLong(1, id);

            try (ResultSet resultado = sentencia.executeQuery()) {
                if (resultado.next()) {
                    return new Categoria(
                            resultado.getLong("id"),
                            resultado.getString("nombre")
                    );
                }
            }

        } catch (SQLException error) {
            throw new IllegalStateException(
                    "No se pudo consultar la categoria", error);
        }

        throw new ElementoNoEncontradoException(
                "No existe la categoria con identificador " + id);
    }
    

    @Override
    public void addCategoria(Categoria categoria)
            throws ElementoExistenteException, ErrorPersistenciaException {

        if (categoria == null) {
            throw new IllegalArgumentException(
                    "La categoria es obligatoria");
        }

        String sql = "INSERT INTO categorias (id, nombre) VALUES (?, ?)";

        try (Connection acceso=conexion.abrir();
                PreparedStatement sentencia=acceso.prepareStatement(sql)) {

            sentencia.setLong(1, categoria.getId());
            sentencia.setString(2, categoria.getNombre());

            sentencia.executeUpdate();

        } catch (SQLException error) {
            if (error.getErrorCode() == 19) {
                throw new ElementoExistenteException(
                        "Ya existe una categoria con ese identificador");
            }

            throw new ErrorPersistenciaException(error);
        }
    }
}