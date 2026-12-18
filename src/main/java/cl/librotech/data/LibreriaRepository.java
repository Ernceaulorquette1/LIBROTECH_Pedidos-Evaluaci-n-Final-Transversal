package cl.librotech.data;

import cl.librotech.model.*;
import java.sql.SQLException;
import java.util.List;

public final class LibreriaRepository {
    private final LibreriaDAO dao;

    public LibreriaRepository(LibreriaDAO dao) {
        this.dao = dao;
    }

    public List<Libro> libros(String filtro) throws SQLException {
        return dao.listarLibros(filtro.strip());
    }

    public List<RegistroCatalogo> catalogo(String filtro) throws SQLException {
        return dao.listarCatalogo(filtro.strip());
    }

    public void registrarCliente(String nombre, String direccion) throws SQLException {
        String nombreLimpio = nombre.strip();
        String direccionLimpia = direccion.strip();
        if (nombreLimpio.isEmpty() || direccionLimpia.isEmpty()
                || nombreLimpio.length() > 120 || direccionLimpia.length() > 200) {
            throw new IllegalArgumentException("Ingresa un nombre y dirección válidos (máximo 120 y 200 caracteres).");
        }
        dao.insertarCliente(nombreLimpio, direccionLimpia);
    }

    public List<Opcion> categorias() throws SQLException { return dao.listarCategorias(); }
    public List<Opcion> clientes() throws SQLException { return dao.listarClientes(); }
    public List<PedidoResumen> pedidos() throws SQLException { return dao.pedidos(); }

    public PedidoGuardado abrirPedido(int id) throws SQLException { return dao.abrirPedido(id); }

    public void actualizarPedido(PedidoGuardado original, Pedido nuevo) throws SQLException {
        dao.actualizarPedido(original, nuevo);
    }

    public List<Venta> historial() throws SQLException { return dao.historial(); }

    public void guardar(Libro libro) throws SQLException {
        if (libro.id() == 0) {
            dao.insertar(libro);
        } else {
            dao.actualizar(libro);
        }
    }

    public void eliminar(int id) throws SQLException { dao.eliminar(id); }

    public int registrar(Pedido pedido) throws SQLException {
        return dao.registrarPedido(pedido);
    }
}
