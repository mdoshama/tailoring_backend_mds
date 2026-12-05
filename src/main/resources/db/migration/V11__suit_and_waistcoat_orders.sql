-- Suits, three-piece suits and waistcoats can be designed and ordered online.
-- They use the suitings, linings, buttons and piping already in the catalogue, so only their measurements are new.
-- A suit is measured as a jacket and as trousers (the trousers' seat is the jacket's hip, asked once); a three-piece
-- adds the waistcoat's length. Staff can reword any of them, add a picture, or switch one off (Admin > Measurements).
-- Before these can be ordered, staff add making prices (Admin > Making prices): Suit and Three-piece suit for each
-- construction offered (about 3.5 m and 4.3 m of cloth), and Waistcoat with "Standard" (about 0.8 m of cloth, 0.6 m of lining).

-- A suit takes the jacket's seven measurements as they stand today...
INSERT INTO measurement_definition (id, garment, code, name, instructions, tip, min_cm, max_cm, image_id, required, active, sort_order, created_at, updated_at)
SELECT gen_random_uuid(), g.garment, m.code, m.name, m.instructions, m.tip, m.min_cm, m.max_cm, m.image_id, m.required, m.active, m.sort_order, now(), now()
FROM measurement_definition m
CROSS JOIN (VALUES ('SUIT'), ('THREE_PIECE')) AS g (garment)
WHERE m.garment = 'JACKET';

-- ...and the trousers' own, after them.
INSERT INTO measurement_definition (id, garment, code, name, instructions, tip, min_cm, max_cm, image_id, required, active, sort_order, created_at, updated_at)
SELECT gen_random_uuid(), g.garment, m.code, CASE m.code WHEN 'trouser_waist' THEN 'Trouser waist' ELSE m.name END,
       m.instructions, m.tip, m.min_cm, m.max_cm, m.image_id, m.required, m.active, 100 + m.sort_order, now(), now()
FROM measurement_definition m
CROSS JOIN (VALUES ('SUIT'), ('THREE_PIECE')) AS g (garment)
WHERE m.garment = 'TROUSER' AND m.code <> 'seat';

-- A waistcoat alone is measured round the chest and waist, and for its length.
INSERT INTO measurement_definition (id, garment, code, name, instructions, tip, min_cm, max_cm, image_id, required, active, sort_order, created_at, updated_at)
SELECT gen_random_uuid(), 'WAISTCOAT', m.code, m.name, m.instructions, m.tip, m.min_cm, m.max_cm, m.image_id, m.required, m.active, m.sort_order, now(), now()
FROM measurement_definition m
WHERE m.garment = 'JACKET' AND m.code IN ('chest', 'waist');

INSERT INTO measurement_definition (id, garment, code, name, instructions, tip, min_cm, max_cm, required, active, sort_order, created_at, updated_at)
SELECT gen_random_uuid(), g.garment, 'waistcoat_length', 'Waistcoat length',
       'Measure from the side of your neck, where a shirt collar sits on your shoulder, straight down the front to where you want the waistcoat to end. It must cover the waistband of your trousers: about 3 cm below the top of them.',
       'Wear the trousers you will wear with it, at the height you wear them.', 45.0, 85.0, true, true, 200, now(), now()
FROM (VALUES ('WAISTCOAT'), ('THREE_PIECE')) AS g (garment);
