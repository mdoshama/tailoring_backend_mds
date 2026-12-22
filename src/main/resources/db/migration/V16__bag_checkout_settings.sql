-- A bag of several garments checked out as one order, with a delivery charge and sales tax the shop sets.

-- The shop's checkout settings. There is exactly one row: staff change its figures, never add rows.
CREATE TABLE shop_settings (
    id               uuid           PRIMARY KEY,
    -- A flat charge added to every order; 0 means delivery is free.
    delivery_charge  numeric(12, 2) NOT NULL DEFAULT 0 CHECK (delivery_charge >= 0),
    -- Sales tax as a percentage of the garments (not of delivery); 0 means none is charged.
    tax_rate_percent numeric(6, 3)  NOT NULL DEFAULT 0 CHECK (tax_rate_percent >= 0 AND tax_rate_percent <= 30),
    -- Where a notice of every new order is emailed; empty means none is sent.
    order_email      varchar(254),
    created_at       timestamptz    NOT NULL,
    updated_at       timestamptz    NOT NULL,
    version          bigint         NOT NULL DEFAULT 0
);
INSERT INTO shop_settings (id, delivery_charge, tax_rate_percent, order_email, created_at, updated_at, version)
VALUES (gen_random_uuid(), 0, 0, NULL, now(), now(), 0);

-- The tax rate an order was placed at, so its bill can be shown and re-added later whatever the shop's rate is by then.
-- Empty on orders placed before this, and on card orders, whose tax is worked out by the payment provider.
ALTER TABLE customer_order ADD COLUMN tax_rate_percent numeric(6, 3);
