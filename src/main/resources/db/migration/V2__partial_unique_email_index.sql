-- Drop the unconditional unique constraint created by V1
ALTER TABLE candidates DROP CONSTRAINT IF EXISTS candidates_email_key;

-- Enforce case-insensitive uniqueness only for active (non-deleted) candidates
CREATE UNIQUE INDEX idx_candidates_active_email
    ON candidates (LOWER(email))
    WHERE deleted = false;
