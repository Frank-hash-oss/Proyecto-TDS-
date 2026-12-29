package gestiongastos.ui;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import gestiongastos.modelo.Categoria;
import gestiongastos.modelo.Gasto;
import gestiongastos.servicio.ConsultaGastos;
import gestiongastos.servicio.SeguimientoGastos;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

/** Demostración local con gastos fijos, separada de los datos del equipo. */
public class DemoSeguimiento extends Application {

    @Override
    public void start(Stage ventana) throws Exception {
        LocalDate hoy = LocalDate.now();
        Categoria transporte = new Categoria(1, "Transporte");
        Categoria comida = new Categoria(2, "Alimentación");
        Categoria ocio = new Categoria(3, "Ocio");
        List<Categoria> categorias = List.of(transporte, comida, ocio);
        List<Gasto> gastos = List.of(
                new Gasto(1, new BigDecimal("45.00"), hoy, transporte),
                new Gasto(2, new BigDecimal("26.50"), hoy, transporte),
                new Gasto(3, new BigDecimal("52.30"), hoy, comida),
                new Gasto(4, new BigDecimal("17.95"), hoy.minusDays(2), ocio),
                new Gasto(5, new BigDecimal("31.40"), hoy.minusMonths(1), comida));
        Path archivo = Path.of("target", "gastos-demo.db");
        Files.createDirectories(archivo.getParent());
        SeguimientoGastos seguimiento = new SeguimientoGastos(new ConsultaGastos(() -> gastos, () -> categorias), archivo);
        VistaSeguimiento vista = new VistaSeguimiento(seguimiento);
        ventana.setTitle("Gestión de Gastos · Demostración");
        ventana.setScene(new Scene(vista.contenido()));
        ventana.setMinWidth(840);
        ventana.setMinHeight(620);
        ventana.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
