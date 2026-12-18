package cl.librotech.model;

import java.math.BigDecimal;
import java.util.Objects;

public abstract class Libro implements Disponibilidad {
    private final int id;
    private final int categoriaId;
    private final String titulo;
    private final BigDecimal precio;
    private final boolean activo;

    protected Libro(int id, int categoriaId, String titulo, BigDecimal precio, boolean activo) {
        if (id < 0 || categoriaId <= 0 || titulo == null || titulo.isBlank() || titulo.strip().length() > 150) {
            throw new IllegalArgumentException("Revisa la categoría y el título (máximo 150 caracteres).");
        }
        Objects.requireNonNull(precio);
        if (precio.signum() <= 0 || precio.stripTrailingZeros().scale() > 0
                || precio.compareTo(new BigDecimal("999999999999")) > 0) {
            throw new IllegalArgumentException("Ingresa un precio entero positivo de hasta 12 dígitos.");
        }
        this.id = id;
        this.categoriaId = categoriaId;
        this.titulo = titulo.strip();
        this.precio = precio;
        this.activo = activo;
    }

    public int id() { return id; }
    public int categoriaId() { return categoriaId; }
    public String titulo() { return titulo; }
    public BigDecimal precio() { return precio; }
    public boolean activo() { return activo; }
    public abstract String tipo();

    public BigDecimal subtotal() {
        return subtotal(1);
    }

    public BigDecimal subtotal(int cantidad) {
        if (cantidad <= 0) {
            throw new IllegalArgumentException("La cantidad debe ser positiva.");
        }
        return precio.multiply(BigDecimal.valueOf(cantidad));
    }

    @Override
    public String toString() {
        return titulo + " (#" + id + ")";
    }
}
