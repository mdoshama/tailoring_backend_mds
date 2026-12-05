-- Trousers can be designed and ordered online.
-- They are cut from suitings and fastened with suit buttons, so the catalogue needs nothing new:
-- only the measurements a trouser cutter asks for. Staff can reword them, add a picture, or switch any of them off
-- (Admin > Measurements). Before trousers can be ordered, staff also add a making price for Trouser with the
-- construction "Standard" (Admin > Making prices): about 1.4 m of cloth and no lining.
INSERT INTO measurement_definition (id, garment, code, name, instructions, tip, min_cm, max_cm, required, active, sort_order, created_at, updated_at)
VALUES
    (gen_random_uuid(), 'TROUSER', 'trouser_waist', 'Waist',
     'Measure around your body where you want the top of your trousers to sit: on your hip bones for a mid rise, level with your navel for a high rise. Keep the tape level and snug, not tight.',
     'Stand relaxed. Do not hold your stomach in, and do not measure over a belt.', 55.0, 170.0, true, true, 10, now(), now()),
    (gen_random_uuid(), 'TROUSER', 'seat', 'Seat',
     'Stand with your feet together. Measure around the fullest part of your seat, keeping the tape level.',
     'Empty your pockets first.', 70.0, 170.0, true, true, 20, now(), now()),
    (gen_random_uuid(), 'TROUSER', 'thigh', 'Thigh',
     'Measure around the fullest part of one thigh, just below where your legs meet. Keep the tape level and close, with room for one finger.',
     'Stand with your weight on both feet.', 35.0, 100.0, true, true, 30, now(), now()),
    (gen_random_uuid(), 'TROUSER', 'knee', 'Knee',
     'Measure around your knee, over the kneecap, with your leg straight.',
     'Your tailor adds the room the cut needs: give the measurement of your leg.', 28.0, 70.0, true, true, 40, now(), now()),
    (gen_random_uuid(), 'TROUSER', 'leg_opening', 'Trouser bottom',
     'If you know how wide you like the bottom of your trousers, lay a pair you like flat, measure straight across the hem and double it. Leave this empty and your tailor sets it from the fit you chose.',
     'Most tailored trousers are between 36 and 44 cm (14 to 17 in) round the bottom.', 28.0, 70.0, false, true, 50, now(), now()),
    (gen_random_uuid(), 'TROUSER', 'rise', 'Rise',
     'Hold the tape at the front where the top of your trousers will sit, pass it between your legs, and bring it up to the same height at the back. Keep it close, not tight.',
     'This decides how high the trousers sit and how they feel when you sit down.', 45.0, 110.0, true, true, 60, now(), now()),
    (gen_random_uuid(), 'TROUSER', 'inseam', 'Inside leg',
     'Stand straight without shoes. Measure down the inside of your leg, from the very top of the leg to the floor.',
     'Ask someone to help, and tell your tailor in the note how long you like your trousers on the shoe.', 55.0, 105.0, true, true, 70, now(), now()),
    (gen_random_uuid(), 'TROUSER', 'outseam', 'Outside leg',
     'Stand straight without shoes. Measure down the outside of your leg, from where the top of your trousers will sit to the floor.',
     'Ask someone to help: bending to look changes the result.', 80.0, 135.0, true, true, 80, now(), now());
