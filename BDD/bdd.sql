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
    precio         DECIMAL(8,2) NOT NULL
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

-- Si la base de datos ya existia, aplicar estos cambios en lugar de volver a crearla:
-- ALTER TABLE usuario MODIFY email VARCHAR(100) NOT NULL;
-- ALTER TABLE entrada ADD CONSTRAINT uq_entrada_usuario_concierto UNIQUE (usuario_id, concierto_id);
-- ALTER TABLE usuario ADD COLUMN password VARCHAR(100) NULL;
