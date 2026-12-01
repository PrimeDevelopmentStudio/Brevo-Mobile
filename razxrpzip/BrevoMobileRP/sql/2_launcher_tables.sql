-- Run on the BREVOMOBILE database (s321177_endless). The PHP API creates these itself on its first request.
-- BrevoMobile RP launcher database (tables are prefixed so they never collide with the gamemode's own `accounts` table)
CREATE TABLE IF NOT EXISTS launcher_accounts (
  id INT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  email VARCHAR(120) NOT NULL UNIQUE,
  password_hash VARCHAR(255) NOT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS launcher_sessions (
  token_hash CHAR(64) PRIMARY KEY,
  account_id INT UNSIGNED NOT NULL,
  expires_at DATETIME NOT NULL,
  FOREIGN KEY (account_id) REFERENCES launcher_accounts(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS launcher_characters (
  id INT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  account_id INT UNSIGNED NOT NULL,
  slot TINYINT UNSIGNED NOT NULL,
  name VARCHAR(24) NOT NULL UNIQUE,
  gender TINYINT UNSIGNED NOT NULL DEFAULT 1,      -- 1 male, 2 female
  age TINYINT UNSIGNED NOT NULL DEFAULT 20,         -- 15..90
  region TINYINT UNSIGNED NOT NULL DEFAULT 1,       -- 1..10 (9 India, 10 Africa)
  char_key CHAR(24) NOT NULL DEFAULT '',            -- automatic in-game login for this character
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  last_played DATETIME NULL,
  UNIQUE KEY uq_account_slot (account_id, slot),
  FOREIGN KEY (account_id) REFERENCES launcher_accounts(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- one-time tickets: launcher -> game client -> game server
CREATE TABLE IF NOT EXISTS launcher_tickets (
  ticket_hash CHAR(64) PRIMARY KEY,
  character_id INT UNSIGNED NOT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  expires_at DATETIME NOT NULL,
  used_at DATETIME NULL,
  KEY idx_expires (expires_at),
  FOREIGN KEY (character_id) REFERENCES launcher_characters(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS launcher_login_attempts (
  ip VARCHAR(45) NOT NULL,
  at_time DATETIME NOT NULL,
  KEY idx_ip_time (ip, at_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ONLY if you already ran an older version of the API, run what applies:
-- RENAME TABLE accounts TO launcher_accounts, sessions TO launcher_sessions, characters TO launcher_characters, login_attempts TO launcher_login_attempts;
-- ALTER TABLE launcher_characters ADD COLUMN gender TINYINT UNSIGNED NOT NULL DEFAULT 1, ADD COLUMN age TINYINT UNSIGNED NOT NULL DEFAULT 20,
--   ADD COLUMN region TINYINT UNSIGNED NOT NULL DEFAULT 1, ADD COLUMN char_key CHAR(24) NOT NULL DEFAULT '';
