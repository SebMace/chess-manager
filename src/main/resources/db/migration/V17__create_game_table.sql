-- A kept game is its PGN: no club, no user, and no column to search on until a use case asks (ADR 0034).
CREATE TABLE game (
    id  uuid PRIMARY KEY,
    pgn text NOT NULL
);
