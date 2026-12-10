-- Cadastros (spec §7). Unicidade case-insensitive por colunas normalizadas (*_key),
-- porque o H2 não suporta índice funcional em lower(...).
CREATE TABLE departments (
    id               UUID         NOT NULL PRIMARY KEY,
    name             VARCHAR(100) NOT NULL,
    name_key         VARCHAR(100) NOT NULL,
    cost_center_code VARCHAR(9)   NOT NULL,
    CONSTRAINT uk_departments_name_key UNIQUE (name_key)
);

CREATE TABLE positions (
    id        UUID         NOT NULL PRIMARY KEY,
    title     VARCHAR(100) NOT NULL,
    title_key VARCHAR(100) NOT NULL,
    level     VARCHAR(10)  NOT NULL,
    CONSTRAINT uk_positions_title_key_level UNIQUE (title_key, level),
    CONSTRAINT ck_positions_level CHECK (level IN ('JUNIOR', 'PLENO', 'SENIOR'))
);

CREATE TABLE employees (
    id            UUID                     NOT NULL PRIMARY KEY,
    name          VARCHAR(150)             NOT NULL,
    email         VARCHAR(254)             NOT NULL,
    department_id UUID                     NOT NULL,
    position_id   UUID                     NOT NULL,
    created_at    TIMESTAMP WITH TIME ZONE NOT NULL,
    status        VARCHAR(10)              NOT NULL,
    version       BIGINT                   NOT NULL DEFAULT 0,
    CONSTRAINT uk_employees_email UNIQUE (email),
    CONSTRAINT fk_employees_department FOREIGN KEY (department_id) REFERENCES departments (id),
    CONSTRAINT fk_employees_position FOREIGN KEY (position_id) REFERENCES positions (id),
    CONSTRAINT ck_employees_status CHECK (status IN ('ACTIVE', 'INACTIVE'))
);

CREATE INDEX ix_employees_department_id ON employees (department_id);
CREATE INDEX ix_employees_status ON employees (status);
CREATE INDEX ix_employees_name ON employees (name);
