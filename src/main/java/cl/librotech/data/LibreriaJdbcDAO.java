package cl.librotech.data;

import cl.librotech.model.*;
import java.sql.*;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.TreeSet;

public final class LibreriaJdbcDAO implements LibreriaDAO {
    private final ConexionBD conexiones;

    public LibreriaJdbcDAO(ConexionBD conexiones) {
        this.conexiones = conexiones;
    }

    @Override
    public List<Libro> listarLibros(String filtro) throws SQLException {
        String sql = "SELECT * FROM libro WHERE LOCATE(?, titulo) > 0 ORDER BY titulo, id";
        List<Libro> libros = new ArrayList<>();
        try (Connection cn = conexiones.abrir(); PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, filtro);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    libros.add(mapearLibro(rs));
                }
            }
        }
        return libros;
    }

    @Override
    public List<RegistroCatalogo> listarCatalogo(String filtro) throws SQLException {
        String sql = """
                SELECT l.*, c.nombre AS cliente_nombre, c.direccion AS cliente_direccion
                FROM libro l
                LEFT JOIN (
                    SELECT DISTINCT d.libro_id, p.cliente_id
                    FROM detalle_pedido d JOIN pedido p ON p.id = d.pedido_id
                ) compras ON compras.libro_id = l.id
                LEFT JOIN cliente c ON c.id = compras.cliente_id
                WHERE LOCATE(?, l.titulo) > 0
                ORDER BY l.titulo, l.id, c.nombre, c.id
                """;
        List<RegistroCatalogo> filas = new ArrayList<>();
        try (Connection cn = conexiones.abrir(); PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, filtro);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    filas.add(new RegistroCatalogo(mapearLibro(rs),
                            rs.getString("cliente_nombre"), rs.getString("cliente_direccion")));
                }
            }
        }
        return filas;
    }

    @Override
    public void insertarCliente(String nombre, String direccion) throws SQLException {
        try (Connection cn = conexiones.abrir();
             PreparedStatement ps = cn.prepareStatement("INSERT INTO cliente (nombre, direccion) VALUES (?, ?)")) {
            ps.setString(1, nombre);
            ps.setString(2, direccion);
            verificarFila(ps.executeUpdate());
        }
    }

    @Override
    public List<Opcion> listarCategorias() throws SQLException {
        return opciones("SELECT id, nombre FROM categoria ORDER BY nombre");
    }

    @Override
    public List<Opcion> listarClientes() throws SQLException {
        return opciones("SELECT id, nombre FROM cliente ORDER BY nombre, id");
    }

    private List<Opcion> opciones(String sql) throws SQLException {
        List<Opcion> opciones = new ArrayList<>();
        try (Connection cn = conexiones.abrir(); PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                opciones.add(new Opcion(rs.getInt("id"), rs.getString("nombre")));
            }
        }
        return opciones;
    }

    @Override
    public void insertar(Libro libro) throws SQLException {
        escribirLibro("""
                INSERT INTO libro (categoria_id, titulo, tipo, precio, activo, stock)
                VALUES (?, ?, ?, ?, ?, ?)
                """, libro);
    }

    @Override
    public void actualizar(Libro libro) throws SQLException {
        escribirLibro("""
                UPDATE libro SET categoria_id = ?, titulo = ?, tipo = ?, precio = ?, activo = ?, stock = ?
                WHERE id = ?
                """, libro);
    }

    private void escribirLibro(String sql, Libro libro) throws SQLException {
        try (Connection cn = conexiones.abrir(); PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, libro.categoriaId());
            ps.setString(2, libro.titulo());
            ps.setString(3, libro.tipo());
            ps.setBigDecimal(4, libro.precio());
            ps.setBoolean(5, libro.activo());
            if (libro instanceof LibroFisico fisico) {
                ps.setInt(6, fisico.stock());
            } else {
                ps.setNull(6, Types.INTEGER);
            }
            if (libro.id() != 0) {
                ps.setInt(7, libro.id());
            }
            verificarFila(ps.executeUpdate());
        }
    }

    @Override
    public void eliminar(int id) throws SQLException {
        try (Connection cn = conexiones.abrir();
             PreparedStatement ps = cn.prepareStatement("DELETE FROM libro WHERE id = ?")) {
            ps.setInt(1, id);
            verificarFila(ps.executeUpdate());
        }
    }

    @Override
    public int registrarPedido(Pedido pedido) throws SQLException {
        try (Connection cn = conexiones.abrir()) {
            cn.setAutoCommit(false);
            try {
                int id = insertarPedido(cn, pedido.clienteId());
                List<DetallePedido> detalles = new ArrayList<>(pedido.detalles());
                detalles.sort(Comparator.comparingInt(detalle -> detalle.libro().id()));
                for (DetallePedido detalle : detalles) {
                    registrarDetalle(cn, id, detalle);
                }
                cn.commit();
                return id;
            } catch (SQLException | RuntimeException error) {
                try {
                    cn.rollback();
                } catch (SQLException falloRollback) {
                    error.addSuppressed(falloRollback);
                }
                throw error;
            }
        }
    }

    private int insertarPedido(Connection cn, int clienteId) throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement(
                "INSERT INTO pedido (cliente_id) VALUES (?)", Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, clienteId);
            verificarFila(ps.executeUpdate());
            try (ResultSet claves = ps.getGeneratedKeys()) {
                if (claves.next()) {
                    return claves.getInt(1);
                }
            }
        }
        throw new SQLException("No se recuperó el identificador del pedido.");
    }

    private void registrarDetalle(Connection cn, int pedidoId, DetallePedido detalle) throws SQLException {
        Libro libro = bloquearLibro(cn, detalle.libro().id());
        if (!libro.disponible(detalle.cantidad())) {
            throw new IllegalArgumentException("Disponibilidad insuficiente para " + libro.titulo() + ".");
        }
        if (libro.precio().compareTo(detalle.libro().precio()) != 0) {
            throw new IllegalArgumentException("El precio cambió. Retira este libro del pedido y agrégalo de nuevo.");
        }
        insertarDetalle(cn, pedidoId, libro.id(), detalle.cantidad(), libro.precio());
        if (libro instanceof LibroFisico) {
            try (PreparedStatement ps = cn.prepareStatement("UPDATE libro SET stock = stock - ? WHERE id = ?")) {
                ps.setInt(1, detalle.cantidad());
                ps.setInt(2, libro.id());
                verificarFila(ps.executeUpdate());
            }
        }
    }

    private void insertarDetalle(Connection cn, int pedidoId, int libroId, int cantidad,
                                 BigDecimal precio) throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement("""
                INSERT INTO detalle_pedido (pedido_id, libro_id, cantidad, precio_unitario)
                VALUES (?, ?, ?, ?)
                """)) {
            ps.setInt(1, pedidoId);
            ps.setInt(2, libroId);
            ps.setInt(3, cantidad);
            ps.setBigDecimal(4, precio);
            verificarFila(ps.executeUpdate());
        }
    }

    @Override
    public List<PedidoResumen> pedidos() throws SQLException {
        String sql = """
                SELECT p.id, p.fecha, c.nombre, SUM(d.cantidad * d.precio_unitario) AS total
                FROM pedido p JOIN cliente c ON c.id = p.cliente_id
                JOIN detalle_pedido d ON d.pedido_id = p.id
                GROUP BY p.id, p.fecha, c.nombre ORDER BY p.id DESC
                """;
        List<PedidoResumen> pedidos = new ArrayList<>();
        try (Connection cn = conexiones.abrir(); PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                pedidos.add(new PedidoResumen(rs.getInt("id"), rs.getTimestamp("fecha").toLocalDateTime(),
                        rs.getString("nombre"), rs.getBigDecimal("total")));
            }
        }
        return pedidos;
    }

    @Override
    public PedidoGuardado abrirPedido(int id) throws SQLException {
        try (Connection cn = conexiones.abrir()) {
            return leerPedido(cn, id);
        }
    }

    private PedidoGuardado leerPedido(Connection cn, int id) throws SQLException {
        String sql = """
                SELECT l.*, p.cliente_id, d.cantidad, d.precio_unitario
                FROM pedido p JOIN detalle_pedido d ON d.pedido_id = p.id
                JOIN libro l ON l.id = d.libro_id
                WHERE p.id = ? ORDER BY l.id
                """;
        List<DetallePedido> detalles = new ArrayList<>();
        int clienteId = 0;
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    clienteId = rs.getInt("cliente_id");
                    detalles.add(new DetallePedido(mapearLibro(rs, rs.getBigDecimal("precio_unitario")),
                            rs.getInt("cantidad")));
                }
            }
        }
        if (detalles.isEmpty()) {
            throw new IllegalArgumentException("El pedido ya no está disponible.");
        }
        return new PedidoGuardado(id, new Pedido(clienteId, detalles));
    }

    @Override
    public void actualizarPedido(PedidoGuardado original, Pedido nuevo) throws SQLException {
        int id = original.id();
        try (Connection cn = conexiones.abrir()) {
            cn.setAutoCommit(false);
            try {
                bloquearPedido(cn, id);
                Pedido actual = leerPedido(cn, id).pedido();
                Map<Integer, DetallePedido> anteriores = porLibro(actual);
                verificarEdicion(original.pedido(), actual, anteriores);
                Map<Integer, DetallePedido> siguientes = porLibro(nuevo);
                TreeSet<Integer> libros = new TreeSet<>(anteriores.keySet());
                libros.addAll(siguientes.keySet());
                try (PreparedStatement ps = cn.prepareStatement("UPDATE pedido SET cliente_id = ? WHERE id = ?")) {
                    ps.setInt(1, nuevo.clienteId());
                    ps.setInt(2, id);
                    if (nuevo.clienteId() != actual.clienteId()) {
                        verificarFila(ps.executeUpdate());
                    }
                }
                try (PreparedStatement ps = cn.prepareStatement("DELETE FROM detalle_pedido WHERE pedido_id = ?")) {
                    ps.setInt(1, id);
                    if (ps.executeUpdate() != anteriores.size()) {
                        throw new SQLException("La cantidad de líneas eliminadas no coincide con el pedido.");
                    }
                }
                for (int libroId : libros) {
                    Libro libro = bloquearLibro(cn, libroId);
                    DetallePedido anterior = anteriores.get(libroId);
                    DetallePedido siguiente = siguientes.get(libroId);
                    int diferencia = unidades(siguiente) - unidades(anterior);
                    if (diferencia > 0 && !libro.disponible(diferencia)) {
                        throw new IllegalArgumentException("Disponibilidad insuficiente para " + libro.titulo() + ".");
                    }
                    if (diferencia != 0 && libro instanceof LibroFisico) {
                        try (PreparedStatement ps = cn.prepareStatement("UPDATE libro SET stock = stock - ? WHERE id = ?")) {
                            ps.setInt(1, diferencia);
                            ps.setInt(2, libroId);
                            verificarFila(ps.executeUpdate());
                        }
                    }
                    if (siguiente != null) {
                        BigDecimal precio = anterior == null ? libro.precio() : anterior.libro().precio();
                        if (precio.compareTo(siguiente.libro().precio()) != 0) {
                            throw new IllegalArgumentException("El precio cambió para " + libro.titulo()
                                    + ". Vuelve a cargar el pedido antes de guardar.");
                        }
                        insertarDetalle(cn, id, libroId, siguiente.cantidad(), precio);
                    }
                }
                cn.commit();
            } catch (SQLException | RuntimeException error) {
                try {
                    cn.rollback();
                } catch (SQLException falloRollback) {
                    error.addSuppressed(falloRollback);
                }
                throw error;
            }
        }
    }

    private void bloquearPedido(Connection cn, int id) throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement("SELECT id FROM pedido WHERE id = ? FOR UPDATE")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new IllegalArgumentException("El pedido ya no existe.");
                }
            }
        }
    }

    private static Map<Integer, DetallePedido> porLibro(Pedido pedido) {
        Map<Integer, DetallePedido> detalles = new HashMap<>();
        for (DetallePedido detalle : pedido.detalles()) {
            detalles.put(detalle.libro().id(), detalle);
        }
        return detalles;
    }

    private static int unidades(DetallePedido detalle) {
        return detalle == null ? 0 : detalle.cantidad();
    }

    private static void verificarEdicion(Pedido original, Pedido actual, Map<Integer, DetallePedido> detalles) {
        if (original.clienteId() == actual.clienteId() && original.detalles().size() == detalles.size()) {
            boolean coincide = original.detalles().stream().allMatch(anterior -> {
                DetallePedido linea = detalles.get(anterior.libro().id());
                return linea != null && linea.cantidad() == anterior.cantidad()
                        && linea.libro().precio().compareTo(anterior.libro().precio()) == 0;
            });
            if (coincide) {
                return;
            }
        }
        throw new IllegalArgumentException("Este pedido cambió. Vuelve a abrirlo para editar la versión actual.");
    }

    private Libro bloquearLibro(Connection cn, int id) throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement("SELECT * FROM libro WHERE id = ? FOR UPDATE")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapearLibro(rs);
                }
            }
        }
        throw new IllegalArgumentException("El libro #" + id + " ya no existe.");
    }

    @Override
    public List<Venta> historial() throws SQLException {
        String sql = """
                SELECT p.id, p.fecha, c.nombre, l.titulo, d.cantidad, d.precio_unitario
                FROM pedido p JOIN cliente c ON c.id = p.cliente_id
                JOIN detalle_pedido d ON d.pedido_id = p.id
                JOIN libro l ON l.id = d.libro_id
                ORDER BY p.id DESC, l.id
                """;
        List<Venta> ventas = new ArrayList<>();
        try (Connection cn = conexiones.abrir(); PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                ventas.add(new Venta(rs.getInt("id"), rs.getTimestamp("fecha").toLocalDateTime(),
                        rs.getString("nombre"), rs.getString("titulo"), rs.getInt("cantidad"),
                        rs.getBigDecimal("precio_unitario")));
            }
        }
        return ventas;
    }

    private Libro mapearLibro(ResultSet rs) throws SQLException {
        return mapearLibro(rs, rs.getBigDecimal("precio"));
    }

    private Libro mapearLibro(ResultSet rs, BigDecimal precio) throws SQLException {
        return switch (rs.getString("tipo")) {
            case "FISICO" -> new LibroFisico(rs.getInt("id"), rs.getInt("categoria_id"),
                    rs.getString("titulo"), precio, rs.getBoolean("activo"), rs.getInt("stock"));
            case "DIGITAL" -> new LibroDigital(rs.getInt("id"), rs.getInt("categoria_id"),
                    rs.getString("titulo"), precio, rs.getBoolean("activo"));
            default -> throw new SQLException("Tipo de libro inválido en la base de datos.");
        };
    }

    private void verificarFila(int filas) throws SQLException {
        if (filas != 1) {
            throw new SQLException("La operación esperaba modificar exactamente una fila.");
        }
    }
}
