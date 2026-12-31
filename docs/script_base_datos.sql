-- ---------------------------------------------------------------------
-- SIGRE - Modulo de cursos e inscripciones
-- Script OPCIONAL para crear la base de datos MySQL 8 manualmente.
-- Sigue el diccionario de datos del modelo logico (GA4-220501095-AA1-EV02).
-- Con la configuracion por defecto, Hibernate crea las tablas automaticamente.
-- ---------------------------------------------------------------------
CREATE DATABASE IF NOT EXISTS sigre_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE sigre_db;

CREATE TABLE IF NOT EXISTS rol (
    id_rol     BIGINT      NOT NULL AUTO_INCREMENT,
    nombre_rol VARCHAR(50) NOT NULL,
    PRIMARY KEY (id_rol),
    CONSTRAINT uk_rol_nombre UNIQUE (nombre_rol)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS usuario (
    id_usuario       BIGINT       NOT NULL AUTO_INCREMENT,
    numero_documento VARCHAR(20)  NOT NULL,
    tipo_documento   VARCHAR(10)  NOT NULL,
    nombre           VARCHAR(100) NOT NULL,
    apellido         VARCHAR(100) NOT NULL,
    email            VARCHAR(100) NOT NULL,
    password_hash    VARCHAR(255) NOT NULL,
    id_rol           BIGINT       NOT NULL,
    fecha_registro   DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    activo           BOOLEAN      NOT NULL DEFAULT TRUE,
    debe_cambiar_clave BOOLEAN    NOT NULL DEFAULT FALSE,
    version_sesion   INT          NOT NULL DEFAULT 0,
    PRIMARY KEY (id_usuario),
    CONSTRAINT uk_usuario_documento UNIQUE (numero_documento),
    CONSTRAINT uk_usuario_email UNIQUE (email),
    CONSTRAINT fk_usuario_rol FOREIGN KEY (id_rol) REFERENCES rol (id_rol)
        ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS instructor (
    id_instructor              BIGINT       NOT NULL AUTO_INCREMENT,
    id_usuario                 BIGINT       NOT NULL,
    especialidad               VARCHAR(100) NOT NULL,
    numero_licencia_alturas    VARCHAR(50)  NOT NULL,
    fecha_vencimiento_licencia DATE         NOT NULL,
    PRIMARY KEY (id_instructor),
    CONSTRAINT uk_instructor_usuario UNIQUE (id_usuario),
    CONSTRAINT uk_instructor_licencia UNIQUE (numero_licencia_alturas),
    CONSTRAINT fk_instructor_usuario FOREIGN KEY (id_usuario) REFERENCES usuario (id_usuario)
        ON DELETE CASCADE
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS curso_evento (
    id_curso            BIGINT       NOT NULL AUTO_INCREMENT,
    nombre_curso        VARCHAR(150) NOT NULL,
    duracion_horas      INT          NOT NULL,
    fecha_inicio        DATETIME(6)  NOT NULL,
    fecha_fin           DATETIME(6)  NOT NULL,
    lugar               VARCHAR(150) NOT NULL,
    cupo_maximo         INT          NOT NULL,
    id_instructor_cargo BIGINT       NOT NULL,
    programa            VARCHAR(20)  NULL,
    estado              VARCHAR(20)  NOT NULL DEFAULT 'PROGRAMADO',
    PRIMARY KEY (id_curso),
    CONSTRAINT ck_curso_duracion CHECK (duracion_horas > 0),
    CONSTRAINT ck_curso_cupo CHECK (cupo_maximo > 0),
    CONSTRAINT fk_curso_instructor FOREIGN KEY (id_instructor_cargo) REFERENCES instructor (id_instructor)
        ON DELETE RESTRICT
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS inscripcion (
    id_inscripcion         BIGINT      NOT NULL AUTO_INCREMENT,
    id_usuario_participante BIGINT     NOT NULL,
    id_curso               BIGINT      NOT NULL,
    fecha_inscripcion      DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    estado_inscripcion     VARCHAR(20) NOT NULL DEFAULT 'PENDIENTE',
    PRIMARY KEY (id_inscripcion),
    CONSTRAINT uk_inscripcion_usuario_curso UNIQUE (id_usuario_participante, id_curso),
    CONSTRAINT fk_inscripcion_usuario FOREIGN KEY (id_usuario_participante) REFERENCES usuario (id_usuario)
        ON DELETE RESTRICT,
    CONSTRAINT fk_inscripcion_curso FOREIGN KEY (id_curso) REFERENCES curso_evento (id_curso)
        ON DELETE CASCADE
) ENGINE = InnoDB;

-- Registro de certificaciones de E.C.M. (version 1.2.0)
CREATE TABLE IF NOT EXISTS `nivel_formacion` (
  `id_nivel` bigint NOT NULL AUTO_INCREMENT,
  `codigo` varchar(40) NOT NULL,
  `duracion_horas` int DEFAULT NULL,
  `nombre` varchar(150) NOT NULL,
  `programa` varchar(20) NOT NULL,
  `resolucion` varchar(80) NOT NULL,
  `vigencia_meses` int DEFAULT NULL,
  PRIMARY KEY (`id_nivel`),
  UNIQUE KEY `UK_1xubp77ci8u9bx4tpo0of8pp5` (`codigo`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `empresa` (
  `id_empresa` bigint NOT NULL AUTO_INCREMENT,
  `clave` varchar(150) NOT NULL,
  `nit` varchar(20) DEFAULT NULL,
  `nombre` varchar(200) NOT NULL,
  `representante_legal` varchar(150) DEFAULT NULL,
  PRIMARY KEY (`id_empresa`),
  UNIQUE KEY `UK_ihkcoqh5fdjlaag9r159a7ipn` (`clave`),
  UNIQUE KEY `UK_a344uhvvn5iuti0u46a2e8no9` (`nit`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `participante` (
  `id_participante` bigint NOT NULL AUTO_INCREMENT,
  `fecha_nacimiento` date DEFAULT NULL,
  `genero` varchar(1) DEFAULT NULL,
  `nivel_educativo` varchar(60) DEFAULT NULL,
  `numero_documento` varchar(20) NOT NULL,
  `pais_nacimiento` varchar(60) DEFAULT NULL,
  `primer_apellido` varchar(60) NOT NULL,
  `primer_nombre` varchar(60) NOT NULL,
  `segundo_apellido` varchar(60) DEFAULT NULL,
  `segundo_nombre` varchar(60) DEFAULT NULL,
  `tipo_documento` varchar(10) NOT NULL,
  PRIMARY KEY (`id_participante`),
  UNIQUE KEY `UK_k3gj3cj62ep68dfa9yf2jik7k` (`numero_documento`),
  KEY `ix_participante_apellido` (`primer_apellido`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `registro_certificacion` (
  `id_registro` bigint NOT NULL AUTO_INCREMENT,
  `area_trabajo` varchar(60) DEFAULT NULL,
  `arl` varchar(80) DEFAULT NULL,
  `cargo` varchar(100) DEFAULT NULL,
  `clave_origen` varchar(60) NOT NULL,
  `consecutivo` int NOT NULL,
  `empleador` varchar(150) DEFAULT NULL,
  `entrenador` varchar(100) DEFAULT NULL,
  `estado` varchar(20) NOT NULL,
  `fecha_fin` date DEFAULT NULL,
  `fecha_inicio` date DEFAULT NULL,
  `numero_registro` varchar(20) NOT NULL,
  `observacion` varchar(300) DEFAULT NULL,
  `programa` varchar(20) NOT NULL,
  `sector` varchar(60) DEFAULT NULL,
  `id_empresa` bigint DEFAULT NULL,
  `id_nivel` bigint DEFAULT NULL,
  `id_participante` bigint DEFAULT NULL,
  PRIMARY KEY (`id_registro`),
  UNIQUE KEY `UK_79q3hgih4okb9j7u1y8qw5q6w` (`clave_origen`),
  KEY `ix_registro_numero` (`programa`,`consecutivo`),
  KEY `FK4t5xu26e4klmqurfcd58ojcpi` (`id_empresa`),
  KEY `FK1wqs5xo1ctnqxjse3l23lck0e` (`id_nivel`),
  KEY `FKbmo7odivmkjvyjgyw2kkeynb8` (`id_participante`),
  CONSTRAINT `FK1wqs5xo1ctnqxjse3l23lck0e` FOREIGN KEY (`id_nivel`) REFERENCES `nivel_formacion` (`id_nivel`),
  CONSTRAINT `FK4t5xu26e4klmqurfcd58ojcpi` FOREIGN KEY (`id_empresa`) REFERENCES `empresa` (`id_empresa`),
  CONSTRAINT `FKbmo7odivmkjvyjgyw2kkeynb8` FOREIGN KEY (`id_participante`) REFERENCES `participante` (`id_participante`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- Ficha de inscripcion. ficha_salud guarda datos sensibles cifrados (Ley 1581 de 2012).
CREATE TABLE IF NOT EXISTS `ficha_inscripcion` (
  `id_ficha` bigint NOT NULL AUTO_INCREMENT,
  `afp` varchar(80) DEFAULT NULL,
  `area_trabajo` varchar(60) DEFAULT NULL,
  `arl` varchar(80) DEFAULT NULL,
  `cargo` varchar(100) DEFAULT NULL,
  `contacto_emergencia` varchar(150) DEFAULT NULL,
  `empresa` varchar(200) DEFAULT NULL,
  `eps` varchar(80) DEFAULT NULL,
  `fecha_actualizacion` datetime(6) NOT NULL,
  `fecha_nacimiento` date DEFAULT NULL,
  `lee_y_escribe` bit(1) DEFAULT NULL,
  `nivel_educativo` varchar(60) DEFAULT NULL,
  `regimen` varchar(20) DEFAULT NULL,
  `sector` varchar(60) DEFAULT NULL,
  `telefono` varchar(20) DEFAULT NULL,
  `telefono_emergencia` varchar(20) DEFAULT NULL,
  `id_inscripcion` bigint NOT NULL,
  PRIMARY KEY (`id_ficha`),
  UNIQUE KEY `UK_bxqx2e6849d1wl9g9i6bgohfx` (`id_inscripcion`),
  CONSTRAINT `FK67h2qtrb2bs24tln8b4a04y4f` FOREIGN KEY (`id_inscripcion`) REFERENCES `inscripcion` (`id_inscripcion`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `ficha_requisito` (
  `id_ficha` bigint NOT NULL,
  `requisito` varchar(40) NOT NULL,
  PRIMARY KEY (`id_ficha`,`requisito`),
  CONSTRAINT `fk_requisito_ficha` FOREIGN KEY (`id_ficha`) REFERENCES `ficha_inscripcion` (`id_ficha`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS `ficha_salud` (
  `id_ficha_salud` bigint NOT NULL AUTO_INCREMENT,
  `datos_cifrados` text NOT NULL,
  `fecha_autorizacion` datetime(6) NOT NULL,
  `fecha_registro` datetime(6) NOT NULL,
  `id_usuario_registro` bigint NOT NULL,
  `medio_autorizacion` varchar(20) NOT NULL,
  `version_autorizacion` varchar(20) NOT NULL,
  `id_ficha` bigint NOT NULL,
  PRIMARY KEY (`id_ficha_salud`),
  UNIQUE KEY `UK_48wai3agf1c5ljus1lk64aotp` (`id_ficha`),
  CONSTRAINT `FKtbmeuhf45i99w3hyacfjfvbtd` FOREIGN KEY (`id_ficha`) REFERENCES `ficha_inscripcion` (`id_ficha`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- Documentos cargados, cifrados con la misma llave de los datos de salud. Hay uno por requisito.
CREATE TABLE IF NOT EXISTS `documento_inscripcion` (
  `id_documento` bigint NOT NULL AUTO_INCREMENT,
  `archivo_cifrado` longblob NOT NULL,
  `estado` varchar(20) NOT NULL,
  `fecha_carga` datetime(6) NOT NULL,
  `fecha_revision` datetime(6) DEFAULT NULL,
  `id_usuario_revision` bigint DEFAULT NULL,
  `motivo` varchar(300) DEFAULT NULL,
  `requisito` varchar(40) NOT NULL,
  `tamano` int NOT NULL,
  `tipo` varchar(10) NOT NULL,
  `id_ficha` bigint NOT NULL,
  PRIMARY KEY (`id_documento`),
  UNIQUE KEY `uk_documento_requisito` (`id_ficha`,`requisito`),
  KEY `ix_documento_estado` (`estado`),
  CONSTRAINT `fk_documento_ficha` FOREIGN KEY (`id_ficha`) REFERENCES `ficha_inscripcion` (`id_ficha`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- Solicitudes del enlace publico. datos_ficha se vacia al revisarlas.
CREATE TABLE IF NOT EXISTS `preinscripcion` (
  `id_preinscripcion` bigint NOT NULL AUTO_INCREMENT,
  `apellido` varchar(100) NOT NULL,
  `email` varchar(100) NOT NULL,
  `datos_ficha` varchar(4000) DEFAULT NULL,
  `estado` varchar(20) NOT NULL,
  `fecha_revision` datetime(6) DEFAULT NULL,
  `fecha_solicitud` datetime(6) NOT NULL,
  `id_usuario_revision` bigint DEFAULT NULL,
  `motivo_rechazo` varchar(300) DEFAULT NULL,
  `nombre` varchar(100) NOT NULL,
  `numero_documento` varchar(20) NOT NULL,
  `telefono` varchar(20) NOT NULL,
  `tipo_documento` varchar(10) NOT NULL,
  `version_autorizacion` varchar(20) NOT NULL,
  `id_curso` bigint NOT NULL,
  PRIMARY KEY (`id_preinscripcion`),
  KEY `ix_preinscripcion_estado` (`estado`),
  CONSTRAINT `fk_preinscripcion_curso` FOREIGN KEY (`id_curso`) REFERENCES `curso_evento` (`id_curso`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- Roles del sistema (la aplicacion tambien los crea al iniciar si no existen)
INSERT IGNORE INTO rol (nombre_rol) VALUES ('ADMIN'), ('COORDINADOR'), ('INSTRUCTOR'), ('ASISTENTE');
