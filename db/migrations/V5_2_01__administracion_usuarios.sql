-- Migración manual para la base app_bebederos, desde v5.1.
-- Ejecutar con el rol propietario o postgres, después de respaldar.
-- psql -v ON_ERROR_STOP=1 -f db/migrations/V5_2_01__administracion_usuarios.sql
BEGIN;
ALTER TABLE public.usuario
    ADD COLUMN IF NOT EXISTS nombre varchar(120),
    ADD COLUMN IF NOT EXISTS fecha_creacion timestamp with time zone,
    ADD COLUMN IF NOT EXISTS ultimo_acceso timestamp with time zone,
    ADD COLUMN IF NOT EXISTS version_sesion bigint NOT NULL DEFAULT 0;

-- Reemplazar únicamente la restricción conocida de v5.1.
ALTER TABLE public.usuario DROP CONSTRAINT IF EXISTS usuario_rol_check;
ALTER TABLE public.usuario ADD CONSTRAINT usuario_rol_check
    CHECK (rol IN ('OPERARIO', 'SUPERVISOR', 'ADMIN'));
COMMIT;
