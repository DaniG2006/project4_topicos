USE escuela_inscripciones;

CREATE TABLE IF NOT EXISTS usuarios_sistema (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    usuario VARCHAR(50) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    rol ENUM('ADMINISTRADOR', 'CAPTURISTA') NOT NULL,
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    creado_en TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uq_usuarios_sistema_usuario (usuario)
);

CREATE TABLE IF NOT EXISTS pagos (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    inscripcion_id INT NOT NULL,
    folio VARCHAR(40) NOT NULL,
    monto DECIMAL(10, 2) NOT NULL,
    saldo_despues DECIMAL(10, 2) NOT NULL,
    metodo_pago ENUM('EFECTIVO', 'TRANSFERENCIA', 'TARJETA') NOT NULL,
    pagado_en TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    estado ENUM('REGISTRADO', 'ANULADO') NOT NULL DEFAULT 'REGISTRADO',
    motivo_anulacion VARCHAR(255) NULL,
    anulado_en TIMESTAMP NULL,
    usuario_id BIGINT NOT NULL,
    anulado_por BIGINT NULL,
    UNIQUE KEY uq_pagos_folio (folio),
    CONSTRAINT chk_pagos_monto CHECK (monto > 0),
    CONSTRAINT fk_pagos_inscripcion FOREIGN KEY (inscripcion_id)
        REFERENCES inscripciones (id) ON DELETE RESTRICT,
    CONSTRAINT fk_pagos_usuario FOREIGN KEY (usuario_id)
        REFERENCES usuarios_sistema (id) ON DELETE RESTRICT,
    CONSTRAINT fk_pagos_anulador FOREIGN KEY (anulado_por)
        REFERENCES usuarios_sistema (id) ON DELETE RESTRICT,
    INDEX ix_pagos_inscripcion_fecha (inscripcion_id, pagado_en),
    INDEX ix_pagos_fecha (pagado_en)
);

ALTER TABLE pagos
    ADD COLUMN IF NOT EXISTS estado ENUM('REGISTRADO', 'ANULADO')
        NOT NULL DEFAULT 'REGISTRADO',
    ADD COLUMN IF NOT EXISTS motivo_anulacion VARCHAR(255) NULL,
    ADD COLUMN IF NOT EXISTS anulado_en TIMESTAMP NULL,
    ADD COLUMN IF NOT EXISTS anulado_por BIGINT NULL;
