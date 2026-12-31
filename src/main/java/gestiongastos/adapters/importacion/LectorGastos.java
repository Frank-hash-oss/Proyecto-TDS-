package gestiongastos.adapters.importacion;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import gestiongastos.modelo.Gasto;

public interface LectorGastos {
    List<Gasto> leer(Path fichero) throws IOException;
}
