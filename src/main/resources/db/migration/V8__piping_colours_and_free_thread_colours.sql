-- Buttonhole and monogram threads are no longer stock: a customer may ask for any colour, and the order
-- stores the colour itself. The shop's thread lists are therefore removed. Orders already placed keep the
-- thread name that was copied into them.
DELETE FROM finishing_trim WHERE kind IN ('BUTTONHOLE_THREAD', 'MONOGRAM_THREAD');

-- finishing_trim now holds the piping colours the shop stocks (Admin > Piping).
ALTER TABLE finishing_trim ADD CONSTRAINT finishing_trim_kind_check CHECK (kind IN ('PIPING'));
