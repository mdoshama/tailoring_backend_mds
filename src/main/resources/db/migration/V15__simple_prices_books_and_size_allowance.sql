-- One making charge per garment, canvas priced on its own, and stock described by number, book and description.

-- What the shop charges to make each garment, and the cloth and lining a regular size takes.
-- There is exactly one row per garment: staff change its figures, they never add or delete rows.
CREATE TABLE garment_price (
    id             uuid           PRIMARY KEY,
    garment        varchar(16)    NOT NULL UNIQUE,
    making_price   numeric(12, 2) NOT NULL CHECK (making_price >= 0),
    cloth_metres   numeric(4, 2)  NOT NULL CHECK (cloth_metres > 0 AND cloth_metres <= 10),
    lining_metres  numeric(4, 2)  NOT NULL CHECK (lining_metres >= 0 AND lining_metres <= 10),
    active         boolean        NOT NULL DEFAULT false,
    created_at     timestamptz    NOT NULL,
    updated_at     timestamptz    NOT NULL,
    version        bigint         NOT NULL DEFAULT 0
);

-- What each canvas adds to the making charge of a jacket, a suit or a three-piece suit. One row per canvas.
CREATE TABLE canvas_price (
    id            uuid           PRIMARY KEY,
    construction  varchar(16)    NOT NULL UNIQUE CHECK (construction IN ('FUSED', 'HALF_CANVAS', 'FULL_CANVAS')),
    price         numeric(12, 2) NOT NULL CHECK (price >= 0),
    active        boolean        NOT NULL DEFAULT false,
    created_at    timestamptz    NOT NULL,
    updated_at    timestamptz    NOT NULL,
    version       bigint         NOT NULL DEFAULT 0
);

-- Carried over from the old making prices (one per garment and construction):
-- the making charge is the lowest the garment had, so the cheapest canvas adds nothing and the others add the difference.
-- Cloth for a regular size is now 2.25 m for a jacket, 3.5 m for a suit, 1.5 m for trousers and 2.25 m for a shirt;
-- a three-piece suit and a waistcoat keep the figure they had (4.3 m and 0.8 m when they had none).
INSERT INTO garment_price (id, garment, making_price, cloth_metres, lining_metres, active, created_at, updated_at, version)
SELECT gen_random_uuid(), g.garment,
       COALESCE((SELECT min(m.making_price) FROM making_price m WHERE m.garment = g.garment AND m.active),
                (SELECT min(m.making_price) FROM making_price m WHERE m.garment = g.garment), 0),
       CASE WHEN g.keep_cloth
            THEN COALESCE((SELECT max(m.cloth_metres) FROM making_price m WHERE m.garment = g.garment), g.cloth)
            ELSE g.cloth END,
       CASE WHEN g.lining = 0 THEN 0
            ELSE COALESCE((SELECT max(m.lining_metres) FROM making_price m WHERE m.garment = g.garment),
                          (SELECT max(m.lining_metres) FROM making_price m WHERE m.garment = 'JACKET') + g.lining_over_jacket,
                          g.lining) END,
       EXISTS (SELECT 1 FROM making_price m WHERE m.garment = g.garment AND m.active),
       now(), now(), 0
FROM (VALUES
          ('JACKET',      2.25, false, 1.50, 0.00),
          ('SUIT',        3.50, false, 1.50, 0.00),
          ('THREE_PIECE', 4.30, true,  2.10, 0.60),
          ('TROUSER',     1.50, false, 0.00, 0.00),
          ('WAISTCOAT',   0.80, true,  0.60, NULL),
          ('SHIRT',       2.25, false, 0.00, 0.00)
     ) AS g(garment, cloth, keep_cloth, lining, lining_over_jacket);

INSERT INTO canvas_price (id, construction, price, active, created_at, updated_at, version)
SELECT gen_random_uuid(), c.construction,
       -- A canvas that was switched off and cheaper than the cheapest live one would come out negative: it starts at nothing.
       GREATEST(COALESCE((SELECT m.making_price FROM making_price m WHERE m.garment = 'JACKET' AND m.construction = c.construction)
                    - (SELECT min(m.making_price) FROM making_price m WHERE m.garment = 'JACKET' AND m.active), 0), 0),
       EXISTS (SELECT 1 FROM making_price m WHERE m.construction = c.construction AND m.active),
       now(), now(), 0
FROM (VALUES ('FUSED'), ('HALF_CANVAS'), ('FULL_CANVAS')) AS c(construction);

-- The old table is no longer read. It is kept, untouched, as a record of the prices before this change.
COMMENT ON TABLE making_price IS 'Retired by V15: replaced by garment_price and canvas_price. No longer read.';

-- Cloths, linings and buttons are entered by number, book, description and price. The technical details are optional.
ALTER TABLE fabric ALTER COLUMN composition DROP NOT NULL;
ALTER TABLE fabric ALTER COLUMN weight_gsm DROP NOT NULL;
ALTER TABLE fabric ALTER COLUMN weave DROP NOT NULL;
ALTER TABLE fabric ALTER COLUMN season DROP NOT NULL;
ALTER TABLE lining ALTER COLUMN material DROP NOT NULL;
ALTER TABLE lining ALTER COLUMN quality DROP NOT NULL;
ALTER TABLE lining ALTER COLUMN pattern DROP NOT NULL;
ALTER TABLE button_style ALTER COLUMN material DROP NOT NULL;
ALTER TABLE button_style ALTER COLUMN size_ligne DROP NOT NULL;
-- The book a button card comes from, as cloths and linings have.
ALTER TABLE button_style ADD COLUMN collection varchar(120);
