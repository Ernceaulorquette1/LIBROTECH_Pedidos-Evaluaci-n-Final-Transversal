package cl.librotech.model;

import java.math.BigDecimal;
import java.util.Objects;

public record DetallePedido(Libro libro, int cantidad) {
    public DetallePedido {
        Objects.requireNonNull(libro);
        if (libro.id() <= 0 || cantidad <= 0) {
            throw new IllegalArgumentException("Selecciona un libro registrado y una cantidad positiva.");
        }
    }

    public BigDecimal subtotal() {
        return cantidad == 1 ? libro.subtotal() : libro.subtotal(cantidad);
    }
}
