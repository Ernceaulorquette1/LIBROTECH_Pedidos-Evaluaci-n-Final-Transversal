package cl.librotech.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PedidoResumen(int id, LocalDateTime fecha, String cliente, BigDecimal total) {}
