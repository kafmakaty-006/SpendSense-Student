-- Additive Phase 2 migration for existing SpendSense Student MySQL databases.
-- Run once against spendsense_db before starting the upgraded application.
-- This does not alter or delete existing rows.
CREATE TABLE savings_goals (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    name VARCHAR(100) NOT NULL,
    target_amount DECIMAL(12,2) NOT NULL,
    saved_amount DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    target_date DATE NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    INDEX idx_savings_goals_user_created (user_id, created_at),
    CONSTRAINT fk_savings_goals_user FOREIGN KEY (user_id) REFERENCES users (id)
) ENGINE=InnoDB;
