# LIBROTECH Online

Proyecto de práctica DSY1102 para Ernceau Lorquette y Wildeije Remy. Aplicación de escritorio JavaFX para administrar el catálogo de una librería y registrar ventas de libros físicos y digitales. La pauta oficial del EFT restringe el uso de IA. Este ejemplo sirve para estudiar la integración y practicar la defensa.

## Ejecutar en Windows con XAMPP e IntelliJ

1. Descomprime el ZIP. En XAMPP Control Panel inicia **MySQL** y **Apache**. MySQL suele usar el puerto **3306**.
2. Abre **http://localhost/phpmyadmin/**. Desde la página principal, pulsa **Import → Choose File**, selecciona `scripts/librotech_mysql.sql` y pulsa **Import** al final. Se crea la base **librotech_eft** y se agregan las categorías internas y un cliente de prueba. El script se puede volver a ejecutar sobre este esquema sin borrar datos.
3. En IntelliJ, abre la carpeta que contiene `pom.xml`. En **File → Project Structure → Project SDK**, selecciona **JDK 21**. Recarga Maven para descargar JavaFX y MySQL Connector/J.
4. Ejecuta la clase `cl.librotech.Launcher`. También puedes usar `mvn clean javafx:run` si Maven está disponible en tu terminal.
5. El proyecto usa `127.0.0.1:3306`, el usuario local `root` y contraseña vacía como valores de ejemplo. Si tu instalación difiere, en **Run → Edit Configurations → Launcher → Environment variables** configura las variables necesarias.

| Variable | Ejemplo |
|---|---|
| LIBROTECH_DB_URL | jdbc:mysql://127.0.0.1:3307/librotech_eft |
| LIBROTECH_DB_USUARIO | Usuario de tu servidor |
| LIBROTECH_DB_CLAVE | Contraseña de tu servidor |

Si la ventana informa un problema al iniciar, verifica el puerto, la base y las credenciales. Después pulsa **Recargar datos** en el catálogo.

## Demostración de CRUD y persistencia

0. **Registrar cliente.** En Catálogo, escribe nombre y dirección y pulsa Registrar cliente. Selecciónalo después en Pedidos.
1. **Crear.** En **Catálogo**, registra un libro físico, con precio `12000`, stock `5` y Activo marcado. Registra además un libro digital con precio `8000`.
2. **Consultar.** Busca por una parte del título. Limpia el campo y pulsa **Buscar** para ver todos los libros.
3. **Actualizar.** Selecciona el digital, pulsa **Editar seleccionado**, cambia su precio a `9000` y guarda.
4. **Registrar una venta.** En **Pedidos**, selecciona el cliente registrado. Agrega una unidad del físico y una del digital. Selecciona la línea del físico, cambia Cantidad a 2 y pulsa Modificar línea. Confirma el pedido. El total debe ser **$33.000** y el stock del físico debe quedar en **3**. El digital conserva stock nulo. Intenta agregar cuatro unidades del físico y verifica el aviso de disponibilidad.
5. **Consultar historial.** Abre **Historial** y comprueba que las dos líneas compartan el ID de pedido. Si cambias el precio del catálogo, el historial conserva el precio unitario registrado.
6. **Eliminar.** Crea un tercer libro de prueba sin ventas, selecciónalo y pulsa **Eliminar seleccionado**. Los libros con ventas se pueden desactivar para conservar la integridad del historial.
7. **Verificar almacenamiento.** Cierra y reabre el programa. En phpMyAdmin, abre `librotech_eft` y comprueba las tablas `libro`, `pedido` y `detalle_pedido`.

## Cómo está organizado

- `model` define la clase abstracta Libro, su interfaz de disponibilidad, los dos subtipos y el pedido con sus detalles.
- `main.fxml` tiene las vistas de catálogo, pedidos e historial. `MainController` valida y actualiza las tablas observables.
- `LibreriaRepository` centraliza las operaciones y depende de `LibreriaDAO`. `LibreriaJdbcDAO` usa consultas parametrizadas, mapea los resultados y valida las filas modificadas.
- `ConexionBD` centraliza las credenciales. JDBC libera los recursos al salir de los bloques try-with-resources.
- Para vender, el DAO bloquea los libros del pedido en orden de ID y vuelve a comprobar disponibilidad y precio. El registro del pedido y la actualización de stock se confirman juntos con commit. Si alguna línea falla, se revierte toda la operación.

El CRUD completo corresponde al catálogo. Los pedidos se registran y se consultan como operaciones de venta. El script proporciona el catálogo inicial de categorías y el cliente para la demostración.


## Cambios del catálogo

El formulario muestra una sola lista Categoría, con Físico y Digital. El formato se guarda en el campo tipo. La categoría temática histórica conserva su relación en la base y los libros nuevos reciben General. Los campos Nombre cliente y Dirección se completan en la tabla cuando se confirma un pedido. Si un libro lo compran varios clientes, se muestra una fila por cliente. La columna ID identifica el libro.

Importa el script actualizado también si tenías la versión anterior. Agrega dirección y permite registrar clientes por nombre y dirección sin exigir correo. Conserva las filas existentes. Los clientes antiguos que carezcan de dirección se muestran con un guion.

## Modificar un pedido confirmado

1. Abre **Pedidos**. La tabla superior muestra los pedidos guardados con ID, fecha, cliente y total. Si acabas de hacer un cambio desde otra ventana, pulsa **Actualizar pedidos**.
2. Selecciona un pedido en la tabla superior y pulsa **Modificar pedido**. También puedes abrirlo seleccionando una fila en **Historial → Modificar pedido**.
3. Selecciona una línea en la tabla inferior. Cambia la cantidad o elige otro libro y pulsa **Modificar línea**. También puedes agregar o quitar líneas, o seleccionar otro cliente.
4. Pulsa **Guardar cambios**. Conserva el ID y la fecha del pedido. Los libros que ya estaban en ese pedido conservan su precio unitario original. El stock físico sube o baja por la diferencia de unidades. Si falta stock, la operación completa se revierte.
5. En **Historial**, verifica el cambio. Cierra y vuelve a abrir la aplicación. En **Pedidos** debe aparecer el mismo ID con el total actualizado.

Ejemplo: si el pedido #1 tiene 2 unidades a $20.000, cambia la línea a 1 unidad. El total debe quedar en $20.000 y una unidad física debe volver al stock.

Esta actualización usa el mismo esquema que LIBROTECH_Actualizado. Si esa versión ya funciona con tu base, abre el nuevo proyecto con la misma configuración JDBC. Para una instalación nueva importa `scripts/librotech_mysql.sql`.
