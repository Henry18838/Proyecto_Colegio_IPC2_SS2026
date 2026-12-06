-- =====================================================================
-- Sistema de Gestión Escolar - Proyecto 2 IPC2
-- =====================================================================

CREATE DATABASE IF NOT EXISTS colegio_db
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE colegio_db;

CREATE USER IF NOT EXISTS 'colegio'@'localhost' IDENTIFIED BY 'colegio123';
GRANT ALL PRIVILEGES ON colegio_db.* TO 'colegio'@'localhost';
FLUSH PRIVILEGES;

-- ---------------------------------------------------------------------
-- Limpieza (orden inverso a las dependencias)
-- ---------------------------------------------------------------------
SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS multas;
DROP TABLE IF EXISTS prestamos;
DROP TABLE IF EXISTS libros;
DROP TABLE IF EXISTS notas;
DROP TABLE IF EXISTS actividades_zona;
DROP TABLE IF EXISTS asistencia;
DROP TABLE IF EXISTS solvencias;
DROP TABLE IF EXISTS comprobantes;
DROP TABLE IF EXISTS pagos;
DROP TABLE IF EXISTS inscripciones;
DROP TABLE IF EXISTS encargados;
DROP TABLE IF EXISTS estudiantes;
DROP TABLE IF EXISTS actividades_colegio;
DROP TABLE IF EXISTS asignaciones;
DROP TABLE IF EXISTS curriculo;
DROP TABLE IF EXISTS cursos;
DROP TABLE IF EXISTS secciones;
DROP TABLE IF EXISTS grados;
DROP TABLE IF EXISTS plantilla_grados;
DROP TABLE IF EXISTS carreras;
DROP TABLE IF EXISTS niveles;
DROP TABLE IF EXISTS anios_lectivos;
DROP TABLE IF EXISTS empleados;
DROP TABLE IF EXISTS password_reset_tokens;
DROP TABLE IF EXISTS usuarios;
DROP TABLE IF EXISTS configuracion;
SET FOREIGN_KEY_CHECKS = 1;

-- ---------------------------------------------------------------------
-- Módulo A/B: usuarios y configuración
-- ---------------------------------------------------------------------
CREATE TABLE usuarios (
  id            BIGINT AUTO_INCREMENT PRIMARY KEY,
  username      VARCHAR(50)  NOT NULL UNIQUE,
  email         VARCHAR(120) NOT NULL UNIQUE,
  password_hash VARCHAR(100) NOT NULL,
  nombre        VARCHAR(120) NOT NULL,
  rol           ENUM('SUPER_ADMIN','ADMIN','SECRETARIA','MAESTRO','BIBLIOTECARIO','ESTUDIANTE','PERSONAL') NOT NULL,
  activo        BOOLEAN      NOT NULL DEFAULT TRUE,
  created_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  INDEX idx_usuarios_rol (rol),
  INDEX idx_usuarios_activo (activo)
) ENGINE=InnoDB;

CREATE TABLE password_reset_tokens (
  id         BIGINT AUTO_INCREMENT PRIMARY KEY,
  usuario_id BIGINT       NOT NULL,
  token_hash CHAR(64)     NOT NULL UNIQUE,
  expira_en  DATETIME     NOT NULL,
  usado      BOOLEAN      NOT NULL DEFAULT FALSE,
  created_at TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_prt_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios(id)
) ENGINE=InnoDB;

CREATE TABLE configuracion (
  clave       VARCHAR(60)  PRIMARY KEY,
  valor       VARCHAR(255) NOT NULL,
  descripcion VARCHAR(200) NULL
) ENGINE=InnoDB;

INSERT INTO configuracion (clave, valor, descripcion) VALUES
  ('tarifa_multa_diaria', '5.00', 'Multa por día de retraso en la biblioteca (Q)'),
  ('dias_prestamo', '7', 'Días de préstamo por defecto de un libro');

CREATE TABLE empleados (
  id                 BIGINT AUTO_INCREMENT PRIMARY KEY,
  usuario_id         BIGINT NULL UNIQUE,
  nombres            VARCHAR(80)  NOT NULL,
  apellidos          VARCHAR(80)  NOT NULL,
  documento          VARCHAR(20)  NULL UNIQUE,
  telefono           VARCHAR(20)  NULL,
  direccion          VARCHAR(200) NULL,
  email              VARCHAR(120) NULL,
  puesto             ENUM('MAESTRO','LIMPIEZA','BIBLIOTECA','MANTENIMIENTO','ADMINISTRATIVO') NOT NULL,
  fecha_contratacion DATE         NOT NULL,
  salario            DECIMAL(10,2) NOT NULL CHECK (salario >= 0),
  activo             BOOLEAN      NOT NULL DEFAULT TRUE,
  CONSTRAINT fk_empleado_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios(id),
  INDEX idx_empleados_puesto (puesto)
) ENGINE=InnoDB;

CREATE TABLE anios_lectivos (
  id           BIGINT AUTO_INCREMENT PRIMARY KEY,
  nombre       VARCHAR(40) NOT NULL UNIQUE,
  fecha_inicio DATE        NOT NULL,
  fecha_fin    DATE        NOT NULL,
  activo       BOOLEAN     NOT NULL DEFAULT FALSE,
  cerrado      BOOLEAN     NOT NULL DEFAULT FALSE
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- Módulo C: estructura académica
-- ---------------------------------------------------------------------
CREATE TABLE niveles (
  id     INT AUTO_INCREMENT PRIMARY KEY,
  nombre VARCHAR(30) NOT NULL UNIQUE,
  orden  INT NOT NULL
) ENGINE=InnoDB;

INSERT INTO niveles (nombre, orden) VALUES
  ('Pre-primaria', 1), ('Primaria', 2), ('Básico', 3), ('Diversificado', 4);

CREATE TABLE carreras (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  nombre      VARCHAR(100) NOT NULL UNIQUE,
  descripcion VARCHAR(300) NULL,
  activa      BOOLEAN NOT NULL DEFAULT TRUE
) ENGINE=InnoDB;

-- Plantilla de grados por defecto (configuración global, CU-08)
CREATE TABLE plantilla_grados (
  id            BIGINT AUTO_INCREMENT PRIMARY KEY,
  nivel_id      INT         NOT NULL,
  nombre        VARCHAR(60) NOT NULL,
  num_secciones INT         NOT NULL DEFAULT 1,
  cupo_default  INT         NOT NULL DEFAULT 30,
  activo        BOOLEAN     NOT NULL DEFAULT TRUE,
  UNIQUE KEY uq_plantilla (nivel_id, nombre),
  CONSTRAINT fk_plantilla_nivel FOREIGN KEY (nivel_id) REFERENCES niveles(id)
) ENGINE=InnoDB;

-- Grados de un año lectivo (se pueden generar desde la plantilla)
CREATE TABLE grados (
  id               BIGINT AUTO_INCREMENT PRIMARY KEY,
  anio_lectivo_id  BIGINT      NOT NULL,
  nivel_id         INT         NOT NULL,
  carrera_id       BIGINT      NULL,
  nombre           VARCHAR(60) NOT NULL,
  cuota_inscripcion DECIMAL(10,2) NOT NULL DEFAULT 0,
  cuota_mensual     DECIMAL(10,2) NOT NULL DEFAULT 0,
  activo           BOOLEAN     NOT NULL DEFAULT TRUE,
  UNIQUE KEY uq_grado (anio_lectivo_id, nivel_id, nombre, carrera_id),
  CONSTRAINT fk_grado_anio    FOREIGN KEY (anio_lectivo_id) REFERENCES anios_lectivos(id),
  CONSTRAINT fk_grado_nivel   FOREIGN KEY (nivel_id)        REFERENCES niveles(id),
  CONSTRAINT fk_grado_carrera FOREIGN KEY (carrera_id)      REFERENCES carreras(id)
) ENGINE=InnoDB;

CREATE TABLE secciones (
  id           BIGINT AUTO_INCREMENT PRIMARY KEY,
  grado_id     BIGINT      NOT NULL,
  nombre       VARCHAR(20) NOT NULL,
  cupo_maximo  INT         NOT NULL DEFAULT 30,
  activa       BOOLEAN     NOT NULL DEFAULT TRUE,
  UNIQUE KEY uq_seccion (grado_id, nombre),
  CONSTRAINT fk_seccion_grado FOREIGN KEY (grado_id) REFERENCES grados(id)
) ENGINE=InnoDB;

CREATE TABLE cursos (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  codigo      VARCHAR(20)  NOT NULL UNIQUE,
  nombre      VARCHAR(100) NOT NULL,
  descripcion VARCHAR(300) NULL,
  activo      BOOLEAN NOT NULL DEFAULT TRUE
) ENGINE=InnoDB;

-- Currículo: define los cursos que imparte cada grado (obligatorio por grado)
CREATE TABLE curriculo (
  id       BIGINT AUTO_INCREMENT PRIMARY KEY,
  grado_id BIGINT NOT NULL,
  curso_id BIGINT NOT NULL,
  UNIQUE KEY uq_curriculo (grado_id, curso_id),
  CONSTRAINT fk_curriculo_grado FOREIGN KEY (grado_id) REFERENCES grados(id),
  CONSTRAINT fk_curriculo_curso FOREIGN KEY (curso_id) REFERENCES cursos(id)
) ENGINE=InnoDB;

-- Maestro asignado a un curso de una sección
CREATE TABLE asignaciones (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  seccion_id  BIGINT NOT NULL,
  curso_id    BIGINT NOT NULL,
  empleado_id BIGINT NOT NULL,
  UNIQUE KEY uq_asignacion (seccion_id, curso_id),
  CONSTRAINT fk_asig_seccion  FOREIGN KEY (seccion_id)  REFERENCES secciones(id),
  CONSTRAINT fk_asig_curso    FOREIGN KEY (curso_id)    REFERENCES cursos(id),
  CONSTRAINT fk_asig_empleado FOREIGN KEY (empleado_id) REFERENCES empleados(id)
) ENGINE=InnoDB;

CREATE TABLE actividades_colegio (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  nombre      VARCHAR(100) NOT NULL,
  descripcion VARCHAR(300) NULL,
  costo       DECIMAL(10,2) NOT NULL CHECK (costo > 0),
  fecha       DATE NULL,
  activa      BOOLEAN NOT NULL DEFAULT TRUE
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- Módulo D: estudiantes e inscripción
-- ---------------------------------------------------------------------
CREATE TABLE estudiantes (
  id               BIGINT AUTO_INCREMENT PRIMARY KEY,
  usuario_id       BIGINT NULL UNIQUE,
  codigo           VARCHAR(20)  NOT NULL UNIQUE,
  nombres          VARCHAR(80)  NOT NULL,
  apellidos        VARCHAR(80)  NOT NULL,
  documento        VARCHAR(20)  NULL UNIQUE,
  fecha_nacimiento DATE         NOT NULL,
  genero           ENUM('M','F') NOT NULL,
  direccion        VARCHAR(200) NULL,
  telefono         VARCHAR(20)  NULL,
  email            VARCHAR(120) NULL,
  tipo_sangre      VARCHAR(5)   NULL,
  alergias         VARCHAR(200) NULL,
  condiciones_medicas VARCHAR(300) NULL,
  contacto_emergencia VARCHAR(120) NULL,
  telefono_emergencia VARCHAR(20)  NULL,
  estado           ENUM('ACTIVO','INACTIVO','GRADUADO') NOT NULL DEFAULT 'ACTIVO',
  CONSTRAINT fk_estudiante_usuario FOREIGN KEY (usuario_id) REFERENCES usuarios(id),
  INDEX idx_estudiantes_estado (estado)
) ENGINE=InnoDB;

CREATE TABLE encargados (
  id            BIGINT AUTO_INCREMENT PRIMARY KEY,
  estudiante_id BIGINT       NOT NULL,
  nombre        VARCHAR(120) NOT NULL,
  parentesco    VARCHAR(40)  NOT NULL,
  telefono      VARCHAR(20)  NOT NULL,
  email         VARCHAR(120) NULL,
  direccion     VARCHAR(200) NULL,
  principal     BOOLEAN      NOT NULL DEFAULT FALSE,
  CONSTRAINT fk_encargado_estudiante FOREIGN KEY (estudiante_id) REFERENCES estudiantes(id)
) ENGINE=InnoDB;

CREATE TABLE inscripciones (
  id              BIGINT AUTO_INCREMENT PRIMARY KEY,
  estudiante_id   BIGINT   NOT NULL,
  seccion_id      BIGINT   NOT NULL,
  anio_lectivo_id BIGINT   NOT NULL,
  fecha           DATE     NOT NULL,
  secretaria_id   BIGINT   NOT NULL,
  UNIQUE KEY uq_inscripcion (estudiante_id, anio_lectivo_id),
  CONSTRAINT fk_insc_estudiante FOREIGN KEY (estudiante_id)   REFERENCES estudiantes(id),
  CONSTRAINT fk_insc_seccion    FOREIGN KEY (seccion_id)      REFERENCES secciones(id),
  CONSTRAINT fk_insc_anio       FOREIGN KEY (anio_lectivo_id) REFERENCES anios_lectivos(id),
  CONSTRAINT fk_insc_secretaria FOREIGN KEY (secretaria_id)   REFERENCES usuarios(id)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- Módulo E: finanzas
-- ---------------------------------------------------------------------
CREATE TABLE pagos (
  id            BIGINT AUTO_INCREMENT PRIMARY KEY,
  estudiante_id BIGINT NOT NULL,
  inscripcion_id BIGINT NULL,
  concepto      ENUM('INSCRIPCION','COLEGIATURA','ACTIVIDAD') NOT NULL,
  mes           TINYINT NULL,
  actividad_id  BIGINT NULL,
  monto         DECIMAL(10,2) NOT NULL CHECK (monto > 0),
  fecha_pago    DATE   NOT NULL,
  secretaria_id BIGINT NOT NULL,
  observaciones VARCHAR(200) NULL,
  CONSTRAINT fk_pago_estudiante  FOREIGN KEY (estudiante_id)  REFERENCES estudiantes(id),
  CONSTRAINT fk_pago_inscripcion FOREIGN KEY (inscripcion_id) REFERENCES inscripciones(id),
  CONSTRAINT fk_pago_actividad   FOREIGN KEY (actividad_id)   REFERENCES actividades_colegio(id),
  CONSTRAINT fk_pago_secretaria  FOREIGN KEY (secretaria_id)  REFERENCES usuarios(id),
  INDEX idx_pagos_fecha (fecha_pago),
  INDEX idx_pagos_concepto (concepto)
) ENGINE=InnoDB;

CREATE TABLE comprobantes (
  id            BIGINT AUTO_INCREMENT PRIMARY KEY,
  pago_id       BIGINT   NOT NULL UNIQUE,
  numero        INT      NOT NULL UNIQUE,
  fecha_emision DATETIME NOT NULL,
  emitido_por   BIGINT   NOT NULL,
  CONSTRAINT fk_comp_pago FOREIGN KEY (pago_id)     REFERENCES pagos(id),
  CONSTRAINT fk_comp_user FOREIGN KEY (emitido_por) REFERENCES usuarios(id)
) ENGINE=InnoDB;

CREATE TABLE solvencias (
  id              BIGINT AUTO_INCREMENT PRIMARY KEY,
  estudiante_id   BIGINT   NOT NULL,
  anio_lectivo_id BIGINT   NOT NULL,
  fecha_emision   DATETIME NOT NULL,
  emitida_por     BIGINT   NOT NULL,
  CONSTRAINT fk_solv_estudiante FOREIGN KEY (estudiante_id)   REFERENCES estudiantes(id),
  CONSTRAINT fk_solv_anio       FOREIGN KEY (anio_lectivo_id) REFERENCES anios_lectivos(id),
  CONSTRAINT fk_solv_user       FOREIGN KEY (emitida_por)     REFERENCES usuarios(id)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- Módulo F: docencia
-- ---------------------------------------------------------------------
CREATE TABLE asistencia (
  id            BIGINT AUTO_INCREMENT PRIMARY KEY,
  asignacion_id BIGINT NOT NULL,
  estudiante_id BIGINT NOT NULL,
  fecha         DATE   NOT NULL,
  estado        ENUM('PRESENTE','AUSENTE','EXCUSA') NOT NULL,
  UNIQUE KEY uq_asistencia (asignacion_id, estudiante_id, fecha),
  CONSTRAINT fk_asis_asig       FOREIGN KEY (asignacion_id) REFERENCES asignaciones(id),
  CONSTRAINT fk_asis_estudiante FOREIGN KEY (estudiante_id) REFERENCES estudiantes(id)
) ENGINE=InnoDB;

CREATE TABLE actividades_zona (
  id            BIGINT AUTO_INCREMENT PRIMARY KEY,
  asignacion_id BIGINT       NOT NULL,
  nombre        VARCHAR(100) NOT NULL,
  punteo_maximo DECIMAL(6,2) NOT NULL CHECK (punteo_maximo > 0),
  ponderacion   DECIMAL(5,2) NOT NULL CHECK (ponderacion > 0),
  CONSTRAINT fk_zona_asig FOREIGN KEY (asignacion_id) REFERENCES asignaciones(id)
) ENGINE=InnoDB;

CREATE TABLE notas (
  id            BIGINT AUTO_INCREMENT PRIMARY KEY,
  actividad_id  BIGINT       NOT NULL,
  estudiante_id BIGINT       NOT NULL,
  nota          DECIMAL(6,2) NOT NULL CHECK (nota >= 0),
  UNIQUE KEY uq_nota (actividad_id, estudiante_id),
  CONSTRAINT fk_nota_actividad  FOREIGN KEY (actividad_id)  REFERENCES actividades_zona(id),
  CONSTRAINT fk_nota_estudiante FOREIGN KEY (estudiante_id) REFERENCES estudiantes(id)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- Módulo G: biblioteca
-- ---------------------------------------------------------------------
CREATE TABLE libros (
  id                  BIGINT AUTO_INCREMENT PRIMARY KEY,
  titulo              VARCHAR(150) NOT NULL,
  autor               VARCHAR(120) NOT NULL,
  editorial           VARCHAR(120) NOT NULL,
  cantidad_disponible INT NOT NULL DEFAULT 0 CHECK (cantidad_disponible >= 0),
  INDEX idx_libros_titulo (titulo)
) ENGINE=InnoDB;

CREATE TABLE prestamos (
  id                      BIGINT AUTO_INCREMENT PRIMARY KEY,
  libro_id                BIGINT NOT NULL,
  prestatario_tipo        ENUM('ESTUDIANTE','MAESTRO') NOT NULL,
  estudiante_id           BIGINT NULL,
  empleado_id             BIGINT NULL,
  fecha_prestamo          DATE   NOT NULL,
  fecha_esperada_devolucion DATE NOT NULL,
  fecha_devolucion        DATE   NULL,
  estado                  ENUM('ACTIVO','DEVUELTO') NOT NULL DEFAULT 'ACTIVO',
  registrado_por          BIGINT NOT NULL,
  CONSTRAINT fk_prest_libro      FOREIGN KEY (libro_id)       REFERENCES libros(id),
  CONSTRAINT fk_prest_estudiante FOREIGN KEY (estudiante_id)  REFERENCES estudiantes(id),
  CONSTRAINT fk_prest_empleado   FOREIGN KEY (empleado_id)    REFERENCES empleados(id),
  CONSTRAINT fk_prest_user       FOREIGN KEY (registrado_por) REFERENCES usuarios(id),
  INDEX idx_prestamos_estado (estado)
) ENGINE=InnoDB;

CREATE TABLE multas (
  id            BIGINT AUTO_INCREMENT PRIMARY KEY,
  prestamo_id   BIGINT        NOT NULL UNIQUE,
  dias_retraso  INT           NOT NULL,
  tarifa_diaria DECIMAL(8,2)  NOT NULL,
  monto         DECIMAL(10,2) NOT NULL,
  pagada        BOOLEAN       NOT NULL DEFAULT FALSE,
  CONSTRAINT fk_multa_prestamo FOREIGN KEY (prestamo_id) REFERENCES prestamos(id)
) ENGINE=InnoDB;

-- El primer Super Admin lo crea el backend al arrancar si no existe ninguno
-- (usuario: superadmin, contraseña inicial definida en app.properties).
