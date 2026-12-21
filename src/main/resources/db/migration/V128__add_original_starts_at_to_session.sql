ALTER TABLE session
    ADD COLUMN original_starts_at TIMESTAMP NULL;

COMMENT ON COLUMN session.original_starts_at IS 'The start date and time the session was booked for. Not changed when the session is re-arranged. Null for sessions created with the group and sessions booked before this column was added.';
