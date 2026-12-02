-- Paying with cash on delivery, next to paying by card.

-- How the customer chose to pay. Empty until they choose, at the end of checkout.
ALTER TABLE customer_order ADD COLUMN payment_method varchar(8) CHECK (payment_method IN ('CARD', 'CASH'));

-- Orders already paid through Stripe were paid by card.
UPDATE customer_order SET payment_method = 'CARD' WHERE stripe_payment_intent IS NOT NULL;
