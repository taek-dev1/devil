CREATE TABLE member (
    member_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    google_sub VARCHAR(255) NOT NULL UNIQUE,
    email VARCHAR(255) NOT NULL,
    name VARCHAR(255) NOT NULL,
    profile_image_url TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_login_at TIMESTAMPTZ
);

CREATE TABLE game (
    game_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    game_code VARCHAR(50) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    description TEXT,
    thumbnail_url TEXT,
    display_order INTEGER NOT NULL DEFAULT 0,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_game_display_order CHECK (display_order >= 0)
);

CREATE TABLE game_match (
    match_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    game_id BIGINT NOT NULL,
    play_mode VARCHAR(20) NOT NULL,
    difficulty VARCHAR(20),
    started_at TIMESTAMPTZ NOT NULL,
    ended_at TIMESTAMPTZ NOT NULL,
    end_reason VARCHAR(30) NOT NULL,

    CONSTRAINT fk_game_match_game
        FOREIGN KEY (game_id)
        REFERENCES game (game_id)
        ON DELETE RESTRICT,

    CONSTRAINT chk_game_match_play_mode
        CHECK (play_mode IN ('SINGLE', 'AI', 'PVP')),

    CONSTRAINT chk_game_match_end_reason
        CHECK (end_reason IN ('NORMAL', 'TIMEOUT', 'SURRENDER', 'DISCONNECT', 'CANCELLED')),

    CONSTRAINT chk_game_match_time
        CHECK (ended_at >= started_at)
);

CREATE TABLE match_participant (
    participant_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    match_id BIGINT NOT NULL,
    member_id BIGINT,
    participant_type VARCHAR(20) NOT NULL,
    result VARCHAR(20) NOT NULL,
    score BIGINT,
    rank INTEGER,
    elapsed_time_ms BIGINT,

    CONSTRAINT fk_match_participant_match
        FOREIGN KEY (match_id)
        REFERENCES game_match (match_id)
        ON DELETE CASCADE,

    CONSTRAINT fk_match_participant_member
        FOREIGN KEY (member_id)
        REFERENCES member (member_id)
        ON DELETE RESTRICT,

    CONSTRAINT chk_match_participant_type
        CHECK (
            (participant_type = 'MEMBER' AND member_id IS NOT NULL)
            OR
            (participant_type IN ('GUEST', 'AI') AND member_id IS NULL)
        ),

    CONSTRAINT chk_match_participant_result
        CHECK (result IN (
            'WIN', 'LOSE', 'DRAW',
            'SUCCESS', 'FAILURE', 'COMPLETED', 'VOID'
        )),

    CONSTRAINT chk_match_participant_rank
        CHECK (rank >= 1),

    CONSTRAINT chk_match_participant_elapsed_time
        CHECK (elapsed_time_ms >= 0)
);

CREATE INDEX idx_game_match_game_id
    ON game_match (game_id);

CREATE INDEX idx_match_participant_match_id
    ON match_participant (match_id);

CREATE INDEX idx_match_participant_member_id
    ON match_participant (member_id);