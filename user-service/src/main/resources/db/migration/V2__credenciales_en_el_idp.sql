-- Corte 3: la contrasena pasa a ser responsabilidad del proveedor de identidad (Keycloak).
-- En el despliegue pequeno sin Keycloak la guarda el proveedor local en su propia tabla.

CREATE TABLE local_credentials (
    user_id       UUID         PRIMARY KEY,
    login         VARCHAR(50)  NOT NULL,
    full_name     VARCHAR(120) NULL,
    password_hash VARCHAR(100) NOT NULL,
    role          VARCHAR(20)  NOT NULL,
    enabled       BOOLEAN      NOT NULL DEFAULT TRUE,
    CONSTRAINT uk_local_credentials_login UNIQUE (login)
);

-- las cuentas que ya existian siguen funcionando con el proveedor local
INSERT INTO local_credentials (user_id, login, full_name, password_hash, role, enabled)
SELECT id, login, full_name, password_hash, role, status = 'ACTIVO' FROM users;

ALTER TABLE users DROP COLUMN password_hash;

-- el autor de un cambio puede ser un usuario que solo existe en Keycloak (por ejemplo una cuenta de servicio)
ALTER TABLE user_admin_audit DROP CONSTRAINT IF EXISTS user_admin_audit_actor_user_id_fkey;
