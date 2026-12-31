package gestiongastos.adapters.importacion;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class LectorCSV {
    private static final String CABECERA = "Date,Account,Category,Subcategory,Note,Payer,Amount,Currency";

    public List<List<String>> leerFilas(Path fichero) throws IOException {
        List<String> lineas = Files.readAllLines(fichero);
        if (lineas.isEmpty() || !lineas.get(0).replace("\uFEFF", "").equals(CABECERA)) {
            throw new IOException("La cabecera no corresponde al CSV de gastos");
        }

        List<List<String>> filas = new ArrayList<>();
        for (int i = 1; i < lineas.size(); i++) {
            filas.add(separar(lineas.get(i)));
        }
        return filas;
    }

    private List<String> separar(String linea) throws IOException {
        List<String> campos = new ArrayList<>();
        StringBuilder campo = new StringBuilder();
        boolean entreComillas = false;
        for (char c : linea.toCharArray()) {
            if (c == '"') {
                entreComillas = !entreComillas;
            } else if (c == ',' && !entreComillas) {
                campos.add(campo.toString().trim());
                campo.setLength(0);
            } else {
                campo.append(c);
            }
        }
        if (entreComillas) {
            throw new IOException("Faltan comillas de cierre");
        }
        campos.add(campo.toString().trim());
        return campos;
    }
}
