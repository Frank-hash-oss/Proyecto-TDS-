package gestiongastos.adapters.importacion;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.List;

import gestiongastos.modelo.Categoria;
import gestiongastos.modelo.Gasto;

public class AdaptadorCSV implements LectorGastos {

    private final LectorCSV lector;
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("M/d/uuuu H:mm")
            .withResolverStyle(ResolverStyle.STRICT);

    public AdaptadorCSV(LectorCSV lector) {
        this.lector = lector;
    }

    @Override
    public List<Gasto> leer(Path fichero) throws IOException {
        List<List<String>> filas = lector.leerFilas(fichero);
        List<Gasto> gastos = new ArrayList<>();
        for (int i = 0; i < filas.size(); i++) {
            List<String> campos = filas.get(i);
            if (campos.size() == 1 && campos.get(0).isBlank()) {
                continue;
            }
            try {
                gastos.add(convertir(campos));
            } catch (RuntimeException e) {
                throw new IOException("Error en la línea " + (i + 2) + ": " + e.getMessage(), e);
            }
        }
        return gastos;
    }

    private Gasto convertir(List<String> campos) {
        if (campos.size() != 8 || !campos.get(7).equals("EUR")) {
            throw new IllegalArgumentException("Se esperan ocho campos e importes en EUR");
        }
        LocalDateTime fecha = LocalDateTime.parse(campos.get(0), FECHA);
        Categoria categoria = new Categoria(0, campos.get(3));
        BigDecimal cantidad = new BigDecimal(campos.get(6)).setScale(2);
        Gasto gasto = new Gasto(0, cantidad, fecha.toLocalDate(), categoria);
        if (!campos.get(1).equalsIgnoreCase("Personal")) {
            gasto.asignarCuenta(campos.get(1), campos.get(5));
        }
        return gasto;
    }

}
