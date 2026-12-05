-- The customer home page, written by staff: each row is one section with its words, buttons and picture.
-- While the table is empty the site shows its built-in home page.
CREATE TABLE home_section (
    id              uuid          PRIMARY KEY,
    layout          varchar(8)    NOT NULL CHECK (layout IN ('HERO', 'FULL', 'SPLIT', 'TILE')),
    eyebrow         varchar(60),
    title           varchar(90)   NOT NULL,
    body            varchar(300),
    primary_label   varchar(40),
    primary_link    varchar(200),
    secondary_label varchar(40),
    secondary_link  varchar(200),
    image_id        uuid          REFERENCES media (id),
    image_alt       varchar(160),
    text_colour     varchar(8)    NOT NULL DEFAULT 'DARK' CHECK (text_colour IN ('DARK', 'LIGHT')),
    active          boolean       NOT NULL DEFAULT false,
    sort_order      integer       NOT NULL DEFAULT 0,
    created_at      timestamptz   NOT NULL,
    updated_at      timestamptz   NOT NULL,
    version         bigint        NOT NULL DEFAULT 0
);
CREATE INDEX idx_home_section_order ON home_section (active, sort_order);
