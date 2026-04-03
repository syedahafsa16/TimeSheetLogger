-- 1. Create the Database
CREATE DATABASE IF NOT EXISTS role_app;
USE role_app;

-- 2. Users Table (Core Table)
CREATE TABLE users (
                       id INT NOT NULL AUTO_INCREMENT,
                       employee_id VARCHAR(20) UNIQUE,
                       full_name VARCHAR(100) NOT NULL,
                       email VARCHAR(100) UNIQUE NOT NULL,
                       password VARCHAR(255) NOT NULL,
                       role ENUM('ADMIN', 'USER') NOT NULL DEFAULT 'USER',
                       join_date DATE,
                       department VARCHAR(50),
                       gender ENUM('Male', 'Female', 'Other'),
                       profile_photo VARCHAR(255),
                       created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                       PRIMARY KEY (id)
);

-- 3. Projects Table
CREATE TABLE projects (
                          id INT NOT NULL AUTO_INCREMENT,
                          employee_id VARCHAR(20),
                          project_name VARCHAR(100),
                          description TEXT,
                          status ENUM('In Progress', 'Completed', 'On Hold') DEFAULT 'In Progress',
                          start_date DATE,
                          end_date DATE,
                          created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                          PRIMARY KEY (id)
);

-- 4. User Projects (Many-to-Many Junction)
CREATE TABLE user_projects (
                               user_id INT NOT NULL,
                               project_id INT NOT NULL,
                               PRIMARY KEY (user_id, project_id),
                               CONSTRAINT fk_up_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
                               CONSTRAINT fk_up_project FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE CASCADE
);

-- 5. Time Logs (For Dashboard Charts)
CREATE TABLE time_logs (
                           id INT NOT NULL AUTO_INCREMENT,
                           employee_id VARCHAR(20),
                           log_date DATE NOT NULL,
                           check_in TIMESTAMP NOT NULL,
                           check_out TIMESTAMP NOT NULL,
                           duration VARCHAR(50),
                           project_id INT,
                           PRIMARY KEY (id),
                           CONSTRAINT fk_tl_project FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE CASCADE
);

-- 6. User Logs (Simple Logs)
CREATE TABLE user_logs (
                           id INT NOT NULL AUTO_INCREMENT,
                           user_id INT,
                           log_date DATE,
                           hours_worked DOUBLE,
                           project_name VARCHAR(100),
                           PRIMARY KEY (id)
);

-- 7. Messages (Internal Inbox)
CREATE TABLE messages (
                          id INT NOT NULL AUTO_INCREMENT,
                          sender_id VARCHAR(20),
                          receiver_id VARCHAR(20),
                          subject VARCHAR(200),
                          message TEXT,
                          project_name VARCHAR(100),
                          template_type VARCHAR(50),
                          is_read TINYINT(1) DEFAULT 0,
                          created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                          PRIMARY KEY (id)
);

-- 1. Insert Admin (TSL-1001)
INSERT INTO users (employee_id, full_name, email, password, role, department, join_date)
VALUES ('TSL-1001', 'Syeda Hafsa', 'hafsa@gmail.com', 'hafsa', 'ADMIN', 'Management', '2024-01-01');

-- 2. Insert 4 Dummy Users (IDs will be 2, 3, 4, 5)
INSERT INTO users (employee_id, full_name, email, password, role, department, join_date) VALUES
                                                                                             ('TSL-1002', 'Afreen Begum', 'afreen@gmail.com', '1234', 'USER', 'Development', '2024-02-01'),
                                                                                             ('TSL-1003', 'Kishore Kumar', 'kishore@gmail.com', '1234', 'USER', 'Design', '2024-02-05'),
                                                                                             ('TSL-1004', 'Bhavani Varshita', 'bhavani@gmail.com', '1234', 'USER', 'Marketing', '2024-02-10'),
                                                                                             ('TSL-1005', 'Mariah', 'mariah@gmail.com', '1234', 'USER', 'Development', '2024-02-15');
INSERT INTO projects (project_name, description, status, created_at) VALUES
                                                                         ('Data Migration', 'Cloud infrastructure setup', 'In Progress', NOW()),
                                                                         ('Security Audit', 'Vulnerability assessment', 'In Progress', NOW()),
                                                                         ('Mobile UI Refresh', 'Frontend overhaul', 'Completed', NOW()),
                                                                         ('API Documentation', 'Technical specs generation', 'In Progress', NOW());
-- Assigning Afreen(2), Kishore(3), Bhavani(4), and Mariah(5) to various projects
INSERT INTO user_projects (user_id, project_id) VALUES
                                                    (2, 1), (2, 2), -- Afreen on 2 projects
                                                    (3, 3),         -- Kishore on 1 project
                                                    (4, 4),         -- Bhavani on 1 project
                                                    (5, 1);         -- Mariah on 1 project
-- Generate 30 days of logs for each user
INSERT INTO time_logs (employee_id, log_date, check_in, check_out, duration, project_id)
SELECT
    u.employee_id,
    DATE_ADD('2026-03-01', INTERVAL nums.n DAY),
    CONCAT(DATE_ADD('2026-03-01', INTERVAL nums.n DAY), ' 09:00:00'),
    CONCAT(DATE_ADD('2026-03-01', INTERVAL nums.n DAY), ' ', FLOOR(16 + RAND()*3), ':30:00'),
    CONCAT(FLOOR(7 + RAND()*2), ' hrs 30 mins'),
    FLOOR(1 + RAND()*4)
FROM users u
         CROSS JOIN (
    SELECT a.n + b.n * 10 AS n
    FROM (SELECT 0 AS n UNION SELECT 1 UNION SELECT 2 UNION SELECT 3 UNION SELECT 4 UNION SELECT 5 UNION SELECT 6 UNION SELECT 7 UNION SELECT 8 UNION SELECT 9) AS a
             CROSS JOIN (SELECT 0 AS n UNION SELECT 1 UNION SELECT 2) AS b
) AS nums
WHERE u.role = 'USER'; -- Only populates logs for the 4 dummy users
INSERT INTO user_logs (user_id, log_date, hours_worked, project_name)
SELECT
    u.id,
    DATE_ADD('2026-03-01', INTERVAL nums.n DAY),
    ROUND(4 + RAND()*4, 1),
    ELT(FLOOR(1 + RAND()*4), 'Data Migration', 'Security Audit', 'Mobile UI Refresh', 'API Documentation')
FROM users u
         CROSS JOIN (
    SELECT a.n + b.n * 10 AS n
    FROM (SELECT 0 AS n UNION SELECT 1 UNION SELECT 2 UNION SELECT 3 UNION SELECT 4 UNION SELECT 5 UNION SELECT 6 UNION SELECT 7 UNION SELECT 8 UNION SELECT 9) AS a
             CROSS JOIN (SELECT 0 AS n UNION SELECT 1 UNION SELECT 2) AS b
) AS nums
WHERE u.role = 'USER';