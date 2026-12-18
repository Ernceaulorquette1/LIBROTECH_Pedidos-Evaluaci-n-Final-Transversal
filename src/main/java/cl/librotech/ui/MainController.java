package cl.librotech.ui;

import cl.librotech.data.LibreriaRepository;
import cl.librotech.model.*;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.fxml.FXML;
import javafx.scene.control.*;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

public final class MainController {
    private final LibreriaRepository repository;
    private final NumberFormat moneda = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-CL"));
    private int idEdicion;
    private PedidoGuardado pedidoEnEdicion;
    @FXML private Tab pestanaPedidos;
    @FXML private TableView<PedidoResumen> pedidosGuardados;
    @FXML private Button guardarPedido;
    @FXML private Button cancelarPedido;
    @FXML private Label modoPedido;
    private int categoriaIdEdicion;

    @FXML private TabPane pestanas;
    @FXML private Tab pestanaHistorial;
    @FXML private TextField filtro;
    @FXML private TextField titulo;
    @FXML private TextField precio;
    @FXML private TextField stock;
    @FXML private TextField cantidad;
    @FXML private ComboBox<String> tipo;
    @FXML private TextField nombreCliente;
    @FXML private TextField direccionCliente;
    @FXML private ComboBox<Opcion> cliente;
    @FXML private ComboBox<Libro> libroPedido;
    @FXML private CheckBox activo;
    @FXML private TableView<RegistroCatalogo> catalogo;
    @FXML private TableView<DetallePedido> carrito;
    @FXML private TableView<Venta> ventas;
    @FXML private Label modo;
    @FXML private Label total;
    @FXML private Label estado;

    public MainController(LibreriaRepository repository) {
        this.repository = repository;
    }

    @FXML
    private void initialize() {
        tipo.getItems().setAll("Físico", "Digital");
        stock.disableProperty().bind(tipo.valueProperty().isNotEqualTo("Físico"));
        columna(catalogo, "ID", 55, fila -> String.valueOf(fila.libro().id()));
        columna(catalogo, "Nombre cliente", 145, fila -> textoOpcional(fila.cliente()));
        columna(catalogo, "Dirección", 165, fila -> textoOpcional(fila.direccion()));
        columna(catalogo, "Producto", 180, fila -> fila.libro().titulo());
        columna(catalogo, "Categoría", 100, fila -> fila.libro() instanceof LibroFisico ? "Físico" : "Digital");
        columna(catalogo, "Precio", 105, fila -> moneda.format(fila.libro().precio()));
        columna(catalogo, "Stock", 75, fila -> fila.libro() instanceof LibroFisico f ? String.valueOf(f.stock()) : "—");
        columna(catalogo, "Activo", 70, fila -> fila.libro().activo() ? "Sí" : "No");
        columna(carrito, "Libro", 300, d -> d.libro().titulo());
        columna(carrito, "Cantidad", 110, d -> String.valueOf(d.cantidad()));
        columna(carrito, "Precio unitario", 140, d -> moneda.format(d.libro().precio()));
        columna(carrito, "Subtotal", 140, d -> moneda.format(d.subtotal()));
        columna(pedidosGuardados, "Pedido", 90, p -> String.valueOf(p.id()));
        columna(pedidosGuardados, "Fecha", 180, p -> p.fecha().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")));
        columna(pedidosGuardados, "Cliente", 240, PedidoResumen::cliente);
        columna(pedidosGuardados, "Total", 135, p -> moneda.format(p.total()));
        columna(ventas, "Pedido", 75, v -> String.valueOf(v.pedidoId()));
        columna(ventas, "Fecha", 155, v -> v.fecha().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")));
        columna(ventas, "Cliente", 180, Venta::cliente);
        columna(ventas, "Libro", 210, Venta::libro);
        columna(ventas, "Cantidad", 90, v -> String.valueOf(v.cantidad()));
        columna(ventas, "Precio unitario", 120, v -> moneda.format(v.precioUnitario()));
        columna(ventas, "Subtotal", 105, v -> moneda.format(v.subtotal()));
        carrito.getSelectionModel().selectedItemProperty().addListener((obs, antes, detalle) -> {
            if (detalle != null) {
                libroPedido.setValue(libroPedido.getItems().stream()
                        .filter(libro -> libro.id() == detalle.libro().id()).findFirst().orElse(null));
                cantidad.setText(String.valueOf(detalle.cantidad()));
            }
        });
        pestanas.getSelectionModel().selectedItemProperty().addListener((obs, antes, actual) -> {
            if (actual == pestanaPedidos) {
                cargarPedidos();
            }
            if (actual == pestanaHistorial) {
                cargarHistorial();
            }
        });
        limpiar();
        actualizarTotal();
        recargar();
    }

    @FXML private void recargar() {
        ejecutar("Cargar datos", () -> {
            cargarClientes();
            cargarLibros();
            informar("Datos cargados.");
        });
    }

    @FXML private void buscar() {
        ejecutar("Buscar libros", () -> {
            catalogo.getItems().setAll(repository.catalogo(filtro.getText()));
            informar("Búsqueda completada.");
        });
    }

    private void cargarLibros() throws SQLException {
        List<Libro> libros = repository.libros("");
        catalogo.getItems().setAll(repository.catalogo(filtro.getText()));
        libroPedido.getItems().setAll(libros.stream().filter(Libro::activo).toList());
    }

    @FXML private void guardar() {
        ejecutar("Guardar libro", () -> {
            String tipoElegido = exigir(tipo.getValue(), "Selecciona un tipo.");
            BigDecimal valor = new BigDecimal(precio.getText().strip());
            int categoriaId = categoriaIdEdicion;
            if (idEdicion == 0) {
                categoriaId = repository.categorias().stream()
                        .filter(opcion -> "General".equals(opcion.nombre())).findFirst()
                        .orElseThrow(() -> new IllegalArgumentException("Importa el script para preparar las categorías internas."))
                        .id();
            }
            Libro libro = tipoElegido.equals("Físico")
                    ? new LibroFisico(idEdicion, categoriaId, titulo.getText(), valor, activo.isSelected(),
                    Integer.parseInt(stock.getText().strip()))
                    : new LibroDigital(idEdicion, categoriaId, titulo.getText(), valor, activo.isSelected());
            repository.guardar(libro);
            limpiar();
            refrescarTrasGuardar("Libro guardado.");
        });
    }

    @FXML private void editar() {
        ejecutar("Editar libro", () -> {
            Libro libro = seleccionado();
            idEdicion = libro.id();
            modo.setText("Editando libro #" + idEdicion);
            titulo.setText(libro.titulo());
            precio.setText(libro.precio().toPlainString());
            categoriaIdEdicion = libro.categoriaId();
            tipo.setValue(libro instanceof LibroFisico ? "Físico" : "Digital");
            stock.setText(libro instanceof LibroFisico f ? String.valueOf(f.stock()) : "");
            activo.setSelected(libro.activo());
        });
    }

    @FXML private void eliminar() {
        ejecutar("Eliminar libro", () -> {
            Libro libro = seleccionado();
            Alert alerta = new Alert(Alert.AlertType.CONFIRMATION,
                    "¿Eliminar «" + libro.titulo() + "»?", ButtonType.OK, ButtonType.CANCEL);
            alerta.initOwner(catalogo.getScene().getWindow());
            if (alerta.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
                repository.eliminar(libro.id());
                if (idEdicion == libro.id()) {
                    limpiar();
                }
                refrescarTrasGuardar("Libro eliminado.");
            }
        });
    }

    @FXML private void limpiar() {
        idEdicion = 0;
        modo.setText("Registro libro");
        titulo.clear();
        categoriaIdEdicion = 0;
        tipo.setValue("Físico");
        precio.clear();
        stock.clear();
        activo.setSelected(true);
    }

    @FXML private void agregar() {
        ejecutar("Agregar libro", () -> {
            Libro libro = exigir(libroPedido.getValue(), "Selecciona un libro.");
            int unidades = Integer.parseInt(cantidad.getText().strip());
            DetallePedido nuevaLinea = prepararLinea(libro, unidades);
            for (DetallePedido detalle : carrito.getItems()) {
                if (detalle.libro().id() == libro.id()) {
                    throw new IllegalArgumentException("El libro ya está agregado. Usa Modificar línea para cambiar su cantidad.");
                }
            }
            carrito.getItems().add(nuevaLinea);
            cantidad.clear();
            actualizarTotal();
            informar("Libro agregado al pedido.");
        });
    }

    @FXML private void modificarLinea() {
        ejecutar("Modificar línea", () -> {
            int indice = carrito.getSelectionModel().getSelectedIndex();
            DetallePedido actual = exigir(carrito.getSelectionModel().getSelectedItem(),
                    "Selecciona una línea del pedido.");
            Libro libro = libroPedido.getValue() == null ? actual.libro() : libroPedido.getValue();
            int unidades = Integer.parseInt(cantidad.getText().strip());
            DetallePedido nuevaLinea = prepararLinea(libro, unidades);
            for (int i = 0; i < carrito.getItems().size(); i++) {
                if (i != indice && carrito.getItems().get(i).libro().id() == libro.id()) {
                    throw new IllegalArgumentException("Ese libro ya está en otra línea del pedido.");
                }
            }
            carrito.getItems().set(indice, nuevaLinea);
            carrito.getSelectionModel().select(indice);
            actualizarTotal();
            informar("Línea modificada.");
        });
    }

    @FXML private void quitar() {
        ejecutar("Quitar línea", () -> {
            DetallePedido detalle = exigir(carrito.getSelectionModel().getSelectedItem(), "Selecciona una línea.");
            carrito.getItems().remove(detalle);
            actualizarTotal();
            informar("Línea retirada.");
        });
    }

    private DetallePedido prepararLinea(Libro libro, int unidades) {
        DetallePedido anterior = pedidoEnEdicion == null ? null : pedidoEnEdicion.pedido().detalles().stream()
                .filter(linea -> linea.libro().id() == libro.id()).findFirst().orElse(null);
        int adicionales = unidades - (anterior == null ? 0 : anterior.cantidad());
        if (unidades <= 0 || (adicionales > 0 && !libro.disponible(adicionales))) {
            throw new IllegalArgumentException("La cantidad debe ser positiva y estar disponible.");
        }
        return new DetallePedido(anterior == null ? libro : anterior.libro(), unidades);
    }

    @FXML private void cargarPedidos() {
        ejecutar("Cargar pedidos", () -> {
            pedidosGuardados.getItems().setAll(repository.pedidos());
            informar("Pedidos actualizados.");
        });
    }

    @FXML private void editarPedido() {
        ejecutar("Modificar pedido", () -> {
            PedidoResumen elegido = exigir(pedidosGuardados.getSelectionModel().getSelectedItem(),
                    "Selecciona un pedido guardado en la tabla.");
            abrirEdicionPedido(elegido.id());
        });
    }

    @FXML private void editarPedidoHistorial() {
        ejecutar("Modificar pedido", () -> {
            Venta elegida = exigir(ventas.getSelectionModel().getSelectedItem(), "Selecciona una fila del historial.");
            abrirEdicionPedido(elegida.pedidoId());
        });
    }

    private void abrirEdicionPedido(int id) throws SQLException {
        if (pedidoEnEdicion != null || !carrito.getItems().isEmpty()) {
            Alert alerta = new Alert(Alert.AlertType.CONFIRMATION,
                    "¿Descartar el borrador actual y abrir el pedido #" + id + "?",
                    ButtonType.OK, ButtonType.CANCEL);
            alerta.initOwner(carrito.getScene().getWindow());
            if (alerta.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) {
                return;
            }
        }
        PedidoGuardado guardado = repository.abrirPedido(id);
        cargarClientes();
        Opcion persona = cliente.getItems().stream().filter(c -> c.id() == guardado.pedido().clienteId())
                .findFirst().orElseThrow(() -> new IllegalArgumentException("No se encontró el cliente del pedido."));
        pedidoEnEdicion = guardado;
        cliente.setValue(persona);
        carrito.getItems().setAll(guardado.pedido().detalles());
        carrito.getSelectionModel().clearSelection();
        libroPedido.setValue(null);
        cantidad.clear();
        modoPedido.setText("Editando pedido #" + id);
        guardarPedido.setText("Guardar cambios");
        cancelarPedido.setDisable(false);
        actualizarTotal();
        pestanas.getSelectionModel().select(pestanaPedidos);
        informar("Selecciona una línea y usa Modificar línea para editarla.");
    }

    @FXML private void cancelarEdicionPedido() {
        limpiarPedido();
        informar("Edición cancelada.");
    }

    private void limpiarPedido() {
        pedidoEnEdicion = null;
        carrito.getItems().clear();
        cantidad.clear();
        libroPedido.setValue(null);
        modoPedido.setText("Nuevo pedido");
        guardarPedido.setText("Confirmar pedido");
        cancelarPedido.setDisable(true);
        actualizarTotal();
    }

    @FXML private void confirmar() {
        ejecutar(pedidoEnEdicion == null ? "Registrar pedido" : "Actualizar pedido", () -> {
            Opcion persona = exigir(cliente.getValue(), "Selecciona un cliente.");
            Pedido pedido = new Pedido(persona.id(), carrito.getItems());
            int id;
            String resultado;
            if (pedidoEnEdicion == null) {
                id = repository.registrar(pedido);
                resultado = "registrado";
            } else {
                id = pedidoEnEdicion.id();
                repository.actualizarPedido(pedidoEnEdicion, pedido);
                resultado = "actualizado";
            }
            limpiarPedido();
            String mensaje = "Pedido #" + id + " " + resultado + " por " + moneda.format(pedido.total()) + ".";
            try {
                pedidosGuardados.getItems().setAll(repository.pedidos());
                cargarLibros();
                informar(mensaje);
            } catch (SQLException e) {
                informar(mensaje + " Pulsa Actualizar pedidos para volver a cargar la lista.");
            }
        });
    }

    @FXML private void cargarHistorial() {
        ejecutar("Cargar historial", () -> {
            ventas.getItems().setAll(repository.historial());
            informar("Historial actualizado.");
        });
    }

    private void actualizarTotal() {
        BigDecimal suma = BigDecimal.ZERO;
        for (DetallePedido detalle : carrito.getItems()) {
            suma = suma.add(detalle.subtotal());
        }
        total.setText("Total " + moneda.format(suma));
    }

    private static String textoOpcional(String texto) {
        return texto == null || texto.isBlank() ? "—" : texto;
    }

    private void cargarClientes() throws SQLException {
        Opcion seleccionado = cliente.getValue();
        List<Opcion> opciones = repository.clientes();
        cliente.getItems().setAll(opciones);
        if (seleccionado != null) {
            cliente.setValue(opciones.stream().filter(opcion -> opcion.id() == seleccionado.id())
                    .findFirst().orElse(null));
        }
    }

    @FXML private void registrarCliente() {
        ejecutar("Registrar cliente", () -> {
            repository.registrarCliente(nombreCliente.getText(), direccionCliente.getText());
            nombreCliente.clear();
            direccionCliente.clear();
            try {
                cargarClientes();
                informar("Cliente registrado.");
            } catch (SQLException e) {
                informar("Cliente registrado. Pulsa Recargar datos para actualizar la lista.");
            }
        });
    }

    private Libro seleccionado() {
        return exigir(catalogo.getSelectionModel().getSelectedItem(), "Selecciona un libro de la tabla.").libro();
    }

    private static <T> T exigir(T valor, String mensaje) {
        if (valor == null) {
            throw new IllegalArgumentException(mensaje);
        }
        return valor;
    }

    private static <T> void columna(TableView<T> tabla, String titulo, int ancho, Function<T, String> texto) {
        TableColumn<T, String> columna = new TableColumn<>(titulo);
        columna.setPrefWidth(ancho);
        columna.setCellValueFactory(fila -> new ReadOnlyStringWrapper(texto.apply(fila.getValue())));
        tabla.getColumns().add(columna);
    }

    private void refrescarTrasGuardar(String mensaje) {
        try {
            cargarLibros();
            informar(mensaje);
        } catch (SQLException e) {
            informar(mensaje + " Pulsa Recargar datos para actualizar la tabla.");
        }
    }

    private void informar(String mensaje) {
        estado.setStyle("-fx-padding: 10 0 0 0;");
        estado.setText(mensaje);
    }

    private void ejecutar(String operacion, Accion accion) {
        try {
            accion.realizar();
        } catch (NumberFormatException e) {
            error(operacion, "Ingresa números válidos, sin separadores de miles.");
        } catch (IllegalArgumentException e) {
            error(operacion, e.getMessage());
        } catch (SQLException e) {
            String mensaje = switch (e.getErrorCode()) {
                case 1045 -> "Revisa el usuario y la contraseña de la base.";
                case 1049, 1054, 1146 -> "Importa scripts/librotech_mysql.sql en phpMyAdmin.";
                case 1451 -> "El libro tiene ventas registradas. Puedes editarlo y desmarcar Activo.";
                default -> "Revisa MySQL y la configuración de conexión. Código SQL " + e.getSQLState() + ".";
            };
            error(operacion, mensaje);
        }
    }

    private void error(String operacion, String mensaje) {
        estado.setStyle("-fx-padding: 10 0 0 0; -fx-text-fill: #a32424;");
        estado.setText(operacion + " · " + mensaje);
    }

    @FunctionalInterface
    private interface Accion {
        void realizar() throws SQLException;
    }
}
