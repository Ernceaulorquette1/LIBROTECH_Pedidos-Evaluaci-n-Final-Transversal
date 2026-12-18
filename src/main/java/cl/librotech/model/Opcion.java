package cl.librotech.model;

public record Opcion(int id, String nombre) {
    @Override
    public String toString() {
        return nombre;
    }
}
