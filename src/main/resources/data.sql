-- IoT Security Hackathon - Initial Data Setup
-- Minimal setup with only admin user for clean demo

-- Insert admin user (password: admin123)
INSERT INTO users (username, email, password, full_name, role, is_enabled, is_account_non_expired, is_account_non_locked, is_credentials_non_expired, failed_login_attempts, created_at, updated_at)
VALUES
    ('admin', 'admin@iotsecurity.com', '$2a$10$BJCmhpEuGkx9pI2eX8be/eHuANshEUG839KW.S1Wmw7ZNP79tR70O', 'System Administrator', 'ADMIN', true, true, true, true, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- Clean start - no devices, events, or alerts
-- All data will be created during the demou