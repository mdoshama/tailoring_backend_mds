-- Customer accounts. Customers sign in with a one-time code sent to their email: there is no password.

CREATE TABLE customer (
    id            uuid         PRIMARY KEY,
    email         varchar(254) NOT NULL UNIQUE,   -- always stored in lower case
    full_name     varchar(120),
    phone         varchar(32),
    enabled       boolean      NOT NULL DEFAULT true,
    last_login_at timestamptz,
    created_at    timestamptz  NOT NULL,
    updated_at    timestamptz  NOT NULL,
    version       bigint       NOT NULL DEFAULT 0
);

-- One-time sign-in codes. Only a hash is stored; a code works once, for a few minutes.
CREATE TABLE customer_login_code (
    id          uuid         PRIMARY KEY,
    email       varchar(254) NOT NULL,
    code_hash   varchar(100) NOT NULL,
    expires_at  timestamptz  NOT NULL,
    attempts    integer      NOT NULL DEFAULT 0,
    consumed_at timestamptz,
    created_at  timestamptz  NOT NULL,
    updated_at  timestamptz  NOT NULL,
    version     bigint       NOT NULL DEFAULT 0
);

CREATE INDEX idx_customer_login_code_email ON customer_login_code (email, created_at DESC);
