-- Default admin: admin / admin123 (BCrypt hash)
INSERT IGNORE INTO app_users (username, password, role)
VALUES ('admin', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'ADMIN');

-- Default viewer: viewer / viewer123
INSERT IGNORE INTO app_users (username, password, role)
VALUES ('viewer', '$2a$10$GRLdNijSQMUvl/au9ofL.eDwmoohzzS7.rmNSJZ.0FxO/BTk2YjWW', 'VIEWER');
