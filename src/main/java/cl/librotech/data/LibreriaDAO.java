package cl.librotech.data;

import cl.librotech.model.*;
import java.sql.SQLException;
import java.util.List;

public interface LibreriaDAO {
    List<Libro> listarLibros(String filtro) throws SQLException;
    List<Opcion> listarCategorias() throws SQLException;
    List<RegistroCatalogo> listarCatalogo(String filtro) throws SQLException;
    void insertarCliente(String nombre, String direccion) throws SQLException;
    List<Opcion> listarClientes() throws SQLException;
    void insertar(Libro libro) throws SQLException;
    void actualizar(Libro libro) throws SQLException;
    void eliminar(int id) throws SQLException;
    int registrarPedido(Pedido pedido) throws SQLException;
    List<PedidoResumen> pedidos() throws SQLException;
    PedidoGuardado abrirPedido(int id) throws SQLException;
    void actualizarPedido(PedidoGuardado original, Pedido nuevo) throws SQLException;
    List<Venta> historial() throws SQLException;
}
