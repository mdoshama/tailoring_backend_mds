-- Card payment for orders, taken in full at checkout through Stripe.

-- An order is now placed in two moments: the design is saved (PENDING_PAYMENT), then it is paid
-- (SUBMITTED and visible to the tailor as work). Orders that existed before stay as they are, unpaid.
ALTER TABLE customer_order ADD COLUMN payment_status varchar(16) NOT NULL DEFAULT 'UNPAID'
    CHECK (payment_status IN ('UNPAID', 'PAID', 'REFUNDED'));

-- total = subtotal + tax + shipping - discount. Tax, delivery and discount are known once the
-- customer has given their address and paid, so until then total equals subtotal.
ALTER TABLE customer_order ADD COLUMN subtotal numeric(12, 2);
UPDATE customer_order SET subtotal = total;
ALTER TABLE customer_order ALTER COLUMN subtotal SET NOT NULL;
ALTER TABLE customer_order ADD COLUMN tax_amount numeric(12, 2) NOT NULL DEFAULT 0 CHECK (tax_amount >= 0);
ALTER TABLE customer_order ADD COLUMN shipping_amount numeric(12, 2) NOT NULL DEFAULT 0 CHECK (shipping_amount >= 0);
ALTER TABLE customer_order ADD COLUMN discount_amount numeric(12, 2) NOT NULL DEFAULT 0 CHECK (discount_amount >= 0);
ALTER TABLE customer_order ADD COLUMN paid_at timestamptz;

-- Stripe's own references. Card numbers never reach this server or this database.
ALTER TABLE customer_order ADD COLUMN stripe_session_id varchar(255);
ALTER TABLE customer_order ADD COLUMN stripe_payment_intent varchar(255);
CREATE UNIQUE INDEX idx_customer_order_stripe_session ON customer_order (stripe_session_id) WHERE stripe_session_id IS NOT NULL;
CREATE INDEX idx_customer_order_stripe_intent ON customer_order (stripe_payment_intent) WHERE stripe_payment_intent IS NOT NULL;

-- The delivery address and phone are now given on the payment page, so they are empty until the order is paid.
ALTER TABLE customer_order ALTER COLUMN contact_phone DROP NOT NULL;
ALTER TABLE customer_order ALTER COLUMN ship_line1 DROP NOT NULL;
ALTER TABLE customer_order ALTER COLUMN ship_city DROP NOT NULL;
ALTER TABLE customer_order ALTER COLUMN ship_region DROP NOT NULL;
ALTER TABLE customer_order ALTER COLUMN ship_postal_code DROP NOT NULL;
ALTER TABLE customer_order ALTER COLUMN ship_country DROP NOT NULL;
