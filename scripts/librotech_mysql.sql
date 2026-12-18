CREATE DATABASE IF NOT EXISTS librotech_eft CHARACTER SET utf8mb4;
USE librotech_eft;

CREATE TABLE IF NOT EXISTS categoria (
    id INT PRIMARY KEY AUTO_INCREMENT,
    nombre VARCHAR(80) NOT NULL UNIQUE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS cliente (
    id INT PRIMARY KEY AUTO_INCREMENT,
    nombre VARCHAR(120) NOT NULL,
    correo VARCHAR(150) NOT NULL UNIQUE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS libro (
    id INT PRIMARY KEY AUTO_INCREMENT,
    categoria_id INT NOT NULL,
    titulo VARCHAR(150) NOT NULL,
    tipo VARCHAR(7) NOT NULL,
    precio DECIMAL(12,0) NOT NULL CHECK (precio > 0),
    activo BOOLEAN NOT NULL,
    stock INT,
    CHECK ((tipo = 'FISICO' AND stock IS NOT NULL AND stock >= 0)
           OR (tipo = 'DIGITAL' AND stock IS NULL)),
    FOREIGN KEY (categoria_id) REFERENCES categoria(id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS pedido (
    id INT PRIMARY KEY AUTO_INCREMENT,
    cliente_id INT NOT NULL,
    fecha TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (cliente_id) REFERENCES cliente(id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS detalle_pedido (
    pedido_id INT NOT NULL,
    libro_id INT NOT NULL,
    cantidad INT NOT NULL CHECK (cantidad > 0),
    precio_unitario DECIMAL(12,0) NOT NULL CHECK (precio_unitario > 0),
    PRIMARY KEY (pedido_id, libro_id),
    FOREIGN KEY (pedido_id) REFERENCES pedido(id),
    FOREIGN KEY (libro_id) REFERENCES libro(id)
) ENGINE=InnoDB;

INSERT INTO categoria (nombre) VALUES ('Ficción'), ('Tecnología'), ('Educación'), ('General')
ON DUPLICATE KEY UPDATE nombre = VALUES(nombre);
INSERT INTO cliente (nombre, correo) VALUES ('Cliente de prueba', 'demo@example.com')
ON DUPLICATE KEY UPDATE correo = VALUES(correo);

-- Actualización compatible con instalaciones anteriores.
SET @ddl = IF(EXISTS (
    SELECT 1 FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'cliente' AND column_name = 'direccion'
), 'SELECT 1', 'ALTER TABLE cliente ADD COLUMN direccion VARCHAR(200) NULL');
PREPARE migracion FROM @ddl;
EXECUTE migracion;
DEALLOCATE PREPARE migracion;
ALTER TABLE cliente MODIFY correo VARCHAR(150) NULL;
