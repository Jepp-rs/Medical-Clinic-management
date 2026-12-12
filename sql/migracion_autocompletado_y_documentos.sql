-- =====================================================================
--  Clínica Médica - migración para documentos extranjeros y autocompletado
--  Base: clinica_db (MariaDB).  Ejecutar UNA vez, con la aplicación cerrada.
--  Conviene hacer una copia de seguridad antes:
--      mariadb-dump -u root -p clinica_db > respaldo_clinica_db.sql
-- =====================================================================
USE clinica_db;

-- 1) Documento de identidad más amplio ---------------------------------
-- Antes: 7-8 dígitos (DNI argentino). Ahora hasta 20 caracteres, letras y números,
-- para pasaportes, cédulas, NIE, CURP, RUT, etc. Se conserva el índice UNIQUE que ya tenga la columna.
-- Los DNI ya cargados no cambian.
ALTER TABLE pacientes MODIFY dni VARCHAR(20) NOT NULL;

-- 2) Índices para que el autocompletado sea rápido (opcional pero recomendable) ----
-- Las sugerencias buscan por "empieza con" en cada tecleo; con estos índices siguen
-- siendo instantáneas aunque haya decenas de miles de registros.
CREATE INDEX IF NOT EXISTS idx_pacientes_nombre         ON pacientes (nombre);
CREATE INDEX IF NOT EXISTS idx_pacientes_apellido       ON pacientes (apellido);
CREATE INDEX IF NOT EXISTS idx_pacientes_telefono       ON pacientes (telefono);
CREATE INDEX IF NOT EXISTS idx_medicos_nombre           ON medicos (nombre);
CREATE INDEX IF NOT EXISTS idx_medicos_apellido         ON medicos (apellido);
CREATE INDEX IF NOT EXISTS idx_medicos_telefono         ON medicos (telefono);

-- Comprobación: debe mostrar varchar(20) en la columna dni
SHOW COLUMNS FROM pacientes LIKE 'dni';
