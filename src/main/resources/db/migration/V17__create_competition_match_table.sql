CREATE TABLE competition_match (
    id               UUID    PRIMARY KEY,
    competition_id   UUID    NOT NULL REFERENCES competition (id),
    round_number     INTEGER NOT NULL CHECK (round_number >= 1),
    match_date       DATE    NOT NULL,
    home_club_id     UUID    NOT NULL,
    home_team_number INTEGER NOT NULL CHECK (home_team_number >= 1),
    away_club_id     UUID    NOT NULL,
    away_team_number INTEGER NOT NULL CHECK (away_team_number >= 1)
);
