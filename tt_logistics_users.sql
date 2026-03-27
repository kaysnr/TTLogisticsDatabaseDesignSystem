-- ========================================
-- TT LOGISTICS - USER PRIVILEGES
-- PART 8: Database Users & Privileges Only
-- ========================================

USE tt_logistics;

-- ========================================
-- PART 1: CREATE MYSQL DATABASE USERS
-- ========================================

-- Drop existing users (if any)
DROP USER IF EXISTS 'masa_lechesa'@'localhost';
DROP USER IF EXISTS 'nikita_mikita'@'localhost';
DROP USER IF EXISTS 'ntsoaki_mothofela'@'localhost';
DROP USER IF EXISTS 'lesa_mosala'@'localhost';
DROP USER IF EXISTS 'mohau_nkota'@'localhost';
DROP USER IF EXISTS 'percy_tau'@'localhost';

-- Create database users
CREATE USER 'masa_lechesa'@'localhost' IDENTIFIED BY 'masa123';
CREATE USER 'nikita_mikita'@'localhost' IDENTIFIED BY 'nikita123';
CREATE USER 'ntsoaki_mothofela'@'localhost' IDENTIFIED BY 'ntsoaki123';
CREATE USER 'lesa_mosala'@'localhost' IDENTIFIED BY 'lesa123';
CREATE USER 'mohau_nkota'@'localhost' IDENTIFIED BY 'mohau123';
CREATE USER 'percy_tau'@'localhost' IDENTIFIED BY 'percy123';

-- ========================================
-- PART 2: ASSIGN PRIVILEGES
-- ========================================

-- Group 1: INSERT + VIEW (Masa & Nikita)
GRANT INSERT ON tt_logistics.Delivery TO 'masa_lechesa'@'localhost';
GRANT INSERT ON tt_logistics.Driver_Assignment TO 'masa_lechesa'@'localhost';
GRANT SELECT ON tt_logistics.* TO 'masa_lechesa'@'localhost';

GRANT INSERT, UPDATE ON tt_logistics.Delivery TO 'nikita_mikita'@'localhost';
GRANT INSERT, UPDATE ON tt_logistics.Driver_Assignment TO 'nikita_mikita'@'localhost';
GRANT SELECT ON tt_logistics.* TO 'nikita_mikita'@'localhost';

-- Group 2: ALL PRIVILEGES (Ntsoaki & Lesa)
GRANT ALL PRIVILEGES ON tt_logistics.* TO 'ntsoaki_mothofela'@'localhost';
GRANT ALL PRIVILEGES ON tt_logistics.* TO 'lesa_mosala'@'localhost';

-- Group 3: INSERT ONLY (Mohau & Percy)
GRANT INSERT ON tt_logistics.Delivery_Log TO 'mohau_nkota'@'localhost';
GRANT INSERT ON tt_logistics.Vehicle_Maintenance TO 'mohau_nkota'@'localhost';

GRANT INSERT ON tt_logistics.Delivery_Log TO 'percy_tau'@'localhost';
GRANT SELECT ON tt_logistics.Delivery TO 'percy_tau'@'localhost';

-- Apply privileges
FLUSH PRIVILEGES;

-- ========================================
-- PART 3: VERIFICATION
-- ========================================

SELECT '✅ DATABASE USERS CREATED:' AS '';
SELECT user, host FROM mysql.user
WHERE user IN ('masa_lechesa', 'nikita_mikita', 'ntsoaki_mothofela',
               'lesa_mosala', 'mohau_nkota', 'percy_tau')
ORDER BY user;

SELECT '✅ PRIVILEGES SUMMARY:' AS '';
SHOW GRANTS FOR 'masa_lechesa'@'localhost';
SHOW GRANTS FOR 'nikita_mikita'@'localhost';
SHOW GRANTS FOR 'ntsoaki_mothofela'@'localhost';
SHOW GRANTS FOR 'lesa_mosala'@'localhost';
SHOW GRANTS FOR 'mohau_nkota'@'localhost';
SHOW GRANTS FOR 'percy_tau'@'localhost';

SELECT '
========================================
✅ PART 8 COMPLETE!

Database Users & Passwords:
---------------------------
1. masa_lechesa / masa123
2. nikita_mikita / nikita123
3. ntsoaki_mothofela / ntsoaki123
4. lesa_mosala / lesa123
5. mohau_nkota / mohau123
6. percy_tau / percy123

Privilege Levels:
-----------------
• Masa & Nikita: INSERT + VIEW
• Ntsoaki & Lesa: ALL PRIVILEGES
• Mohau & Percy: INSERT ONLY
========================================
' AS 'SUMMARY';