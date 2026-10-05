-- Alternativa ao Docker: executar uma vez como administrador no MySQL 8.4.
-- Altere a senha local abaixo e configure DB_PASSWORD com o mesmo valor.
CREATE DATABASE IF NOT EXISTS borafazer
    CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;

CREATE USER IF NOT EXISTS 'borafazer'@'localhost'
    IDENTIFIED BY 'borafazer_local';
GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, INDEX, REFERENCES
    ON borafazer.* TO 'borafazer'@'localhost';

-- As tabelas e os índices são criados pelo Flyway ao iniciar a API.
