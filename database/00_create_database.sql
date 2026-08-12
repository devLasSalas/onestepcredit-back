-- ---------------------------------------------------------------------------
-- Creacion de la base de datos y del rol de la aplicacion.
--
-- Ejecutar UNA sola vez, conectado como superusuario (postgres):
--     psql -U postgres -f database/00_create_database.sql
--
-- El esquema y los datos NO se crean aqui: los aplica Flyway al arrancar la
-- aplicacion, con los scripts de src/main/resources/db/migration.
-- ---------------------------------------------------------------------------

CREATE DATABASE onestep_credit
    WITH ENCODING 'UTF8'
         TEMPLATE template0;

-- Rol dedicado, con menos privilegios que el superusuario.
-- Cambia la contrasena antes de usar esto fuera de tu maquina.
CREATE ROLE onestep_app WITH LOGIN PASSWORD 'onestep_app';

GRANT CONNECT ON DATABASE onestep_credit TO onestep_app;

\connect onestep_credit

GRANT USAGE, CREATE ON SCHEMA public TO onestep_app;
ALTER DEFAULT PRIVILEGES IN SCHEMA public
    GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO onestep_app;
