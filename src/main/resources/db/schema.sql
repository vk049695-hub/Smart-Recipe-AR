-- ============================================================
-- Smart Recipe AR - canonical MySQL schema (optional manual setup)
--
-- The app normally creates this schema automatically:
--   * MySQL profile: Hibernate ddl-auto=update creates/updates tables,
--     and the DataSeeder inserts 23 recipes + 42 ingredients on first run.
--   * H2 demo profile: same behaviour on an in-memory database.
--
-- Use this script only if you prefer creating the schema manually in
-- MySQL Workbench / CLI. It matches the JPA entities exactly.
-- ============================================================

CREATE DATABASE IF NOT EXISTS smart_recipe_db
    CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE smart_recipe_db;

CREATE TABLE IF NOT EXISTS users (
    id       BIGINT       NOT NULL AUTO_INCREMENT,
    name     VARCHAR(100) NOT NULL,
    email    VARCHAR(150) NOT NULL,
    password VARCHAR(128) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uc_users_email UNIQUE (email)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS ingredients (
    id        BIGINT       NOT NULL AUTO_INCREMENT,
    name      VARCHAR(100) NOT NULL,
    category  VARCHAR(30)  NOT NULL,
    image_url VARCHAR(255) NULL,
    PRIMARY KEY (id),
    CONSTRAINT uc_ingredients_name UNIQUE (name)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS recipes (
    id               BIGINT        NOT NULL AUTO_INCREMENT,
    name             VARCHAR(150)  NOT NULL,
    description      TEXT          NULL,
    preparation_time INT           NOT NULL,
    difficulty       VARCHAR(20)   NOT NULL,
    image_url        VARCHAR(255)  NULL,
    PRIMARY KEY (id),
    CONSTRAINT uc_recipes_name UNIQUE (name)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS recipe_ingredients (
    id            BIGINT      NOT NULL AUTO_INCREMENT,
    recipe_id     BIGINT      NOT NULL,
    ingredient_id BIGINT      NOT NULL,
    quantity      VARCHAR(50) NOT NULL,
    unit          VARCHAR(30) NOT NULL,
    is_optional   BIT         NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_ri_recipe FOREIGN KEY (recipe_id) REFERENCES recipes (id),
    CONSTRAINT fk_ri_ingredient FOREIGN KEY (ingredient_id) REFERENCES ingredients (id),
    CONSTRAINT uc_ri_recipe_ingredient UNIQUE (recipe_id, ingredient_id)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS cooking_steps (
    id               BIGINT NOT NULL AUTO_INCREMENT,
    recipe_id        BIGINT NOT NULL,
    step_number      INT    NOT NULL,
    instruction      TEXT   NOT NULL,
    duration_seconds INT    NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_step_recipe FOREIGN KEY (recipe_id) REFERENCES recipes (id)
) ENGINE = InnoDB;

CREATE INDEX idx_cooking_steps_recipe ON cooking_steps (recipe_id, step_number);
