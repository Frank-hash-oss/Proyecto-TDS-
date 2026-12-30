package gestiongastos.consola;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Scanner;

import gestiongastos.ConfiguracionAplicacion;
import gestiongastos.modelo.Categoria;
import gestiongastos.modelo.Gasto;
import gestiongastos.servicio.ErrorActualizacionAlertasException;
import gestiongastos.servicio.GestionGastos;

public class ConsolaGastos {

    public static void main(String[] args) {
        try (Scanner entrada = new Scanner(System.in)) {
            GestionGastos gestion = ConfiguracionAplicacion
                    .getInstancia()
                    .getGestion();

            boolean continuar = true;

            while (continuar && entrada.hasNextLine()) {
                mostrarMenu();

                String opcion = entrada.nextLine().strip();

                try {
                    switch (opcion) {
                        case "1" -> listarGastos(gestion);
                        case "2" -> registrarGasto(entrada, gestion);
                        case "3" -> modificarGasto(entrada, gestion);
                        case "4" -> eliminarGasto(entrada, gestion);
                        case "5" -> listarCategorias(gestion);
                        case "6" -> crearCategoria(entrada, gestion);
                        case "0" -> continuar = false;
                        default -> System.out.println("Opcion no valida.");
                    }

                } catch (ErrorActualizacionAlertasException error) {
                    System.out.println(
                            "El cambio del gasto YA está guardado, "
                            + "pero fallo la comprobacion de alertas. "
                            + "No repitas la operacion.");

                } catch (Exception error) {
                    System.out.println(
                            "No se pudo completar la operacion: "
                            + error.getMessage());
                }
            }

        } catch (Exception error) {
            System.out.println("Error al iniciar la consola.");
            error.printStackTrace();
        }
    }

    private static void mostrarMenu() {
        System.out.println();
        System.out.println("GESTIÓN DE GASTOS");
        System.out.println("1. Consultar gastos");
        System.out.println("2. Registrar gasto");
        System.out.println("3. Modificar gasto");
        System.out.println("4. Eliminar gasto");
        System.out.println("5. Consultar categorias");
        System.out.println("6. Crear categoria");
        System.out.println("0. Salir");
        System.out.print("Elige una opcion: ");
    }

    private static void listarGastos(GestionGastos gestion) {
        var gastos = gestion.getGastos();

        if (gastos.isEmpty()) {
            System.out.println("No hay gastos registrados.");
            return;
        }

        for (Gasto gasto : gastos) {
            System.out.println(
                    "ID: " + gasto.getId()
                    + " | Fecha: " + gasto.getFecha()
                    + " | Importe: "
                    + gasto.getCantidad().toPlainString() + " €"
                    + " | Categoría: "
                    + gasto.getCategoria().getNombre());
        }
    }

    private static void listarCategorias(GestionGastos gestion) {
        var categorias = gestion.getCategorias();

        if (categorias.isEmpty()) {
            System.out.println("No hay categorias registradas.");
            return;
        }

        for (Categoria categoria : categorias) {
            System.out.println(
                    categoria.getId() + " - " + categoria.getNombre());
        }
    }

    private static void crearCategoria(
            Scanner entrada, GestionGastos gestion) throws Exception {

        String nombre = pedirTexto(entrada, "Nombre de la categoria: ");

        Categoria categoria = gestion.crearCategoria(nombre);

        System.out.println(
                "Categoría creada con ID " + categoria.getId());
    }

    private static void registrarGasto(
            Scanner entrada, GestionGastos gestion) throws Exception {

        if (gestion.getCategorias().isEmpty()) {
            System.out.println("Crea primero una categoria.");
            return;
        }

        listarCategorias(gestion);

        BigDecimal cantidad = pedirImporte(entrada);
        LocalDate fecha = pedirFecha(entrada);

        long categoriaId = Long.parseLong(
                pedirTexto(entrada, "ID de la categoria: "));

        Gasto gasto = gestion.registrarGasto(
                cantidad, fecha, categoriaId);

        System.out.println(
                "Gasto registrado con ID " + gasto.getId());
    }

    private static void modificarGasto(
            Scanner entrada, GestionGastos gestion) throws Exception {

        long id = Long.parseLong(
                pedirTexto(entrada, "ID del gasto que quieres modificar: "));

        Gasto anterior = gestion.buscarGasto(id);

        System.out.println(
                "Gasto actual: " + anterior.getCantidad()
                + " € | " + anterior.getFecha()
                + " | " + anterior.getCategoria().getNombre());

        System.out.println("Introduce todos los nuevos datos:");
        listarCategorias(gestion);

        BigDecimal cantidad = pedirImporte(entrada);
        LocalDate fecha = pedirFecha(entrada);

        long categoriaId = Long.parseLong(
                pedirTexto(entrada, "ID de la categoria: "));

        gestion.modificarGasto(id, cantidad, fecha, categoriaId);

        System.out.println("Gasto modificado.");
    }

    private static void eliminarGasto(
            Scanner entrada, GestionGastos gestion) throws Exception {

        long id = Long.parseLong(
                pedirTexto(entrada, "ID del gasto que quieres eliminar: "));

        Gasto gasto = gestion.buscarGasto(id);

        System.out.println(
                "Se eliminara: " + gasto.getCantidad()
                + " € | " + gasto.getFecha()
                + " | " + gasto.getCategoria().getNombre());

        String confirmacion = pedirTexto(
                entrada, "¿Confirmas el borrado? (s/n): ");

        if (!confirmacion.equalsIgnoreCase("s")) {
            System.out.println("Operacion cancelada.");
            return;
        }

        gestion.eliminarGasto(id);
        System.out.println("Gasto eliminado.");
    }

    private static BigDecimal pedirImporte(Scanner entrada) {
        String texto = pedirTexto(entrada, "Importe en euros: ");
        return new BigDecimal(texto.replace(',', '.'));
    }

    private static LocalDate pedirFecha(Scanner entrada) {
        String texto = pedirTexto(entrada, "Fecha (AAAA-MM-DD): ");
        return LocalDate.parse(texto);
    }

    private static String pedirTexto(
            Scanner entrada, String mensaje) {

        System.out.print(mensaje);
        return entrada.nextLine().strip();
    }
}