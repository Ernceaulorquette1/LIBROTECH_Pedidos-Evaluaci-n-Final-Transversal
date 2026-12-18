package cl.librotech.model;

import java.math.BigDecimal;

public final class LibroDigital extends Libro {
    public LibroDigital(int id, int categoriaId, String titulo, BigDecimal precio, boolean activo) {
        super(id, categoriaId, titulo, precio, activo);
    }

    @Override
    public String tipo() { return "DIGITAL"; }

    @Override
    public boolean disponible(int cantidad) {
        return activo() && cantidad > 0;
    }
}
