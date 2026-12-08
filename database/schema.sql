CREATE DATABASE IF NOT EXISTS escuela_inscripciones
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE escuela_inscripciones;

CREATE TABLE IF NOT EXISTS inscripciones (
    id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    nombre_alumno VARCHAR(120) NOT NULL,
    nivel VARCHAR(20) NOT NULL,
    grado TINYINT NOT NULL,
    edad TINYINT UNSIGNED NOT NULL,
    matricula VARCHAR(30) NOT NULL UNIQUE,
    direccion VARCHAR(255) NOT NULL,
    nombre_tutor VARCHAR(120) NOT NULL,
    telefono_tutor VARCHAR(20) NOT NULL,
    rfc_tutor VARCHAR(13) NOT NULL,
    actividad_extraescolar VARCHAR(120),
    taller_secundaria VARCHAR(120),
    porcentaje_beca DECIMAL(5, 2) NOT NULL DEFAULT 0,
    monto_base DECIMAL(10, 2) NOT NULL,
    monto_inscripcion DECIMAL(10, 2) NOT NULL,
    creado_en TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_inscripciones_nivel
        CHECK (nivel IN ('Primaria', 'Secundaria', 'Preparatoria')),
    CONSTRAINT chk_inscripciones_grado
        CHECK (
            (nivel = 'Primaria' AND grado BETWEEN 1 AND 6)
            OR (nivel IN ('Secundaria', 'Preparatoria') AND grado BETWEEN 1 AND 3)
        ),
    CONSTRAINT chk_inscripciones_beca
        CHECK (porcentaje_beca BETWEEN 0 AND 100)
);
