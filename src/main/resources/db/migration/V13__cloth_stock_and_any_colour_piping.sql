-- Cloth and lining stock in metres, worked out from placed orders; piping in any colour; no hand-set list order.

-- Stock. NULL means the shop does not track this item's stock: it can always be ordered.
-- stock_metres is what was on the shelf, free for new orders, when staff last set it (at stock_counted_at).
-- Metres still free = stock_metres - metres in orders placed since then (unpaid and cancelled orders excluded).
ALTER TABLE fabric ADD COLUMN stock_metres     numeric(8, 2) CHECK (stock_metres >= 0);
ALTER TABLE fabric ADD COLUMN stock_counted_at timestamptz;
ALTER TABLE lining ADD COLUMN stock_metres     numeric(8, 2) CHECK (stock_metres >= 0);
ALTER TABLE lining ADD COLUMN stock_counted_at timestamptz;

-- What each garment ordered takes from stock (already multiplied by the quantity ordered).
-- Orders placed before this migration have none; stock is only counted from the day staff first set it.
ALTER TABLE order_item ADD COLUMN fabric_id     uuid;
ALTER TABLE order_item ADD COLUMN cloth_metres  numeric(8, 2);
ALTER TABLE order_item ADD COLUMN lining_id     uuid;
ALTER TABLE order_item ADD COLUMN lining_metres numeric(8, 2);
CREATE INDEX idx_order_item_fabric ON order_item (fabric_id) WHERE fabric_id IS NOT NULL;
CREATE INDEX idx_order_item_lining ON order_item (lining_id) WHERE lining_id IS NOT NULL;

-- Cloth now takes its colour from its photo; the colour is only a fallback for a cloth with no photo yet.
ALTER TABLE fabric ALTER COLUMN base_colour SET DEFAULT '#808080';

-- Piping is chosen in any colour by the customer and is included in the price. The shop's list is retired.
UPDATE finishing_trim SET active = false;

-- Lists are sorted by name now; staff no longer number them by hand.
UPDATE fabric_brand SET sort_order = 0;
UPDATE fabric SET sort_order = 0;
UPDATE lining SET sort_order = 0;
UPDATE button_style SET sort_order = 0;
UPDATE making_price SET sort_order = 0;
