# LIBROTECH Online

Aplicación de escritorio en **JavaFX** para administrar el catálogo, los pedidos y el historial de ventas de una librería que vende libros **físicos** y **digitales**. Los datos se guardan en una base de datos **MySQL**.

| | |
|---|---|
| **Asignatura** | DSY1102 Programación Orientada a Objetos |
| **Evaluación** | Evaluación Final Transversal (EFT), encargo con defensa |
| **Institución** | DUOC UC, Escuela de Informática y Telecomunicaciones |
| **Integrantes** | Ernceau Lorquette · Wildeije Remy |

![Catálogo de LIBROTECH](docs/evidencias/catalogo.png)

---

## Contenido

1. [Caso de negocio](#caso-de-negocio)
2. [Tecnologías](#tecnologías)
3. [Instalación y ejecución](#instalación-y-ejecución)
4. [Estructura del proyecto](#estructura-del-proyecto)
5. [EA1: Modelo orientado a objetos](#ea1-modelo-orientado-a-objetos)
6. [EA2: Interfaz gráfica, MVC y DAO/Repository](#ea2-interfaz-gráfica-mvc-y-daorepository)
7. [EA3: Base de datos e integración](#ea3-base-de-datos-e-integración)
8. [Guía de demostración](#guía-de-demostración)
9. [Evidencias](#evidencias)
10. [Presentación y control de versiones](#presentación-y-control-de-versiones)

---

## Caso de negocio

LIBROTECH es una librería que vende dos formatos de libro con reglas distintas:

- **Libro físico:** tiene stock. Solo se puede vender si está activo y hay unidades suficientes, y al vender se descuenta el stock.
- **Libro digital:** no tiene stock. Se puede vender siempre que esté activo.

El sistema permite:

- **Catálogo:** registrar, buscar, editar y eliminar libros (CRUD completo), y registrar clientes con nombre y dirección.
- **Pedidos:** armar un pedido con varias líneas, confirmarlo y, después, reabrirlo y modificarlo.
- **Historial:** consultar cada venta con su fecha, su cliente y el precio unitario con que se vendió. Ese precio se conserva aunque después cambie el precio del catálogo.

## Tecnologías

| Componente | Versión |
|---|---|
| Java (JDK) | 21 |
| JavaFX (controls + fxml) | 21.0.5 |
| Diseño de vistas | Scene Builder (FXML) |
| Gestión del proyecto | Maven (`pom.xml`) |
| Base de datos | MySQL 8 (XAMPP) |
| Conector JDBC | `com.mysql:mysql-connector-j` 8.4.0 |
| IDE | IntelliJ IDEA |
| Control de versiones | Git + GitHub |

## Instalación y ejecución

### Requisitos

- JDK 21
- XAMPP con MySQL (puerto 3306 por defecto)
- IntelliJ IDEA (o Maven en la terminal)

### Pasos

1. **Iniciar MySQL.** En XAMPP Control Panel, inicia **MySQL** y **Apache**.
2. **Crear la base de datos.** Abre <http://localhost/phpmyadmin/> y ve a **Import → Choose File**. Selecciona `scripts/librotech_mysql.sql` y pulsa **Import**. Se crea la base `librotech_eft` con las categorías iniciales y un cliente de prueba. El script se puede volver a ejecutar sin borrar datos.
3. **Abrir el proyecto.** En IntelliJ, abre la carpeta que contiene `pom.xml`. Selecciona **JDK 21** en **File → Project Structure → Project SDK** y recarga Maven para descargar JavaFX y el conector de MySQL.
4. **Ejecutar.** Corre la clase `cl.librotech.Launcher`, o usa en la terminal:

   ```bash
   mvn clean javafx:run
   ```

### Configuración de la conexión

`ConexionBD` usa por defecto `jdbc:mysql://127.0.0.1:3306/librotech_eft`, el usuario `root` y una contraseña vacía (la configuración inicial de XAMPP). Si tu instalación es distinta, define estas variables de entorno en **Run → Edit Configurations → Launcher → Environment variables**:

| Variable | Ejemplo |
|---|---|
| `LIBROTECH_DB_URL` | `jdbc:mysql://127.0.0.1:3307/librotech_eft` |
| `LIBROTECH_DB_USUARIO` | Usuario de tu servidor |
| `LIBROTECH_DB_CLAVE` | Contraseña de tu servidor |

Las credenciales no están escritas en el código.

Si la ventana muestra un error al iniciar, revisa el puerto, el nombre de la base y las credenciales. Después pulsa **Recargar datos** en el catálogo.

## Estructura del proyecto

```text
LIBROTECH_Pedidos/
├── pom.xml
├── scripts/
│   ├── librotech_mysql.sql        # Script de creación de la base de datos
│   └── MER.md                     # Modelo entidad-relación (Mermaid)
├── presentacion/
│   └── LIBROTECH Presentacion EFT.pptx
├── docs/evidencias/               # Capturas de la aplicación funcionando
└── src/main/
    ├── java/cl/librotech/
    │   ├── Launcher.java          # Punto de entrada
    │   ├── LibrotechApp.java      # Ciclo de vida JavaFX e inyección de dependencias
    │   ├── model/                 # Modelo orientado a objetos
    │   │   ├── Disponibilidad.java      (interface)
    │   │   ├── Libro.java               (abstract)
    │   │   ├── LibroFisico.java
    │   │   ├── LibroDigital.java
    │   │   ├── Pedido.java · DetallePedido.java · PedidoGuardado.java
    │   │   └── Venta.java · PedidoResumen.java · RegistroCatalogo.java · Opcion.java
    │   ├── data/                  # Persistencia
    │   │   ├── LibreriaDAO.java         (interface: contrato)
    │   │   ├── LibreriaJdbcDAO.java     (implementación JDBC)
    │   │   ├── LibreriaRepository.java  (centraliza las operaciones)
    │   │   └── ConexionBD.java          (parámetros de conexión)
    │   └── ui/
    │       └── MainController.java      # Controlador de la vista
    └── resources/cl/librotech/
        └── main.fxml                    # Vista diseñada en Scene Builder
```

## EA1: Modelo orientado a objetos

```mermaid
classDiagram
    class Disponibilidad {
        <<interface>>
        +disponible(int cantidad) boolean
    }
    class Libro {
        <<abstract>>
        -int id
        -int categoriaId
        -String titulo
        -BigDecimal precio
        -boolean activo
        +tipo()* String
        +subtotal() BigDecimal
        +subtotal(int cantidad) BigDecimal
    }
    class LibroFisico {
        -int stock
        +disponible(int cantidad) boolean
        +tipo() String
    }
    class LibroDigital {
        +disponible(int cantidad) boolean
        +tipo() String
    }
    class Pedido {
        +int clienteId
        +List~DetallePedido~ detalles
        +total() BigDecimal
    }
    class DetallePedido {
        +Libro libro
        +int cantidad
        +subtotal() BigDecimal
    }
    Disponibilidad <|.. Libro
    Libro <|-- LibroFisico
    Libro <|-- LibroDigital
    Pedido "1" *-- "1..*" DetallePedido
    DetallePedido --> Libro
```

| Concepto | Dónde se aplica |
|---|---|
| **Encapsulamiento** | Los atributos de `Libro` son `private final` y se leen con métodos de acceso. El constructor rechaza títulos vacíos o de más de 150 caracteres, y precios que no sean enteros positivos. |
| **Herencia y clase abstracta** | `Libro` es abstracta y define `tipo()` como método abstracto. `LibroFisico` agrega `stock`, y `LibroDigital` no lo tiene. |
| **Interfaz** | `Disponibilidad` define `disponible(int cantidad)` y `Libro` la implementa. |
| **Polimorfismo** | `LibroFisico.disponible()` exige que el libro esté activo y que haya stock suficiente. `LibroDigital.disponible()` solo exige que esté activo. El controlador trata ambos como `Libro`. |
| **Sobrecarga** | `Libro.subtotal()` y `Libro.subtotal(int cantidad)`. |
| **Colaboración** | `Pedido` contiene una `List<DetallePedido>`, y cada detalle referencia un `Libro`. |
| **Colecciones** | `List` guarda las líneas del pedido y un `Set<Integer>` impide repetir el mismo libro en un pedido. En la vista, las tablas usan `ObservableList`. |
| **Excepciones** | El modelo lanza `IllegalArgumentException` cuando recibe datos inválidos. El controlador captura `NumberFormatException`, `IllegalArgumentException` y `SQLException`, y muestra un mensaje claro al usuario. |

## EA2: Interfaz gráfica, MVC y DAO/Repository

```mermaid
flowchart LR
    V[main.fxml<br/>Vista] --> C[MainController<br/>Controlador]
    C --> R[LibreriaRepository]
    R --> D[[LibreriaDAO<br/>interface]]
    D -.implementa.- J[LibreriaJdbcDAO]
    J --> X[ConexionBD]
    X --> DB[(MySQL<br/>librotech_eft)]
```

- **Vista (`main.fxml`):** está diseñada en Scene Builder con un `BorderPane` y un `TabPane` de tres pestañas: Catálogo, Pedidos e Historial. Cada componente tiene un `fx:id`, y los botones llaman a métodos del controlador con `onAction` (`#buscar`, `#guardar`, `#confirmar`…).
- **Controlador (`MainController`):** cada `fx:id` es un atributo `@FXML`. `initialize()` crea las columnas de las tablas y carga los datos. El controlador valida los formularios y **solo se comunica con `LibreriaRepository`**: no contiene SQL.
- **DAO/Repository:** `LibreriaDAO` define el contrato, `LibreriaJdbcDAO` lo implementa con JDBC y `LibreriaRepository` centraliza las operaciones. Las dependencias se inyectan al iniciar la aplicación:

  ```java
  new LibreriaRepository(new LibreriaJdbcDAO(new ConexionBD()))
  ```

- **Componentes tabulares:** `TableView` muestra el catálogo, el carrito del pedido, los pedidos guardados y el historial.

## EA3: Base de datos e integración

### Modelo entidad-relación

La base `librotech_eft` tiene cinco tablas normalizadas. El diagrama completo está en [`scripts/MER.md`](scripts/MER.md).

```mermaid
erDiagram
    CATEGORIA ||--o{ LIBRO : clasifica
    CLIENTE ||--o{ PEDIDO : realiza
    PEDIDO ||--|{ DETALLE_PEDIDO : contiene
    LIBRO ||--o{ DETALLE_PEDIDO : identifica
```

| Tabla | Clave | Detalle |
|---|---|---|
| `categoria` | `id` | `nombre` único |
| `cliente` | `id` | `nombre`, `correo`, `direccion` |
| `libro` | `id`, FK `categoria_id` | Un `CHECK` exige que un libro físico tenga `stock ≥ 0` y que uno digital tenga `stock NULL` |
| `pedido` | `id`, FK `cliente_id` | `fecha` automática |
| `detalle_pedido` | PK compuesta (`pedido_id`, `libro_id`) | Guarda `cantidad` y el `precio_unitario` de la venta |

El total del pedido no se guarda en la base: se calcula sumando los subtotales.

### Conectividad y seguridad

- **Biblioteca:** `mysql-connector-j` 8.4.0, declarada en `pom.xml`.
- **Conexión centralizada:** `ConexionBD` lee la URL, el usuario y la clave desde variables de entorno.
- **SQL parametrizado:** todas las consultas usan `PreparedStatement` con `?`. Ningún valor se concatena en el SQL.
- **Recursos:** `try-with-resources` cierra la conexión, la sentencia y el `ResultSet`.
- **Verificación:** `verificarFila()` confirma que cada `INSERT`, `UPDATE` o `DELETE` afectó una fila.

### Flujo integrado: confirmar un pedido

1. El usuario pulsa **Confirmar pedido** en la vista.
2. `MainController.confirmar()` arma un `Pedido` y llama a `LibreriaRepository.registrar()`.
3. `LibreriaJdbcDAO.registrarPedido()` abre una transacción con `setAutoCommit(false)`.
4. El DAO bloquea cada libro con `SELECT … FOR UPDATE`, en orden de ID, y vuelve a comprobar la disponibilidad y el precio.
5. Inserta el `pedido` y sus `detalle_pedido`, y descuenta el `stock` de los libros físicos.
6. Si todo sale bien, ejecuta `commit()`. Si una línea falla, `rollback()` revierte toda la operación.
7. El controlador recarga las `ObservableList` y las tablas muestran el cambio.

## Guía de demostración

1. **Registrar cliente.** En Catálogo, escribe un nombre y una dirección y pulsa **Registrar cliente**.
2. **Crear.** Registra un libro físico con precio `12000`, stock `5` y Activo marcado, y un libro digital con precio `8000`.
3. **Consultar.** Busca por una parte del título. Limpia el campo y pulsa **Buscar** para ver todos los libros.
4. **Actualizar.** Selecciona el libro digital, pulsa **Editar seleccionado**, cambia el precio a `9000` y guarda.
5. **Vender.** En **Pedidos**, selecciona el cliente y agrega una unidad de cada libro. Cambia la línea del físico a 2 unidades con **Modificar línea** y confirma el pedido. El total debe ser **$33.000** y el stock del físico debe quedar en **3**. Si intentas agregar 4 unidades del físico, la aplicación avisa que no hay stock suficiente.
6. **Historial.** En **Historial**, las dos líneas comparten el mismo número de pedido y conservan su precio unitario.
7. **Modificar un pedido.** Selecciona un pedido guardado y pulsa **Modificar pedido**. Cambia una línea y pulsa **Guardar cambios**. El pedido conserva su ID y su fecha, y el stock se ajusta según la diferencia de unidades. Si falta stock, se revierte toda la operación.
8. **Eliminar.** Crea un libro de prueba sin ventas y pulsa **Eliminar seleccionado**, que pide confirmación. Un libro con ventas no se puede eliminar, porque la clave foránea protege el historial. Lo que se hace es desactivarlo.
9. **Persistencia.** Cierra y vuelve a abrir la aplicación. En phpMyAdmin, revisa las tablas `libro`, `pedido` y `detalle_pedido`.

## Evidencias

| Catálogo | Pedidos |
|---|---|
| ![Catálogo](docs/evidencias/catalogo.png) | ![Pedidos](docs/evidencias/pedidos.png) |
| **Historial** | **Vista en Scene Builder** |
| ![Historial](docs/evidencias/historial.png) | ![Scene Builder](docs/evidencias/scenebuilder.png) |
| **Base de datos en phpMyAdmin** | **MySQL en XAMPP** |
| ![phpMyAdmin](docs/evidencias/phpmyadmin.png) | ![XAMPP](docs/evidencias/xampp.png) |

![Aplicación ejecutándose desde IntelliJ](docs/evidencias/intellij.png)

El documento completo con las evidencias está en [`EVIDENCIA.docx`](EVIDENCIA.docx).

## Presentación y control de versiones

- **Presentación de la defensa:** [`presentacion/LIBROTECH Presentacion EFT.pptx`](presentacion/LIBROTECH%20Presentacion%20EFT.pptx). Cubre EA1, EA2 y EA3.
- **Repositorio:** <https://github.com/Ernceaulorquette1/LIBROTECH_Pedidos-Evaluaci-n-Final-Transversal>
