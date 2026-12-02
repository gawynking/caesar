-- Task development workbench extensions. Safe to run repeatedly.
CREATE TABLE IF NOT EXISTS caesar_task_test_rule (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  task_name VARCHAR(128) NOT NULL,
  rule_code VARCHAR(32) NOT NULL,
  rule_name VARCHAR(128) NOT NULL,
  sql_text MEDIUMTEXT NOT NULL,
  enabled TINYINT NOT NULL DEFAULT 1,
  created_user INT NOT NULL,
  create_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uq_test_rule (task_name, rule_code),
  KEY idx_test_task (task_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS caesar_task_test_user (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  task_name VARCHAR(128) NOT NULL,
  user_id INT NOT NULL,
  create_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uq_test_user (task_name, user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS caesar_dqc_rule (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  task_name VARCHAR(128) NOT NULL,
  rule_name VARCHAR(128) NOT NULL,
  rule_kind VARCHAR(16) NOT NULL COMMENT 'SQL, MOM or YOY',
  sql_text MEDIUMTEXT NOT NULL COMMENT 'Read-only metric SQL; must return a single number',
  baseline_sql MEDIUMTEXT DEFAULT NULL COMMENT 'MOM/YOY comparison-period metric SQL',
  threshold_percent DECIMAL(10,2) DEFAULT NULL COMMENT 'For MOM/YOY relative change',
  alert_user_id INT NOT NULL,
  enabled TINYINT NOT NULL DEFAULT 1,
  last_metric_value DECIMAL(24,6) DEFAULT NULL,
  last_checked_at DATETIME DEFAULT NULL,
  create_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  KEY idx_dqc_task (task_name),
  KEY idx_dqc_enabled (enabled, last_checked_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS caesar_task_sla (
  task_name VARCHAR(128) NOT NULL PRIMARY KEY,
  priority TINYINT NOT NULL DEFAULT 2 COMMENT '1 low, 2 medium, 3 high',
  max_delay_minutes INT NOT NULL DEFAULT 60,
  alert_user_id INT NOT NULL,
  enabled TINYINT NOT NULL DEFAULT 1,
  last_alert_at DATETIME DEFAULT NULL,
  create_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS caesar_task_alert_event (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  task_name VARCHAR(128) NOT NULL,
  source_type VARCHAR(8) NOT NULL COMMENT 'DQC or SLA',
  source_id BIGINT DEFAULT NULL,
  alert_user_id INT NOT NULL,
  severity VARCHAR(16) NOT NULL DEFAULT 'warning',
  message VARCHAR(1024) NOT NULL,
  status VARCHAR(16) NOT NULL DEFAULT 'open',
  create_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_alert_task_time (task_name, create_time),
  KEY idx_alert_owner_status (alert_user_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

-- Existing local installations may already have created these tables with MySQL 8's default collation.
ALTER TABLE caesar_task_test_rule CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
ALTER TABLE caesar_task_test_user CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
ALTER TABLE caesar_dqc_rule CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
ALTER TABLE caesar_task_sla CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
ALTER TABLE caesar_task_alert_event CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
