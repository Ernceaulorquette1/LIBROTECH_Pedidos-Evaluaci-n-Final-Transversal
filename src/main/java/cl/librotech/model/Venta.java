package cl.librotech.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record Venta(int pedidoId, LocalDateTime fecha, String cliente, String libro,
                    int cantidad, BigDecimal precioUnitario) {
    public BigDecimal subtotal() {
        return precioUnitario.multiply(BigDecimal.valueOf(cantidad));
    }
}
