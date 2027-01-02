-- What a person signs in with: never the password, only its hash (ADR 0047).
CREATE TABLE account (
    id            uuid PRIMARY KEY,
    username      text NOT NULL UNIQUE,
    password_hash text NOT NULL
);
