CREATE TABLE competition_match_board (
    match_id     UUID    NOT NULL REFERENCES competition_match (id),
    board        INTEGER NOT NULL CHECK (board >= 1),
    white_ffe_id TEXT    NOT NULL,
    white_name   TEXT    NOT NULL,
    white_rating INTEGER,
    black_ffe_id TEXT    NOT NULL,
    black_name   TEXT    NOT NULL,
    black_rating INTEGER,
    result       TEXT    NOT NULL CHECK (result IN ('WHITE_WINS', 'DRAW', 'BLACK_WINS')),
    PRIMARY KEY (match_id, board)
);
