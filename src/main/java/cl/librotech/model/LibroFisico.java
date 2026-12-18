package cl.librotech.model;

import java.math.BigDecimal;

public final class LibroFisico extends Libro {
    private final int stock;

    public LibroFisico(int id, int categoriaId, String titulo, BigDecimal precio, boolean activo, int stock) {
        super(id, categoriaId, titulo, precio, activo);
        if (stock < 0) {
            throw new IllegalArgumentException("El stock debe ser cero o mayor.");
        }
        this.stock = stock;
    }

    public int stock() { return stock; }

    @Override
    public String tipo() { return "FISICO"; }

    @Override
    public boolean disponible(int cantidad) {
        return activo() && cantidad > 0 && cantidad <= stock;
    }
}
