CREATE TABLE IF NOT EXISTS parties (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    name         VARCHAR(255) NOT NULL,
    abbreviation VARCHAR(20)  NOT NULL,
    color_hex    VARCHAR(7)   NOT NULL DEFAULT '#808080',
    created_at   TIMESTAMP    DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uq_party_abbreviation (abbreviation)
);

CREATE TABLE IF NOT EXISTS states (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    name       VARCHAR(255) NOT NULL,
    code       VARCHAR(10)  NOT NULL,
    created_at TIMESTAMP    DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uq_state_code (code)
);

CREATE TABLE IF NOT EXISTS constituencies (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    name         VARCHAR(255) NOT NULL,
    state_id     BIGINT       NOT NULL,
    year         INT          NOT NULL DEFAULT 2024,
    total_voters BIGINT       DEFAULT 0,
    votes_cast   BIGINT       DEFAULT 0,
    status       ENUM('PENDING','COUNTING','DECLARED') NOT NULL DEFAULT 'PENDING',
    created_at   TIMESTAMP    DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (state_id) REFERENCES states(id) ON DELETE CASCADE,
    UNIQUE KEY uq_constituency_year (name, year),
    INDEX idx_con_state  (state_id),
    INDEX idx_con_year   (year),
    INDEX idx_con_status (status)
);

CREATE TABLE IF NOT EXISTS candidates (
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    name             VARCHAR(255) NOT NULL,
    party_id         BIGINT       NOT NULL,
    constituency_id  BIGINT       NOT NULL,
    vote_count       BIGINT       DEFAULT 0,
    is_winner        TINYINT(1)   NOT NULL DEFAULT 0,
    margin           BIGINT       DEFAULT 0,
    created_at       TIMESTAMP    DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (party_id)        REFERENCES parties(id)        ON DELETE CASCADE,
    FOREIGN KEY (constituency_id) REFERENCES constituencies(id) ON DELETE CASCADE,
    INDEX idx_cand_party        (party_id),
    INDEX idx_cand_constituency (constituency_id),
    INDEX idx_cand_winner       (is_winner),
    INDEX idx_cand_margin       (margin)
);

CREATE TABLE IF NOT EXISTS app_users (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    username   VARCHAR(100) NOT NULL,
    password   VARCHAR(255) NOT NULL,
    role       ENUM('VIEWER','ADMIN') NOT NULL DEFAULT 'VIEWER',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uq_username (username)
);
