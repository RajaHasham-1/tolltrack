-- MySQL 8 schema for TollTrack. Transaction IDs are application-generated UUID strings (36 chars).
CREATE DATABASE IF NOT EXISTS tolltrack CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE tolltrack;

CREATE TABLE IF NOT EXISTS users (
  user_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  username VARCHAR(80) NOT NULL,
  password_hash VARCHAR(255) NOT NULL,
  full_name VARCHAR(160) NOT NULL,
  role ENUM('OPERATOR','ADMIN') NOT NULL,
  active BOOLEAN NOT NULL DEFAULT TRUE,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (user_id), UNIQUE KEY uq_users_username (username), KEY ix_users_role_active (role, active)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS vehicle_categories (
  category_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  name VARCHAR(80) NOT NULL,
  PRIMARY KEY (category_id), UNIQUE KEY uq_vehicle_categories_name (name)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS toll_rates (
  rate_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  category_id BIGINT UNSIGNED NOT NULL,
  amount DECIMAL(12,2) NOT NULL,
  last_updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (rate_id), UNIQUE KEY uq_toll_rates_category (category_id),
  CONSTRAINT ck_toll_rates_amount CHECK (amount >= 0),
  CONSTRAINT fk_toll_rates_category FOREIGN KEY (category_id) REFERENCES vehicle_categories(category_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS shift_sessions (
  shift_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  operator_id BIGINT UNSIGNED NOT NULL,
  started_at DATETIME NOT NULL,
  ended_at DATETIME NULL,
  status ENUM('ACTIVE','ENDED') NOT NULL DEFAULT 'ACTIVE',
  active_operator_id BIGINT UNSIGNED GENERATED ALWAYS AS (CASE WHEN status = 'ACTIVE' THEN operator_id ELSE NULL END) STORED,
  PRIMARY KEY (shift_id), UNIQUE KEY uq_one_active_shift_per_operator (active_operator_id),
  KEY ix_shift_operator_started (operator_id, started_at), KEY ix_shift_status (status),
  CONSTRAINT fk_shift_operator FOREIGN KEY (operator_id) REFERENCES users(user_id),
  CONSTRAINT ck_shift_end_time CHECK ((status = 'ACTIVE' AND ended_at IS NULL) OR (status = 'ENDED' AND ended_at IS NOT NULL))
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS transactions (
  transaction_id CHAR(36) NOT NULL,
  vehicle_registration VARCHAR(20) NOT NULL,
  category_id BIGINT UNSIGNED NOT NULL,
  occurred_at DATETIME NOT NULL,
  toll_fee DECIMAL(12,2) NOT NULL,
  payment_mode ENUM('CASH','CARD','ETAG','OTHER') NOT NULL DEFAULT 'CASH',
  operator_id BIGINT UNSIGNED NOT NULL,
  shift_id BIGINT UNSIGNED NOT NULL,
  PRIMARY KEY (transaction_id),
  KEY ix_transactions_timestamp (occurred_at),
  KEY ix_transactions_registration (vehicle_registration),
  KEY ix_transactions_category (category_id),
  KEY ix_transactions_shift (shift_id),
  KEY ix_transactions_operator_timestamp (operator_id, occurred_at),
  CONSTRAINT ck_transactions_fee CHECK (toll_fee >= 0),
  CONSTRAINT fk_transactions_category FOREIGN KEY (category_id) REFERENCES vehicle_categories(category_id),
  CONSTRAINT fk_transactions_operator FOREIGN KEY (operator_id) REFERENCES users(user_id),
  CONSTRAINT fk_transactions_shift FOREIGN KEY (shift_id) REFERENCES shift_sessions(shift_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS shift_summaries (
  summary_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  shift_id BIGINT UNSIGNED NOT NULL,
  total_vehicles INT UNSIGNED NOT NULL,
  total_revenue DECIMAL(12,2) NOT NULL,
  expected_cash DECIMAL(12,2) NOT NULL,
  physical_cash DECIMAL(12,2) NOT NULL,
  discrepancy DECIMAL(12,2) NOT NULL,
  reconciliation_status ENUM('MATCHED','DISCREPANCY') NOT NULL,
  created_at DATETIME NOT NULL,
  PRIMARY KEY (summary_id), UNIQUE KEY uq_shift_summary_shift (shift_id),
  CONSTRAINT ck_shift_summary_money CHECK (total_revenue >= 0 AND expected_cash >= 0 AND physical_cash >= 0),
  CONSTRAINT ck_shift_summary_discrepancy CHECK (discrepancy = physical_cash - expected_cash),
  CONSTRAINT ck_shift_summary_status CHECK ((physical_cash = expected_cash AND reconciliation_status = 'MATCHED') OR (physical_cash <> expected_cash AND reconciliation_status = 'DISCREPANCY')),
  CONSTRAINT fk_shift_summary_shift FOREIGN KEY (shift_id) REFERENCES shift_sessions(shift_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS audit_logs (
  audit_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  actor_id BIGINT UNSIGNED NULL,
  action VARCHAR(80) NOT NULL,
  target_entity VARCHAR(100) NOT NULL,
  details TEXT NULL,
  occurred_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (audit_id), KEY ix_audit_time (occurred_at), KEY ix_audit_action_time (action, occurred_at), KEY ix_audit_actor_time (actor_id, occurred_at), KEY ix_audit_target_time (target_entity, occurred_at),
  CONSTRAINT fk_audit_actor FOREIGN KEY (actor_id) REFERENCES users(user_id) ON DELETE SET NULL
) ENGINE=InnoDB;
