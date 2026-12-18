package cl.librotech.model;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public record Pedido(int clienteId, List<DetallePedido> detalles) {
    public Pedido {
        detalles = List.copyOf(detalles);
        if (clienteId <= 0 || detalles.isEmpty()) {
            throw new IllegalArgumentException("Selecciona un cliente y agrega al menos un libro.");
        }
        Set<Integer> libros = new HashSet<>();
        for (DetallePedido detalle : detalles) {
            if (!libros.add(detalle.libro().id())) {
                throw new IllegalArgumentException("El pedido debe tener una sola línea por libro.");
            }
        }
    }

    public BigDecimal total() {
        BigDecimal total = BigDecimal.ZERO;
        for (DetallePedido detalle : detalles) {
            total = total.add(detalle.subtotal());
        }
        return total;
    }
}
