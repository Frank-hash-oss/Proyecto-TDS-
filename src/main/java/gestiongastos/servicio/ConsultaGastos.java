package gestiongastos.servicio;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Month;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;

import gestiongastos.modelo.Categoria;
import gestiongastos.modelo.Gasto;

public class ConsultaGastos {
    private final Supplier<List<? extends Gasto>> gastos;
    private final Supplier<List<? extends Categoria>> categorias;
    private final FiltroGastos filtro = new FiltroGastos();

    public ConsultaGastos(Supplier<List<? extends Gasto>> gastos,
            Supplier<List<? extends Categoria>> categorias) {
        this.gastos = Objects.requireNonNull(gastos);
        this.categorias = Objects.requireNonNull(categorias);
    }

    public List<Gasto> getGastos() {
        return List.copyOf(gastos.get());
    }

    public List<Categoria> getCategorias() {
        return List.copyOf(categorias.get());
    }

    public Resultado consultar(List<Month> meses, List<Long> categorias, LocalDate desde, LocalDate hasta) {
        List<Gasto> visibles = filtro.filtrar(getGastos(), meses, categorias, desde, hasta);
        Map<Long, TotalCategoria> totales = new LinkedHashMap<>();
        for (Gasto gasto : visibles) {
            Categoria categoria = gasto.getCategoria();
            TotalCategoria nuevo = new TotalCategoria(categoria, gasto.getCantidad());
            totales.merge(categoria.getId(), nuevo, (anterior, actual) ->
                    new TotalCategoria(anterior.categoria(), anterior.importe().add(actual.importe())));
        }
        return new Resultado(visibles, new ArrayList<>(totales.values()));
    }

    public record Resultado(List<Gasto> gastos, List<TotalCategoria> totales) {
        public Resultado {
            gastos = List.copyOf(gastos);
            totales = List.copyOf(totales);
        }
    }

    public record TotalCategoria(Categoria categoria, BigDecimal importe) {
    }
}
