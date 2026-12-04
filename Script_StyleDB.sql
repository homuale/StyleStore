-- ============================================================
-- StyleStore - Script de base de datos MySQL (Proyecto Final)
-- Normalmente NO es necesario ejecutarlo: Hibernate crea las tablas
-- (spring.jpa.hibernate.ddl-auto=update) y DataLoader carga los datos.
-- Sirve como evidencia del modelo y para crear la BD manualmente.
-- Los usuarios (admin/vendedores) los crea la aplicación al primer arranque
-- con la contraseña cifrada con BCrypt, por eso no se insertan aquí.
-- ============================================================
CREATE DATABASE IF NOT EXISTS stylestore CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE stylestore;

CREATE TABLE IF NOT EXISTS categorias (
  id          BIGINT NOT NULL AUTO_INCREMENT,
  nombre      VARCHAR(30)  NOT NULL,
  descripcion VARCHAR(150),
  PRIMARY KEY (id),
  UNIQUE KEY uk_categorias_nombre (nombre)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS usuarios (
  id         BIGINT NOT NULL AUTO_INCREMENT,
  nombre     VARCHAR(60)  NOT NULL,
  correo     VARCHAR(100) NOT NULL,
  contrasena VARCHAR(100) NOT NULL,            -- hash BCrypt
  rol        VARCHAR(20)  NOT NULL,            -- ADMINISTRADOR | VENDEDOR
  PRIMARY KEY (id),
  UNIQUE KEY uk_usuarios_correo (correo)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS productos (
  id           BIGINT NOT NULL AUTO_INCREMENT,
  nombre       VARCHAR(80)   NOT NULL,
  precio       DECIMAL(10,2) NOT NULL,
  stock        INT           NOT NULL,
  talla        VARCHAR(10)   NOT NULL,
  imagen       VARCHAR(100)  NOT NULL,
  categoria_id BIGINT        NOT NULL,
  PRIMARY KEY (id),
  CONSTRAINT fk_productos_categoria FOREIGN KEY (categoria_id) REFERENCES categorias (id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS ventas (
  id         BIGINT NOT NULL AUTO_INCREMENT,
  fecha      DATE          NOT NULL,
  total      DECIMAL(10,2) NOT NULL,
  usuario_id BIGINT        NOT NULL,
  PRIMARY KEY (id),
  CONSTRAINT fk_ventas_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios (id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS detalle_venta (
  id              BIGINT NOT NULL AUTO_INCREMENT,
  venta_id        BIGINT        NOT NULL,
  producto_id     BIGINT        NOT NULL,
  cantidad        INT           NOT NULL,
  precio_unitario DECIMAL(10,2) NOT NULL,
  subtotal        DECIMAL(10,2) NOT NULL,
  PRIMARY KEY (id),
  CONSTRAINT fk_detalle_venta  FOREIGN KEY (venta_id)    REFERENCES ventas (id),
  CONSTRAINT fk_detalle_producto FOREIGN KEY (producto_id) REFERENCES productos (id)
) ENGINE=InnoDB;

-- Consultas útiles para la demo / evidencias
-- SELECT id, nombre, correo, rol, LEFT(contrasena, 7) AS hash_inicio FROM usuarios;
-- SELECT p.nombre, c.nombre AS categoria, p.precio, p.stock FROM productos p JOIN categorias c ON c.id = p.categoria_id;
-- SELECT v.id, v.fecha, u.nombre AS vendedor, v.total FROM ventas v JOIN usuarios u ON u.id = v.usuario_id;
