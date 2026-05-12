CREATE TABLE IF NOT EXISTS elections (
    id   BIGINT AUTO_INCREMENT PRIMARY KEY,
    year INT          NOT NULL,
    type VARCHAR(50)  NOT NULL,
    UNIQUE KEY uq_election_year_type (year, type)
);

ALTER TABLE candidates
    ADD COLUMN election_id BIGINT NULL,
    ADD CONSTRAINT fk_candidate_election
        FOREIGN KEY (election_id) REFERENCES elections(id) ON DELETE SET NULL,
    ADD INDEX idx_cand_election (election_id);

CREATE TABLE IF NOT EXISTS turnout (
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    constituency_id  BIGINT         NOT NULL,
    election_id      BIGINT         NOT NULL,
    votes_polled     BIGINT         NOT NULL DEFAULT 0,
    turnout_pct      DOUBLE         NOT NULL DEFAULT 0.0,
    FOREIGN KEY (constituency_id) REFERENCES constituencies(id) ON DELETE CASCADE,
    FOREIGN KEY (election_id)     REFERENCES elections(id)      ON DELETE CASCADE,
    UNIQUE KEY uq_turnout_con_election (constituency_id, election_id)
);
