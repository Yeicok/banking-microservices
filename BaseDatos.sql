-- Banking microservices schema (PostgreSQL, psql syntax).
-- Runs once from /docker-entrypoint-initdb.d on first container start.
-- Services run with spring.jpa.hibernate.ddl-auto=validate, so this script must match the JPA entities.

CREATE DATABASE customer_db;
CREATE DATABASE account_db;

-- ---------------------------------------------------------------- customer_db
\connect customer_db

CREATE TABLE person (
    id             BIGSERIAL    PRIMARY KEY,
    name           VARCHAR(100) NOT NULL,
    gender         VARCHAR(10)  NOT NULL,
    age            INT          NOT NULL CHECK (age BETWEEN 18 AND 120),
    identification VARCHAR(20)  NOT NULL UNIQUE,
    address        VARCHAR(200) NOT NULL,
    phone          VARCHAR(15)  NOT NULL
);

CREATE TABLE customer (
    person_id     BIGINT      PRIMARY KEY REFERENCES person (id) ON DELETE CASCADE,
    client_id     VARCHAR(30) NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    active        BOOLEAN     NOT NULL
);

-- ----------------------------------------------------------------- account_db
\connect account_db

CREATE TABLE customer_snapshot (
    client_id  VARCHAR(30)  PRIMARY KEY,
    name       VARCHAR(100) NOT NULL,
    active     BOOLEAN      NOT NULL,
    updated_at TIMESTAMP(6) WITH TIME ZONE NOT NULL
);

CREATE TABLE account (
    id                BIGSERIAL     PRIMARY KEY,
    number            VARCHAR(10)   NOT NULL UNIQUE,
    account_type      VARCHAR(20)   NOT NULL,
    initial_balance   NUMERIC(15,2) NOT NULL CHECK (initial_balance >= 0),
    available_balance NUMERIC(15,2) NOT NULL CHECK (available_balance >= 0),
    active            BOOLEAN       NOT NULL,
    client_id         VARCHAR(30)   NOT NULL,
    version           BIGINT        NOT NULL DEFAULT 0
);

CREATE INDEX idx_account_client_id ON account (client_id);

CREATE TABLE movement (
    id            BIGSERIAL     PRIMARY KEY,
    account_id    BIGINT        NOT NULL REFERENCES account (id),
    movement_date TIMESTAMP(6)  NOT NULL,
    movement_type VARCHAR(20)   NOT NULL,
    amount        NUMERIC(15,2) NOT NULL,
    balance       NUMERIC(15,2) NOT NULL
);

CREATE INDEX idx_movement_account_date ON movement (account_id, movement_date);
