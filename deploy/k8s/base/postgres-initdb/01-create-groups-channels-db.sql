-- Дополнительная БД для Groups & Channels Service при профиле postgres.
-- Скрипт выполняется ОДИН раз при первичной инициализации кластера Postgres
-- (пустой data-каталог). Основная БД users создаётся через POSTGRES_DB.
SELECT 'CREATE DATABASE groups_channels'
    WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = 'groups_channels')\gexec
