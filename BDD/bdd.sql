-- Creación de la base de datos
CREATE DATABASE IF NOT EXISTS artist
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;
USE artist;

-- Artista
CREATE TABLE artista (
    artista_id        INT AUTO_INCREMENT PRIMARY KEY,
    nombre_artista    VARCHAR(50)  NOT NULL,
    genero_musica     VARCHAR(100) NOT NULL,
    foto              VARCHAR(200),
    oyentes_mensuales INT          NOT NULL DEFAULT 0
);

-- Usuario
-- El rol por defecto es INVITADO (el email no es obligatorio) y solo admite valores predefinidos
CREATE TABLE usuario (
    usuario_id     INT AUTO_INCREMENT PRIMARY KEY,
    nombre_usuario VARCHAR(50) NOT NULL,
    email          VARCHAR(100) UNIQUE,
    rol            VARCHAR(20) NOT NULL DEFAULT 'INVITADO',
    CONSTRAINT check_rol CHECK (rol IN ('ADMINISTRADOR', 'REGISTRADO', 'INVITADO'))
);

-- Favoritos: relación N:M entre usuario y artista (PK compuesta, como en el diagrama)
CREATE TABLE favoritos (
    usuario_id INT NOT NULL,
    artista_id INT NOT NULL,
    PRIMARY KEY (usuario_id, artista_id),
    CONSTRAINT fk_favoritos_usuario FOREIGN KEY (usuario_id)
        REFERENCES usuario(usuario_id) ON DELETE CASCADE,
    CONSTRAINT fk_favoritos_artista FOREIGN KEY (artista_id)
        REFERENCES artista(artista_id) ON DELETE CASCADE
);

-- Concierto
CREATE TABLE concierto (
    concierto_id INT AUTO_INCREMENT PRIMARY KEY,
    artista_id   INT           NOT NULL,
    fecha        DATE          NOT NULL,
    ciudad       VARCHAR(50)   NOT NULL,
    recinto      VARCHAR(100)  NOT NULL,
    precio       DECIMAL(8,2)  NOT NULL,
    CONSTRAINT fk_concierto_artista FOREIGN KEY (artista_id)
        REFERENCES artista(artista_id) ON DELETE CASCADE
);

-- Entrada
CREATE TABLE entrada (
    entrada_id     INT AUTO_INCREMENT PRIMARY KEY,
    usuario_id     INT          NOT NULL,
    concierto_id   INT          NOT NULL,
    codigo_entrada VARCHAR(500) NOT NULL UNIQUE,
    CONSTRAINT fk_entrada_usuario FOREIGN KEY (usuario_id)
        REFERENCES usuario(usuario_id) ON DELETE RESTRICT,
    CONSTRAINT fk_entrada_concierto FOREIGN KEY (concierto_id)
        REFERENCES concierto(concierto_id) ON DELETE RESTRICT
);