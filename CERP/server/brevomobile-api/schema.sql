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
;

-- player reports (launcher -> admins)
CREATE TABLE IF NOT EXISTS launcher_reports (
  id INT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  account_id INT UNSIGNED NOT NULL,
  reporter_name VARCHAR(24) NOT NULL,
  violator_name VARCHAR(24) NOT NULL,
  rule_violated VARCHAR(60) NOT NULL,
  description TEXT NOT NULL,
  evidence_url VARCHAR(300) NOT NULL,
  server_name VARCHAR(40) NOT NULL DEFAULT '',
  status ENUM('pending','review','accepted','rejected') NOT NULL DEFAULT 'pending',
  verdict VARCHAR(120) NOT NULL DEFAULT '',          -- short result, e.g. "Jail 60 min"
  handled_by VARCHAR(40) NOT NULL DEFAULT '',
  player_unread TINYINT UNSIGNED NOT NULL DEFAULT 0,  -- admin wrote something the player has not opened yet
  admin_unread TINYINT UNSIGNED NOT NULL DEFAULT 1,   -- new report / new player message
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  KEY idx_account (account_id, created_at),
  KEY idx_status (status, updated_at),
  FOREIGN KEY (account_id) REFERENCES launcher_accounts(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS launcher_report_messages (
  id INT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  report_id INT UNSIGNED NOT NULL,
  author ENUM('player','admin','system') NOT NULL,
  author_name VARCHAR(40) NOT NULL DEFAULT '',
  message TEXT NOT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_report (report_id, id),
  FOREIGN KEY (report_id) REFERENCES launcher_reports(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4
