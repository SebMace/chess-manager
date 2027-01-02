-- A player sees and changes their own games only (ADR 0047). The games kept before have no owner: they stay,
-- out of sight, until the administrator gives them to an account (deploy/attach-games.sh).
ALTER TABLE game ADD COLUMN owner_id uuid;
