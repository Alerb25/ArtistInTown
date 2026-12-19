-- Creación de la base de datos
CREATE DATABASE IF NOT EXISTS artist
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;
USE artist;

-- Usuario
CREATE TABLE usuario (
    usuario_id     INT AUTO_INCREMENT PRIMARY KEY,
    nombre_usuario VARCHAR(50) NOT NULL,
    email          VARCHAR(100) NOT NULL UNIQUE,
    rol            VARCHAR(20) NOT NULL DEFAULT 'Invitado',
    -- hash BCrypt; NULL si la cuenta solo entra con Google o GitHub
    password       VARCHAR(100) NULL
);

-- Favoritos: almacena los identificadores externos obtenidos de TheAudioDB
CREATE TABLE favoritos (
    usuario_id INT NOT NULL,
    artista_id VARCHAR(50) NOT NULL,
    PRIMARY KEY (usuario_id, artista_id),
    CONSTRAINT fk_favoritos_usuario FOREIGN KEY (usuario_id)
        REFERENCES usuario(usuario_id) ON DELETE CASCADE
);

-- Concierto: artista externo identificado por la API y nombre guardado para consultas locales
CREATE TABLE concierto (
    concierto_id   INT AUTO_INCREMENT PRIMARY KEY,
    artista_id     VARCHAR(50) NOT NULL,
    nombre_artista VARCHAR(100) NOT NULL,
    fecha          DATE NOT NULL,
    ciudad         VARCHAR(50) NOT NULL,
    recinto        VARCHAR(100) NOT NULL,
    precio         DECIMAL(8,2) NOT NULL,
    -- evento de SeatGeek del que se importo; NULL si lo creo un administrador
    seatgeek_id    VARCHAR(50) NULL,
    url            VARCHAR(500) NULL,
    CONSTRAINT uq_concierto_seatgeek UNIQUE (seatgeek_id)
);

-- Entrada
CREATE TABLE entrada (
    entrada_id     INT AUTO_INCREMENT PRIMARY KEY,
    usuario_id     INT NOT NULL,
    concierto_id   INT NOT NULL,
    codigo_entrada VARCHAR(500) NOT NULL UNIQUE,
    -- una sola entrada por usuario y concierto (tambien ante peticiones simultaneas)
    CONSTRAINT uq_entrada_usuario_concierto UNIQUE (usuario_id, concierto_id),
    CONSTRAINT fk_entrada_usuario FOREIGN KEY (usuario_id)
        REFERENCES usuario(usuario_id) ON DELETE RESTRICT,
    CONSTRAINT fk_entrada_concierto FOREIGN KEY (concierto_id)
        REFERENCES concierto(concierto_id) ON DELETE RESTRICT
);

-- Registro de acciones de administracion. Sin claves ajenas: el administrador y lo
-- afectado se guardan como copia para conservar el registro aunque se eliminen
CREATE TABLE log_admin (
    log_id       BIGINT AUTO_INCREMENT PRIMARY KEY,
    fecha        DATETIME(6) NOT NULL,
    admin_id     BIGINT NOT NULL,
    nombre_admin VARCHAR(50) NOT NULL,
    accion       VARCHAR(30) NOT NULL,
    -- id del usuario, concierto o entrada afectado
    entidad_id   BIGINT NULL,
    detalle      VARCHAR(500) NOT NULL,
    INDEX idx_log_admin_accion (accion)
);

-- Catalogo de artistas: copia local de TheAudioDB (artista_id es su id). Permite buscar por
-- parte del nombre y la aplicacion la actualiza cada cierto tiempo (artistas.refresco.*).
-- actualizado_en NULL: solo se conoce el id y el nombre; se completa en la siguiente ronda
CREATE TABLE artista (
    artista_id      VARCHAR(50) PRIMARY KEY,
    nombre          VARCHAR(100) NOT NULL,
    genero          VARCHAR(100) NULL,
    pais            VARCHAR(100) NULL,
    foto            VARCHAR(500) NULL,
    biografia       TEXT NULL,
    veces_en_listas INT NOT NULL DEFAULT 0,
    actualizado_en  DATETIME(6) NULL,
    INDEX idx_artista_nombre (nombre)
);

-- Lista inicial de artistas
INSERT INTO artista (artista_id, nombre) VALUES
    ('152666', 'ROSALÍA'),
    ('148109', 'Bad Bunny'),
    ('174685', 'Quevedo'),
    ('152515', 'Aitana'),
    ('122349', 'Alejandro Sanz'),
    ('111329', 'Shakira'),
    ('111352', 'Taylor Swift'),
    ('111239', 'Coldplay'),
    ('143553', 'Dua Lipa'),
    ('112024', 'The Weeknd'),
    ('152448', 'Billie Eilish'),
    ('111611', 'Ed Sheeran'),
    ('111644', 'Arctic Monkeys'),
    ('114415', 'Imagine Dragons'),
    ('111674', 'Bruno Mars'),
    ('152521', 'Karol G'),
    ('130131', 'Melendi'),
    ('122870', 'Estopa'),
    ('116878', 'Vetusta Morla'),
    ('116889', 'Love of Lesbian'),
    ('111238', 'Queen'),
    ('111279', 'Metallica'),
    ('111564', 'Muse'),
    ('111236', 'Lady Gaga');

-- Si la base de datos ya existia, aplicar estos cambios en lugar de volver a crearla:
-- ALTER TABLE usuario MODIFY email VARCHAR(100) NOT NULL;
-- ALTER TABLE entrada ADD CONSTRAINT uq_entrada_usuario_concierto UNIQUE (usuario_id, concierto_id);
-- ALTER TABLE usuario ADD COLUMN password VARCHAR(100) NULL;
-- y crear la tabla log_admin con el CREATE TABLE de arriba.
-- La tabla artista y su lista inicial las crea la aplicacion al arrancar
-- (src/main/resources/db/artista.sql), y tambien añade a concierto las columnas
-- seatgeek_id y url (src/main/resources/db/concierto.sql).
