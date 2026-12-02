SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS app_user (
    id INT PRIMARY KEY AUTO_INCREMENT,
    name TEXT NOT NULL,
    email VARCHAR(254) UNIQUE,
    password_hash VARCHAR(255),
    monthly_salary DECIMAL(15, 2) NOT NULL DEFAULT 0 CHECK (monthly_salary >= 0),
    monthly_hours DECIMAL(10, 2) NOT NULL DEFAULT 176 CHECK (monthly_hours > 0)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS break_entry (
    id INT PRIMARY KEY AUTO_INCREMENT,
    user_id INT NOT NULL,
    category VARCHAR(64) COLLATE utf8mb4_bin NOT NULL
        CHECK (category IN ('Café', 'Cagada remunerada', 'Conversinha paralela')),
    started_at DATETIME NOT NULL,
    duration_sec INT NOT NULL CHECK (duration_sec > 0),
    calculated_value DECIMAL(15, 2) NOT NULL DEFAULT 0,
    FOREIGN KEY (user_id) REFERENCES app_user(id) ON DELETE CASCADE,
    INDEX idx_break_user_date (user_id, started_at)
) ENGINE=InnoDB;

INSERT INTO app_user (name, email, password_hash, monthly_salary, monthly_hours)
SELECT 'Flávio Kolenez', 'flavio@email.com', 'hash_aqui', 3520.00, 176
WHERE NOT EXISTS (SELECT 1 FROM app_user WHERE email = 'flavio@email.com');
