-- Measurement guides per garment (managed by staff) and customer orders.
-- Nothing here is jacket-specific: a new garment is new rows, not new tables.

-- One body measurement a customer is asked for, with the guidance shown beside it.
CREATE TABLE measurement_definition (
    id           uuid          PRIMARY KEY,
    garment      varchar(16)   NOT NULL,
    code         varchar(40)   NOT NULL,          -- stable key, e.g. chest, sleeve_length
    name         varchar(80)   NOT NULL,
    instructions varchar(600)  NOT NULL,          -- how to take it, shown to the customer
    tip          varchar(300),
    min_cm       numeric(6, 1) NOT NULL CHECK (min_cm > 0),
    max_cm       numeric(6, 1) NOT NULL,
    image_id     uuid          REFERENCES media (id),
    required     boolean       NOT NULL DEFAULT true,
    active       boolean       NOT NULL DEFAULT false,
    sort_order   integer       NOT NULL DEFAULT 0,
    created_at   timestamptz   NOT NULL,
    updated_at   timestamptz   NOT NULL,
    version      bigint        NOT NULL DEFAULT 0,
    UNIQUE (garment, code),
    CHECK (max_cm > min_cm)
);

-- The seven jacket measurements. Staff can reword them, add a picture, or switch any of them off.
INSERT INTO measurement_definition (id, garment, code, name, instructions, tip, min_cm, max_cm, required, active, sort_order, created_at, updated_at)
VALUES
    (gen_random_uuid(), 'JACKET', 'jacket_length', 'Jacket length',
     'Stand straight and look ahead. Measure down the centre of your back, from the bone at the base of your neck to where you want the jacket to end. A classic jacket ends where your seat begins to curve under.',
     'Ask someone to help: looking down changes the result.', 55.0, 100.0, true, true, 10, now(), now()),
    (gen_random_uuid(), 'JACKET', 'chest', 'Chest',
     'Wrap the tape under your arms and around the fullest part of your chest, over the shoulder blades. Keep it level all the way round and snug, not tight.',
     'Breathe normally with your arms relaxed at your sides.', 70.0, 170.0, true, true, 20, now(), now()),
    (gen_random_uuid(), 'JACKET', 'waist', 'Waist',
     'Measure around your natural waist, level with your navel. Keep the tape level and leave room for one finger behind it.',
     'Stand relaxed. Do not hold your stomach in.', 55.0, 170.0, true, true, 30, now(), now()),
    (gen_random_uuid(), 'JACKET', 'hip', 'Hip',
     'Stand with your feet together. Measure around the fullest part of your seat, keeping the tape level.',
     'Empty your pockets first.', 70.0, 170.0, true, true, 40, now(), now()),
    (gen_random_uuid(), 'JACKET', 'shoulder', 'Shoulder',
     'Measure across your back from the bony point of one shoulder to the bony point of the other, letting the tape follow the curve of your upper back.',
     'This one needs a helper to be accurate.', 34.0, 62.0, true, true, 50, now(), now()),
    (gen_random_uuid(), 'JACKET', 'sleeve_length', 'Sleeve length',
     'Let your arm hang relaxed with a slight bend. Measure from the bony point of your shoulder, down the outside of your arm, to your wrist bone.',
     'Measure the arm you write with.', 45.0, 80.0, true, true, 60, now(), now()),
    (gen_random_uuid(), 'JACKET', 'neck', 'Neck',
     'Measure around the base of your neck, where a shirt collar sits. Keep one finger between the tape and your neck.',
     NULL, 30.0, 55.0, true, true, 70, now(), now());

-- Order numbers customers can read out over the phone: MDS-1001, MDS-1002, ...
CREATE SEQUENCE customer_order_number_seq START WITH 1001;

CREATE TABLE customer_order (
    id               uuid           PRIMARY KEY,
    order_number     varchar(20)    NOT NULL UNIQUE,
    customer_id      uuid           NOT NULL REFERENCES customer (id),
    status           varchar(20)    NOT NULL,
    currency         varchar(3)     NOT NULL,
    total            numeric(12, 2) NOT NULL CHECK (total >= 0),
    -- Contact and delivery details as given with this order (the account may change later).
    contact_name     varchar(120)   NOT NULL,
    contact_email    varchar(254)   NOT NULL,
    contact_phone    varchar(32)    NOT NULL,
    ship_line1       varchar(120)   NOT NULL,
    ship_line2       varchar(120),
    ship_city        varchar(80)    NOT NULL,
    ship_region      varchar(80)    NOT NULL,
    ship_postal_code varchar(16)    NOT NULL,
    ship_country     varchar(2)     NOT NULL,
    customer_note    varchar(1000),
    staff_note       varchar(1000),
    placed_at        timestamptz    NOT NULL,
    created_at       timestamptz    NOT NULL,
    updated_at       timestamptz    NOT NULL,
    version          bigint         NOT NULL DEFAULT 0
);
CREATE INDEX idx_customer_order_customer ON customer_order (customer_id, placed_at DESC);
CREATE INDEX idx_customer_order_status ON customer_order (status, placed_at DESC);

-- One garment in an order. Everything about it is a snapshot taken when the order was placed,
-- so later changes to stock or prices never alter an existing order.
CREATE TABLE order_item (
    id               uuid           PRIMARY KEY,
    order_id         uuid           NOT NULL REFERENCES customer_order (id) ON DELETE CASCADE,
    line_no          integer        NOT NULL,
    garment          varchar(16)    NOT NULL,
    title            varchar(200)   NOT NULL,
    measurement_mode varchar(12)    NOT NULL,
    measurement_unit varchar(4)     NOT NULL,
    total            numeric(12, 2) NOT NULL CHECK (total >= 0),
    created_at       timestamptz    NOT NULL,
    updated_at       timestamptz    NOT NULL,
    version          bigint         NOT NULL DEFAULT 0
);
CREATE INDEX idx_order_item_order ON order_item (order_id);

-- The design: one row per choice (cloth, lapel, pockets...). Works for any garment.
CREATE TABLE order_item_option (
    item_id      uuid         NOT NULL REFERENCES order_item (id) ON DELETE CASCADE,
    line_no      integer      NOT NULL,
    option_key   varchar(40)  NOT NULL,
    option_name  varchar(60)  NOT NULL,
    option_value varchar(80)  NOT NULL,
    value_label  varchar(220) NOT NULL,
    reference_id uuid,                              -- the catalogue item, when the choice is stock
    PRIMARY KEY (item_id, line_no)
);

CREATE TABLE order_item_measurement (
    item_id  uuid          NOT NULL REFERENCES order_item (id) ON DELETE CASCADE,
    line_no  integer       NOT NULL,
    code     varchar(40)   NOT NULL,
    name     varchar(80)   NOT NULL,
    value_cm numeric(6, 1) NOT NULL,
    PRIMARY KEY (item_id, line_no)
);

-- The bill exactly as the customer saw it.
CREATE TABLE order_item_price_line (
    item_id uuid           NOT NULL REFERENCES order_item (id) ON DELETE CASCADE,
    line_no integer        NOT NULL,
    label   varchar(120)   NOT NULL,
    amount  numeric(12, 2) NOT NULL,
    PRIMARY KEY (item_id, line_no)
);
