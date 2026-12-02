-- Admin accounts, uploaded images and the cloth / lining / button catalogue.

CREATE TABLE admin_user (
    id            uuid         PRIMARY KEY,
    email         varchar(254) NOT NULL UNIQUE,
    password_hash varchar(100) NOT NULL,
    display_name  varchar(80)  NOT NULL,
    enabled       boolean      NOT NULL DEFAULT true,
    created_at    timestamptz  NOT NULL,
    updated_at    timestamptz  NOT NULL,
    version       bigint       NOT NULL DEFAULT 0
);

-- One row per uploaded image. The file itself lives on disk (or object storage later).
CREATE TABLE media (
    id               uuid        PRIMARY KEY,
    sha256           varchar(64) NOT NULL,
    width            integer     NOT NULL,
    height           integer     NOT NULL,
    size_bytes       bigint      NOT NULL,
    thumb_size_bytes bigint      NOT NULL,
    created_at       timestamptz NOT NULL,
    updated_at       timestamptz NOT NULL,
    version          bigint      NOT NULL DEFAULT 0
);

-- A mill or merchant whose cloth books the shop holds, e.g. a Biella mill or a Huddersfield house.
CREATE TABLE fabric_brand (
    id          uuid         PRIMARY KEY,
    name        varchar(80)  NOT NULL UNIQUE,
    origin      varchar(80),
    description varchar(600),
    active      boolean      NOT NULL DEFAULT false,
    sort_order  integer      NOT NULL DEFAULT 0,
    created_at  timestamptz  NOT NULL,
    updated_at  timestamptz  NOT NULL,
    version     bigint       NOT NULL DEFAULT 0
);

CREATE TABLE fabric (
    id               uuid          PRIMARY KEY,
    brand_id         uuid          NOT NULL REFERENCES fabric_brand (id),
    name             varchar(120)  NOT NULL,
    bunch_code       varchar(60),
    collection       varchar(120),
    composition      varchar(160)  NOT NULL,
    super_grade      integer       CHECK (super_grade BETWEEN 80 AND 250),
    weight_gsm       integer       NOT NULL CHECK (weight_gsm BETWEEN 100 AND 800),
    weave            varchar(24)   NOT NULL,
    base_colour      varchar(7)    NOT NULL,
    colour_name      varchar(60),
    season           varchar(24)   NOT NULL,
    price_per_metre  numeric(12, 2) NOT NULL CHECK (price_per_metre >= 0),
    image_id         uuid          REFERENCES media (id),
    description      varchar(600),
    active           boolean       NOT NULL DEFAULT false,
    sort_order       integer       NOT NULL DEFAULT 0,
    created_at       timestamptz   NOT NULL,
    updated_at       timestamptz   NOT NULL,
    version          bigint        NOT NULL DEFAULT 0,
    UNIQUE (brand_id, name)
);
CREATE INDEX idx_fabric_brand ON fabric (brand_id);

CREATE TABLE lining (
    id              uuid           PRIMARY KEY,
    name            varchar(120)   NOT NULL UNIQUE,
    material        varchar(24)    NOT NULL,
    quality         varchar(16)    NOT NULL,
    pattern         varchar(16)    NOT NULL,
    base_colour     varchar(7)     NOT NULL,
    accent_colour   varchar(7),
    colour_name     varchar(60),
    price_per_metre numeric(12, 2) NOT NULL CHECK (price_per_metre >= 0),
    image_id        uuid           REFERENCES media (id),
    description     varchar(600),
    active          boolean        NOT NULL DEFAULT false,
    sort_order      integer        NOT NULL DEFAULT 0,
    created_at      timestamptz    NOT NULL,
    updated_at      timestamptz    NOT NULL,
    version         bigint         NOT NULL DEFAULT 0
);

-- Named button_style because "button" is awkward in code. Priced per full set for a jacket.
CREATE TABLE button_style (
    id            uuid           PRIMARY KEY,
    name          varchar(120)   NOT NULL UNIQUE,
    material      varchar(24)    NOT NULL,
    base_colour   varchar(7)     NOT NULL,
    rim_colour    varchar(7),
    colour_name   varchar(60),
    size_ligne    integer        NOT NULL CHECK (size_ligne BETWEEN 10 AND 60),
    price_per_set numeric(12, 2) NOT NULL CHECK (price_per_set >= 0),
    image_id      uuid           REFERENCES media (id),
    description   varchar(600),
    active        boolean        NOT NULL DEFAULT false,
    sort_order    integer        NOT NULL DEFAULT 0,
    created_at    timestamptz    NOT NULL,
    updated_at    timestamptz    NOT NULL,
    version       bigint         NOT NULL DEFAULT 0
);
