-- Sign-in sessions kept in the database, so staff and customers stay signed in across a server restart or a new
-- release, and for as long as the shop decides rather than 30 idle minutes.
-- The browser holds a random token in an HttpOnly cookie; only its SHA-256 hash is stored here, so reading this
-- table does not let anyone sign in.
CREATE TABLE auth_session (
    id           uuid         PRIMARY KEY,
    token_hash   varchar(64)  NOT NULL UNIQUE,
    -- STAFF: subject_id is an admin_user. CUSTOMER: subject_id is a customer.
    kind         varchar(16)  NOT NULL CHECK (kind IN ('STAFF', 'CUSTOMER')),
    subject_id   uuid         NOT NULL,
    created_at   timestamptz  NOT NULL,
    last_seen_at timestamptz  NOT NULL,
    -- For the person looking at where they are signed in; never used to decide anything.
    user_agent   varchar(255),
    ip_address   varchar(64)
);
CREATE INDEX auth_session_subject_idx ON auth_session (kind, subject_id);
CREATE INDEX auth_session_last_seen_idx ON auth_session (last_seen_at);
