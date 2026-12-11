-- Password reset by email: an account can ask for a six-digit code, sent to its address, and set a
-- new password with it. Applied by Flyway as polleninfo_owner after V2; the polleninfo_app login
-- receives SELECT, INSERT, UPDATE and DELETE on these tables through the owner's default privileges
-- (deploy/postgres/init/01-roles.sh), as on V1's and V2's. Both tables go with their account.

-- At most one live code per account: a new request replaces the previous code, so only the latest
-- one works.
CREATE TABLE password_reset_codes (
    user_id         uuid        PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
    code_hash       bytea       NOT NULL,             -- SHA-256 over user id and code, never the code
    expires_at      timestamptz NOT NULL,
    failed_attempts integer     NOT NULL DEFAULT 0,   -- wrong codes entered; the code is burned at the cap
    created_at      timestamptz NOT NULL
);

-- One row per reset email sent, for the per-account email limits (one per minute, five per 24 hours).
CREATE TABLE password_reset_sends (
    user_id   uuid        NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    sent_at   timestamptz NOT NULL
);

CREATE INDEX password_reset_sends_user ON password_reset_sends(user_id, sent_at);
