-- Photos kept in Cloudinary, and a sliding banner on the home page.

-- Where a photo is kept in Cloudinary. NULL while it is still in the uploads folder.
ALTER TABLE media ADD COLUMN cloud_public_id varchar(200);
ALTER TABLE media ADD COLUMN cloud_version   bigint;

-- A new home page layout: SLIDE, one picture of the sliding banner at the top.
-- The old rule was created without a name, so it is found by what it checks.
DO $$
DECLARE rule record;
BEGIN
    FOR rule IN
        SELECT conname FROM pg_constraint
        WHERE conrelid = 'home_section'::regclass AND contype = 'c' AND pg_get_constraintdef(oid) LIKE '%layout%'
    LOOP
        EXECUTE format('ALTER TABLE home_section DROP CONSTRAINT %I', rule.conname);
    END LOOP;
END $$;
ALTER TABLE home_section ADD CONSTRAINT home_section_layout_check
    CHECK (layout IN ('HERO', 'FULL', 'SPLIT', 'TILE', 'SLIDE'));
