-- Admin-defined pricing rules and trims, plus a few catalogue details the designer shows.

ALTER TABLE lining ADD COLUMN brand varchar(80);
ALTER TABLE lining ADD COLUMN collection varchar(120);

ALTER TABLE button_style ADD COLUMN finish varchar(60);
ALTER TABLE button_style ADD COLUMN garment varchar(8) NOT NULL DEFAULT 'SUIT' CHECK (garment IN ('SUIT', 'SHIRT'));

-- What the shop charges to make a garment with a given construction, and how much cloth it uses.
-- The customer's price = cloth/metre x cloth metres + lining/metre x lining metres + buttons + trims + making price.
CREATE TABLE making_price (
    id             uuid           PRIMARY KEY,
    garment        varchar(16)    NOT NULL,
    construction   varchar(16)    NOT NULL,
    making_price   numeric(12, 2) NOT NULL CHECK (making_price >= 0),
    cloth_metres   numeric(4, 2)  NOT NULL CHECK (cloth_metres > 0 AND cloth_metres <= 10),
    lining_metres  numeric(4, 2)  NOT NULL CHECK (lining_metres >= 0 AND lining_metres <= 10),
    description    varchar(600),
    active         boolean        NOT NULL DEFAULT false,
    sort_order     integer        NOT NULL DEFAULT 0,
    created_at     timestamptz    NOT NULL,
    updated_at     timestamptz    NOT NULL,
    version        bigint         NOT NULL DEFAULT 0,
    UNIQUE (garment, construction)
);

-- Thread colours for buttonholes and monograms (and later other finishing trims).
CREATE TABLE finishing_trim (
    id          uuid           PRIMARY KEY,
    kind        varchar(24)    NOT NULL,
    name        varchar(80)    NOT NULL,
    colour      varchar(7)     NOT NULL,
    price       numeric(12, 2) NOT NULL CHECK (price >= 0),
    active      boolean        NOT NULL DEFAULT false,
    sort_order  integer        NOT NULL DEFAULT 0,
    created_at  timestamptz    NOT NULL,
    updated_at  timestamptz    NOT NULL,
    version     bigint         NOT NULL DEFAULT 0,
    UNIQUE (kind, name)
);
