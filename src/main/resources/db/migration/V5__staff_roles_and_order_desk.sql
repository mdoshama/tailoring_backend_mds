-- Staff roles, who is working on each order, and a history of everything that happens to an order.

-- ADMIN runs the shop: catalogue, prices, staff accounts and every order.
-- TAILOR works the order desk: sees orders, moves them on and writes workshop notes.
ALTER TABLE admin_user ADD COLUMN role varchar(16) NOT NULL DEFAULT 'ADMIN' CHECK (role IN ('ADMIN', 'TAILOR'));
ALTER TABLE admin_user ADD COLUMN last_login_at timestamptz;

ALTER TABLE customer_order ADD COLUMN assigned_to uuid REFERENCES admin_user (id);
CREATE INDEX idx_customer_order_assigned ON customer_order (assigned_to, status);

-- One row per thing that happened: placed, changed by the customer, moved to a step, assigned, a note.
-- Rows are only ever added, so this is also the record of who did what.
CREATE TABLE order_event (
    id          uuid         PRIMARY KEY,
    order_id    uuid         NOT NULL REFERENCES customer_order (id) ON DELETE CASCADE,
    kind        varchar(24)  NOT NULL,
    actor_id    uuid,                         -- the staff member; empty when the customer did it
    actor_name  varchar(120) NOT NULL,
    from_status varchar(20),
    to_status   varchar(20),
    message     varchar(1000),
    created_at  timestamptz  NOT NULL,
    updated_at  timestamptz  NOT NULL,
    version     bigint       NOT NULL DEFAULT 0
);
CREATE INDEX idx_order_event_order ON order_event (order_id, created_at);

-- Orders placed before this history existed start with their "placed" entry.
INSERT INTO order_event (id, order_id, kind, actor_name, to_status, created_at, updated_at)
SELECT gen_random_uuid(), id, 'PLACED', contact_name, 'SUBMITTED', placed_at, placed_at
FROM customer_order;

-- The single workshop note becomes the first note in the order's history.
INSERT INTO order_event (id, order_id, kind, actor_name, message, created_at, updated_at)
SELECT gen_random_uuid(), id, 'NOTE', 'Workshop', staff_note, updated_at, updated_at
FROM customer_order
WHERE staff_note IS NOT NULL;

ALTER TABLE customer_order DROP COLUMN staff_note;
