
USE tt_logistics;

-- CLEANUP: Drop Existing Objects
DROP PROCEDURE IF EXISTS assign_driver_to_delivery;
DROP PROCEDURE IF EXISTS record_vehicle_maintenance;
DROP FUNCTION IF EXISTS total_deliveries_by_driver;
DROP FUNCTION IF EXISTS vehicle_total_maintenance;
DROP TRIGGER IF EXISTS prevent_negative_salary;
DROP TRIGGER IF EXISTS prevent_negative_salary_update;
DROP TRIGGER IF EXISTS log_new_delivery;
DROP VIEW IF EXISTS Active_Deliveries_View;
DROP VIEW IF EXISTS Driver_Workload_View;


-- STORED PROCEDURES

DELIMITER $$

-- Procedure 1: Assign Driver to Delivery
CREATE PROCEDURE assign_driver_to_delivery(
    IN p_person_id INT,
    IN p_delivery_id INT,
    IN p_role VARCHAR(20),
    IN p_hours_worked DECIMAL(5,2)
)
BEGIN
    DECLARE driver_exists INT DEFAULT 0;
    DECLARE delivery_exists INT DEFAULT 0;
    DECLARE already_assigned INT DEFAULT 0;

SELECT COUNT(*) INTO driver_exists
FROM Person p
         LEFT JOIN Full_Time_Driver ftd ON p.person_id = ftd.driver_id
         LEFT JOIN Contract_Driver cd ON p.person_id = cd.driver_id
WHERE p.person_id = p_person_id
  AND (ftd.driver_id IS NOT NULL OR cd.driver_id IS NOT NULL);

SELECT COUNT(*) INTO delivery_exists
FROM Delivery WHERE delivery_id = p_delivery_id;

SELECT COUNT(*) INTO already_assigned
FROM Driver_Assignment
WHERE person_id = p_person_id AND delivery_id = p_delivery_id;

IF driver_exists = 0 THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Person is not a valid driver';
    ELSEIF delivery_exists = 0 THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Delivery does not exist';
    ELSEIF already_assigned > 0 THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Driver already assigned to this delivery';
    ELSEIF p_hours_worked <= 0 THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Hours worked must be greater than 0';
ELSE
        INSERT INTO Driver_Assignment (person_id, delivery_id, role, hours_worked)
        VALUES (p_person_id, p_delivery_id, p_role, p_hours_worked);
SELECT 'Driver assigned successfully' AS message;
END IF;
END$$

-- Procedure 2: Record Vehicle Maintenance
CREATE PROCEDURE record_vehicle_maintenance(
    IN p_vehicle_id INT,
    IN p_maintenance_date DATE,
    IN p_maintenance_type VARCHAR(20),
    IN p_cost DECIMAL(10,2),
    IN p_description TEXT,
    IN p_performed_by INT
)
BEGIN
    DECLARE vehicle_exists INT DEFAULT 0;

SELECT COUNT(*) INTO vehicle_exists FROM Vehicle WHERE vehicle_id = p_vehicle_id;

IF vehicle_exists = 0 THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Vehicle does not exist';
    ELSEIF p_cost < 0 THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Maintenance cost cannot be negative';
ELSE
        INSERT INTO Vehicle_Maintenance (vehicle_id, maintenance_date, maintenance_type, cost, description, performed_by)
        VALUES (p_vehicle_id, p_maintenance_date, p_maintenance_type, p_cost, p_description, p_performed_by);

        IF p_maintenance_type IN ('repair', 'emergency') THEN
UPDATE Vehicle SET status = 'maintenance' WHERE vehicle_id = p_vehicle_id;
END IF;

SELECT 'Maintenance recorded successfully' AS message;
END IF;
END$$

DELIMITER ;


-- USER-DEFINED FUNCTIONS

DELIMITER $$

-- Function 1: Total Deliveries by Driver
CREATE FUNCTION total_deliveries_by_driver(p_person_id INT)
    RETURNS INT
    DETERMINISTIC
    READS SQL DATA
BEGIN
    DECLARE total INT DEFAULT 0;
SELECT COUNT(*) INTO total FROM Driver_Assignment WHERE person_id = p_person_id;
RETURN total;
END$$

-- Function 2: Vehicle Total Maintenance Cost
CREATE FUNCTION vehicle_total_maintenance(p_vehicle_id INT)
    RETURNS DECIMAL(10,2)
    DETERMINISTIC
    READS SQL DATA
BEGIN
    DECLARE total_cost DECIMAL(10,2) DEFAULT 0;
SELECT IFNULL(SUM(cost), 0) INTO total_cost FROM Vehicle_Maintenance WHERE vehicle_id = p_vehicle_id;
RETURN total_cost;
END$$

DELIMITER ;

-- TRIGGERS


DELIMITER $$

-- Trigger 1: Prevent Negative Salary (INSERT)
CREATE TRIGGER prevent_negative_salary
    BEFORE INSERT ON Full_Time_Driver
    FOR EACH ROW
BEGIN
    IF NEW.salary <= 0 THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Salary must be greater than 0';
END IF;
END$$

-- Trigger 2: Prevent Negative Salary (UPDATE)
CREATE TRIGGER prevent_negative_salary_update
    BEFORE UPDATE ON Full_Time_Driver
    FOR EACH ROW
BEGIN
    IF NEW.salary <= 0 THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Salary must be greater than 0';
END IF;
END$$

-- Trigger 3: Log New Delivery
CREATE TRIGGER log_new_delivery
    AFTER INSERT ON Delivery
    FOR EACH ROW
BEGIN
    INSERT INTO Delivery_Log (delivery_id, log_date, description, action_type)
    VALUES (
               NEW.delivery_id,
               NOW(),
               CONCAT('Delivery created: ', NEW.origin, ' -> ', NEW.destination, ' on ', NEW.delivery_date),
               'created'
           );
    END$$

    DELIMITER ;


-- VIEWS

    -- View 1: Active Deliveries
    CREATE VIEW Active_Deliveries_View AS
    SELECT
        d.delivery_id,
        d.delivery_date,
        c.client_name,
        v.registration_number AS vehicle_registration,
        d.delivery_status
    FROM Delivery d
             LEFT JOIN Client c ON d.client_id = c.client_id
             LEFT JOIN Vehicle v ON d.vehicle_id = v.vehicle_id
    WHERE d.delivery_status != 'Completed'
ORDER BY d.delivery_date DESC;

    -- View 2: Driver Workload Summary
    CREATE VIEW Driver_Workload_View AS
    SELECT
        p.person_id,
        p.full_name AS driver_name,
        COUNT(da.assignment_id) AS number_of_deliveries,
        SUM(da.hours_worked) AS total_hours_worked
    FROM Person p
             INNER JOIN Driver_Assignment da ON p.person_id = da.person_id
    GROUP BY p.person_id, p.full_name
    ORDER BY total_hours_worked DESC;

