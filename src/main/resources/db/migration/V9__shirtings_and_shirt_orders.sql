-- Shirts can be designed and ordered online.

-- A cloth is a suiting or a shirting, so the jacket designer and the shirt designer each offer the right cloths.
ALTER TABLE fabric ADD COLUMN cloth_use varchar(12) NOT NULL DEFAULT 'SUITING' CHECK (cloth_use IN ('SUITING', 'SHIRTING'));
-- Shirtings are described by yarn count and ply (for example 100/2), and can be lighter than suitings.
ALTER TABLE fabric ADD COLUMN yarn_count varchar(20);
ALTER TABLE fabric DROP CONSTRAINT IF EXISTS fabric_weight_gsm_check;
ALTER TABLE fabric ADD CONSTRAINT fabric_weight_gsm_check CHECK (weight_gsm BETWEEN 60 AND 800);
CREATE INDEX idx_fabric_cloth_use ON fabric (cloth_use);

-- The nine shirt measurements. Staff can reword them, add a picture, or switch any of them off (Admin > Measurements).
INSERT INTO measurement_definition (id, garment, code, name, instructions, tip, min_cm, max_cm, required, active, sort_order, created_at, updated_at)
VALUES
    (gen_random_uuid(), 'SHIRT', 'neck', 'Neck',
     'Measure around the base of your neck, where a shirt collar sits. Keep one finger between the tape and your neck.',
     'Do not add anything for comfort: your tailor allows for it.', 30.0, 55.0, true, true, 10, now(), now()),
    (gen_random_uuid(), 'SHIRT', 'chest', 'Chest',
     'Wrap the tape under your arms and around the fullest part of your chest, over the shoulder blades. Keep it level all the way round and snug, not tight.',
     'Breathe normally with your arms relaxed at your sides.', 70.0, 170.0, true, true, 20, now(), now()),
    (gen_random_uuid(), 'SHIRT', 'waist', 'Waist',
     'Measure around the fullest part of your stomach, usually level with your navel. Keep the tape level and snug, not tight.',
     'Stand relaxed. Do not hold your stomach in.', 55.0, 170.0, true, true, 30, now(), now()),
    (gen_random_uuid(), 'SHIRT', 'hip', 'Hips',
     'Stand with your feet together. Measure around the fullest part of your seat, keeping the tape level.',
     'Empty your pockets first.', 70.0, 170.0, true, true, 40, now(), now()),
    (gen_random_uuid(), 'SHIRT', 'shoulder', 'Shoulder',
     'Measure across your back from the bony point of one shoulder to the bony point of the other, letting the tape follow the curve of your upper back.',
     'This one needs a helper to be accurate.', 34.0, 62.0, true, true, 50, now(), now()),
    (gen_random_uuid(), 'SHIRT', 'sleeve_length', 'Sleeve length',
     'Let your arm hang relaxed with a slight bend. Measure from the bony point of your shoulder, down the outside of your arm, to where you want the cuff to end: about where your thumb joins your wrist.',
     'Measure the arm you write with. For a short-sleeved shirt your tailor works the sleeve out from this.', 45.0, 80.0, true, true, 60, now(), now()),
    (gen_random_uuid(), 'SHIRT', 'bicep', 'Bicep',
     'Let your arm hang relaxed. Measure around the fullest part of your upper arm.',
     'Do not flex.', 20.0, 60.0, true, true, 70, now(), now()),
    (gen_random_uuid(), 'SHIRT', 'wrist', 'Wrist',
     'Measure around your wrist, over the wrist bone. Keep the tape snug.',
     'If you wear a large watch, tell your tailor in the note so that cuff is cut with room for it.', 12.0, 26.0, true, true, 80, now(), now()),
    (gen_random_uuid(), 'SHIRT', 'shirt_length', 'Shirt length',
     'Stand straight and look ahead. Measure down the centre of your back, from the bone at the base of your neck to where you want the shirt to end. A shirt worn tucked in ends at the bottom of your seat.',
     'Ask someone to help: looking down changes the result.', 55.0, 105.0, true, true, 90, now(), now());
