# Modelo entidad relación de LIBROTECH

```mermaid
erDiagram
    CATEGORIA ||--o{ LIBRO : clasifica
    CLIENTE ||--o{ PEDIDO : realiza
    PEDIDO ||--|{ DETALLE_PEDIDO : contiene
    LIBRO ||--o{ DETALLE_PEDIDO : identifica
    CATEGORIA {
        int id PK
        varchar nombre UK
    }
    CLIENTE {
        int id PK
        varchar nombre
        varchar correo UK
        varchar direccion
    }
    LIBRO {
        int id PK
        int categoria_id FK
        varchar titulo
        varchar tipo
        decimal precio
        boolean activo
        int stock
    }
    PEDIDO {
        int id PK
        int cliente_id FK
        timestamp fecha
    }
    DETALLE_PEDIDO {
        int pedido_id PK,FK
        int libro_id PK,FK
        int cantidad
        decimal precio_unitario
    }
```

Cada tabla guarda los atributos que dependen de su clave. La categoría y el cliente se referencian por su ID. En el detalle, la cantidad y el precio aplicado dependen de la combinación de pedido y libro. El precio aplicado representa la venta concreta, mientras que el precio de LIBRO representa el catálogo vigente. El total se calcula sumando los subtotales. La aplicación impide confirmar pedidos sin detalles y guarda ambos en una misma transacción. El stock admite NULL para libros digitales.
