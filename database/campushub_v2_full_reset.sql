SET SQL_SAFE_UPDATES = 0;

SET NAMES utf8mb4;
SET @OLD_FOREIGN_KEY_CHECKS = @@FOREIGN_KEY_CHECKS;
SET FOREIGN_KEY_CHECKS = 0;

CREATE DATABASE IF NOT EXISTS campushub_v2
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_0900_ai_ci;

USE campushub_v2;

DROP TABLE IF EXISTS notifications, tickets, payments,
                     bookings, events, venues, categories, users;

SET FOREIGN_KEY_CHECKS = @OLD_FOREIGN_KEY_CHECKS;

CREATE TABLE users (
  user_id        INT UNSIGNED     NOT NULL AUTO_INCREMENT,
  full_name      VARCHAR(120)     NOT NULL,
  email          VARCHAR(190)     NOT NULL,
  password_hash  VARCHAR(255)     NOT NULL,
  university_id  VARCHAR(30)      DEFAULT NULL,
  phone          VARCHAR(20)      DEFAULT NULL,
  role           ENUM('admin','student')                    NOT NULL DEFAULT 'student',
  account_status ENUM('active','suspended','pending')       NOT NULL DEFAULT 'active',
  created_at     TIMESTAMP        NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at     TIMESTAMP        NOT NULL DEFAULT CURRENT_TIMESTAMP
                                  ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (user_id),
  UNIQUE KEY uq_users_email         (email),
  UNIQUE KEY uq_users_university_id (university_id),
  KEY idx_users_role_status (role, account_status),
  CONSTRAINT chk_users_email_format CHECK (email LIKE '%_@_%._%'),
  CONSTRAINT chk_users_student_has_university_id
    CHECK (role <> 'student' OR university_id IS NOT NULL)
) ENGINE=InnoDB
  COMMENT='Students and administrators (RBAC by role column)';

CREATE TABLE categories (
  category_id   SMALLINT UNSIGNED NOT NULL AUTO_INCREMENT,
  category_name VARCHAR(60)       NOT NULL,
  description   VARCHAR(255)      DEFAULT NULL,
  created_at    TIMESTAMP         NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at    TIMESTAMP         NOT NULL DEFAULT CURRENT_TIMESTAMP
                                  ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (category_id),
  UNIQUE KEY uq_categories_name (category_name)
) ENGINE=InnoDB
  COMMENT='Event categories';

CREATE TABLE venues (
  venue_id         SMALLINT UNSIGNED NOT NULL AUTO_INCREMENT,
  venue_name       VARCHAR(100)      NOT NULL,
  building         VARCHAR(80)       NOT NULL,
  location_details VARCHAR(255)      DEFAULT NULL,
  capacity         SMALLINT UNSIGNED NOT NULL,
  description      TEXT              DEFAULT NULL,
  created_at       TIMESTAMP         NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at       TIMESTAMP         NOT NULL DEFAULT CURRENT_TIMESTAMP
                                     ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (venue_id),
  UNIQUE KEY uq_venues_name_building (venue_name, building),
  CONSTRAINT chk_venues_capacity CHECK (capacity > 0)
) ENGINE=InnoDB
  COMMENT='Event venues and halls';

CREATE TABLE events (
  event_id             INT UNSIGNED      NOT NULL AUTO_INCREMENT,
  title                VARCHAR(150)      NOT NULL,
  description          TEXT              NOT NULL,
  category_id          SMALLINT UNSIGNED NOT NULL,
  venue_id             SMALLINT UNSIGNED NOT NULL,
  admin_id             INT UNSIGNED      NOT NULL,
  event_date           DATE              NOT NULL,
  start_time           TIME              NOT NULL,
  end_time             TIME              NOT NULL,
  registration_deadline DATETIME         NOT NULL,
  total_capacity       SMALLINT UNSIGNED NOT NULL,
  available_capacity   SMALLINT UNSIGNED NOT NULL DEFAULT 0,
  ticket_price         DECIMAL(10,2)     NOT NULL DEFAULT 0.00,
  event_image          VARCHAR(255)      DEFAULT NULL,
  event_status         ENUM('draft','published','cancelled','completed')
                                         NOT NULL DEFAULT 'draft',
  created_at           TIMESTAMP         NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at           TIMESTAMP         NOT NULL DEFAULT CURRENT_TIMESTAMP
                                         ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (event_id),
  KEY idx_events_status_date   (event_status, event_date),
  KEY idx_events_date          (event_date),
  KEY idx_events_category      (category_id),
  KEY idx_events_venue         (venue_id),
  KEY idx_events_admin         (admin_id),
  FULLTEXT KEY ft_events_search (title, description),
  CONSTRAINT fk_events_category FOREIGN KEY (category_id)
    REFERENCES categories (category_id) ON UPDATE CASCADE ON DELETE RESTRICT,
  CONSTRAINT fk_events_venue FOREIGN KEY (venue_id)
    REFERENCES venues (venue_id)       ON UPDATE CASCADE ON DELETE RESTRICT,
  CONSTRAINT fk_events_admin FOREIGN KEY (admin_id)
    REFERENCES users (user_id)         ON UPDATE CASCADE ON DELETE RESTRICT,
  CONSTRAINT chk_events_capacity
    CHECK (total_capacity > 0 AND available_capacity <= total_capacity),
  CONSTRAINT chk_events_price     CHECK (ticket_price >= 0),
  CONSTRAINT chk_events_time      CHECK (end_time > start_time),
  CONSTRAINT chk_events_title     CHECK (CHAR_LENGTH(TRIM(title)) >= 3)
) ENGINE=InnoDB
  COMMENT='University events';

CREATE TABLE bookings (
  booking_id        BIGINT UNSIGNED  NOT NULL AUTO_INCREMENT,
  booking_reference VARCHAR(24)      NOT NULL,
  student_id        INT UNSIGNED     NOT NULL,
  event_id          INT UNSIGNED     NOT NULL,
  booking_date      DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP,
  number_of_tickets TINYINT UNSIGNED NOT NULL,
  total_amount      DECIMAL(10,2)    NOT NULL,
  booking_status    ENUM('pending','confirmed','cancelled','expired')
                                     NOT NULL DEFAULT 'pending',
  created_at        TIMESTAMP        NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at        TIMESTAMP        NOT NULL DEFAULT CURRENT_TIMESTAMP
                                     ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (booking_id),
  UNIQUE KEY uq_bookings_reference (booking_reference),
  KEY idx_bookings_student (student_id, booking_status),
  KEY idx_bookings_event   (event_id, booking_status),
  KEY idx_bookings_date    (booking_date),
  CONSTRAINT fk_bookings_student FOREIGN KEY (student_id)
    REFERENCES users (user_id)  ON UPDATE CASCADE ON DELETE RESTRICT,
  CONSTRAINT fk_bookings_event FOREIGN KEY (event_id)
    REFERENCES events (event_id) ON UPDATE CASCADE ON DELETE RESTRICT,
  CONSTRAINT chk_bookings_tickets CHECK (number_of_tickets BETWEEN 1 AND 10),
  CONSTRAINT chk_bookings_amount  CHECK (total_amount >= 0)
) ENGINE=InnoDB
  COMMENT='Ticket reservations (pending / confirmed / cancelled / expired)';

CREATE TABLE payments (
  payment_id            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  booking_id            BIGINT UNSIGNED NOT NULL,
  transaction_reference VARCHAR(40)     NOT NULL,
  amount                DECIMAL(10,2)   NOT NULL,
  payment_method        ENUM('card','wallet','bank_transfer','cash')
                                        NOT NULL DEFAULT 'card',
  payment_status        ENUM('pending','successful','failed','refunded')
                                        NOT NULL DEFAULT 'pending',
  payment_date          DATETIME        DEFAULT NULL,
  card_brand            VARCHAR(20)     DEFAULT NULL,
  card_last4            CHAR(4)         DEFAULT NULL,
  created_at            TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at            TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP
                                        ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (payment_id),
  UNIQUE KEY uq_payments_transaction (transaction_reference),
  KEY idx_payments_booking (booking_id, payment_status),
  KEY idx_payments_status  (payment_status, payment_date),
  CONSTRAINT fk_payments_booking FOREIGN KEY (booking_id)
    REFERENCES bookings (booking_id) ON UPDATE CASCADE ON DELETE RESTRICT,
  CONSTRAINT chk_payments_amount CHECK (amount >= 0),
  CONSTRAINT chk_payments_last4
    CHECK (card_last4 IS NULL OR card_last4 REGEXP '^[0-9]{4}$')
) ENGINE=InnoDB
  COMMENT='Payment transactions - no card numbers or CVV are stored';

CREATE TABLE tickets (
  ticket_id     BIGINT UNSIGNED  NOT NULL AUTO_INCREMENT,
  booking_id    BIGINT UNSIGNED  NOT NULL,
  student_id    INT UNSIGNED     NOT NULL,
  event_id      INT UNSIGNED     NOT NULL,
  ticket_code   VARCHAR(24)      NOT NULL,
  qr_code       VARCHAR(255)     NOT NULL,
  ticket_status ENUM('valid','used','cancelled') NOT NULL DEFAULT 'valid',
  checked_in_at DATETIME         DEFAULT NULL,
  created_at    TIMESTAMP        NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at    TIMESTAMP        NOT NULL DEFAULT CURRENT_TIMESTAMP
                                 ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (ticket_id),
  UNIQUE KEY uq_tickets_code (ticket_code),
  KEY idx_tickets_booking (booking_id),
  KEY idx_tickets_student (student_id),
  KEY idx_tickets_event   (event_id, ticket_status),
  CONSTRAINT fk_tickets_booking FOREIGN KEY (booking_id)
    REFERENCES bookings (booking_id) ON UPDATE CASCADE ON DELETE CASCADE,
  CONSTRAINT fk_tickets_student FOREIGN KEY (student_id)
    REFERENCES users (user_id)  ON UPDATE CASCADE ON DELETE RESTRICT,
  CONSTRAINT fk_tickets_event FOREIGN KEY (event_id)
    REFERENCES events (event_id) ON UPDATE CASCADE ON DELETE RESTRICT,
  CONSTRAINT chk_tickets_checkin
    CHECK (checked_in_at IS NULL OR ticket_status = 'used')
) ENGINE=InnoDB
  COMMENT='Individual tickets with unique code and QR payload';

CREATE TABLE notifications (
  notification_id   BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  user_id           INT UNSIGNED    NOT NULL,
  title             VARCHAR(120)    NOT NULL,
  message           VARCHAR(500)    NOT NULL,
  notification_type ENUM('booking','payment','event','reminder','system')
                                    NOT NULL DEFAULT 'system',
  is_read           BOOLEAN         NOT NULL DEFAULT FALSE,
  booking_id        BIGINT UNSIGNED DEFAULT NULL,
  event_id          INT UNSIGNED    DEFAULT NULL,
  created_at        TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
  email_sent        BOOLEAN         NOT NULL DEFAULT TRUE,
  PRIMARY KEY (notification_id),
  KEY idx_notifications_user (user_id, is_read, created_at),
  KEY idx_notifications_event (event_id),
  CONSTRAINT fk_notifications_user FOREIGN KEY (user_id)
    REFERENCES users (user_id)    ON UPDATE CASCADE ON DELETE CASCADE,
  CONSTRAINT fk_notifications_booking FOREIGN KEY (booking_id)
    REFERENCES bookings (booking_id) ON UPDATE CASCADE ON DELETE SET NULL,
  CONSTRAINT fk_notifications_event FOREIGN KEY (event_id)
    REFERENCES events (event_id)   ON UPDATE CASCADE ON DELETE SET NULL,
  CONSTRAINT chk_notifications_read CHECK (is_read IN (0,1))
) ENGINE=InnoDB
  COMMENT='In-app notifications';

CREATE OR REPLACE VIEW v_events_public AS
SELECT e.event_id,
       e.title,
       e.description,
       c.category_name,
       v.venue_name,
       v.building,
       e.event_date,
       e.start_time,
       e.end_time,
       TIMESTAMP(e.event_date, e.start_time)        AS starts_at,
       e.registration_deadline,
       e.ticket_price,
       e.total_capacity,
       e.available_capacity,
       e.total_capacity - e.available_capacity      AS tickets_sold,
       ROUND(100 * (e.total_capacity - e.available_capacity)
             / NULLIF(e.total_capacity, 0), 1)      AS occupancy_pct
FROM events e
JOIN categories c ON c.category_id = e.category_id
JOIN venues     v ON v.venue_id    = e.venue_id
WHERE e.event_status = 'published';

CREATE OR REPLACE VIEW v_admin_kpis AS
SELECT
  (SELECT COUNT(*) FROM events)                                   AS total_events,
  (SELECT COUNT(*) FROM events WHERE event_status = 'published')   AS active_events,
  (SELECT COUNT(*) FROM users  WHERE role = 'student')             AS registered_students,
  (SELECT COUNT(*) FROM bookings
     WHERE booking_status IN ('pending','confirmed'))              AS total_bookings,
  (SELECT COALESCE(SUM(number_of_tickets),0) FROM bookings
     WHERE booking_status = 'confirmed')                           AS tickets_sold,
  (SELECT COALESCE(SUM(amount),0) FROM payments
     WHERE payment_status = 'successful')                          AS gross_revenue,
  (SELECT COALESCE(SUM(amount),0) FROM payments
     WHERE payment_status = 'refunded')                            AS refunded_amount,
  (SELECT COALESCE(SUM(available_capacity),0) FROM events
     WHERE event_status = 'published')                             AS available_tickets;

CREATE OR REPLACE VIEW v_event_sales AS
SELECT e.event_id,
       e.title,
       e.event_date,
       e.event_status,
       e.total_capacity,
       e.available_capacity,
       COALESCE(SUM(CASE WHEN b.booking_status = 'confirmed'
                         THEN b.number_of_tickets END), 0)          AS confirmed_tickets,
       COALESCE(SUM(CASE WHEN b.booking_status = 'confirmed'
                         THEN b.total_amount END), 0)               AS booked_amount,
       COALESCE(SUM(CASE WHEN b.booking_status = 'cancelled'
                         THEN 1 END), 0)                            AS cancellations
FROM events e
LEFT JOIN bookings b ON b.event_id = e.event_id
GROUP BY e.event_id, e.title, e.event_date, e.event_status,
         e.total_capacity, e.available_capacity;

CREATE OR REPLACE VIEW v_student_bookings AS
SELECT b.booking_id,
       b.booking_reference,
       b.student_id,
       u.full_name                            AS student_name,
       b.event_id,
       e.title                                AS event_title,
       e.event_date,
       e.start_time,
       TIMESTAMP(e.event_date, e.start_time)  AS starts_at,
       b.booking_date,
       b.number_of_tickets,
       b.total_amount,
       b.booking_status,
       p.payment_status,
       p.payment_method,
       p.card_brand,
       p.card_last4,
       (SELECT COUNT(*) FROM tickets t
         WHERE t.booking_id = b.booking_id
           AND t.ticket_status <> 'cancelled')                     AS active_tickets
FROM bookings b
JOIN users  u ON u.user_id  = b.student_id
JOIN events e ON e.event_id = b.event_id
LEFT JOIN payments p
       ON p.booking_id = b.booking_id
      AND p.payment_status IN ('successful','refunded');

CREATE OR REPLACE VIEW v_payment_ledger AS
SELECT p.payment_id,
       p.transaction_reference,
       p.amount,
       p.payment_method,
       p.payment_status,
       p.payment_date,
       p.card_brand,
       p.card_last4,
       b.booking_reference,
       b.booking_status,
       u.full_name  AS student_name,
       u.email      AS student_email,
       e.title      AS event_title,
       e.event_date
FROM payments p
JOIN bookings b ON b.booking_id = p.booking_id
JOIN users    u ON u.user_id    = b.student_id
JOIN events   e ON e.event_id   = b.event_id;

USE campushub_v2;

DROP TRIGGER IF EXISTS trg_users_bu_role_guard;
DROP TRIGGER IF EXISTS trg_events_bi_validate;
DROP TRIGGER IF EXISTS trg_events_bu_validate;
DROP TRIGGER IF EXISTS trg_bookings_bi_validate;
DROP TRIGGER IF EXISTS trg_bookings_bu_guard;
DROP TRIGGER IF EXISTS trg_payments_bi_validate;
DROP TRIGGER IF EXISTS trg_payments_bu_guard;
DROP TRIGGER IF EXISTS trg_tickets_bi_defaults;
DROP TRIGGER IF EXISTS trg_tickets_bu_guard;
DROP PROCEDURE IF EXISTS sp_generate_booking_reference;
DROP PROCEDURE IF EXISTS sp_create_booking;
DROP PROCEDURE IF EXISTS sp_process_payment;
DROP PROCEDURE IF EXISTS sp_request_cash_payment;
DROP PROCEDURE IF EXISTS sp_confirm_cash_payment;
DROP PROCEDURE IF EXISTS sp_cancel_booking;
DROP PROCEDURE IF EXISTS sp_expire_stale_bookings;
DROP PROCEDURE IF EXISTS sp_check_in_ticket;
DROP PROCEDURE IF EXISTS sp_close_finished_events;
DROP PROCEDURE IF EXISTS sp_send_event_reminders;

DELIMITER $$

CREATE TRIGGER trg_users_bu_role_guard
BEFORE UPDATE ON users
FOR EACH ROW
BEGIN
  IF NEW.role <> OLD.role
     AND COALESCE(@campushub_allow_role_change, 0) <> 1 THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'Role change rejected: use sp_admin_set_user_role() so the change is authorised and audited.';
  END IF;
END$$

CREATE TRIGGER trg_events_bi_validate
BEFORE INSERT ON events
FOR EACH ROW
BEGIN
  DECLARE v_venue_capacity SMALLINT UNSIGNED;

  IF NEW.available_capacity = 0 THEN
    SET NEW.available_capacity = NEW.total_capacity;
  END IF;

  IF NEW.available_capacity > NEW.total_capacity THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'available_capacity cannot be greater than total_capacity';
  END IF;

  SELECT capacity INTO v_venue_capacity
    FROM venues WHERE venue_id = NEW.venue_id;

  IF v_venue_capacity IS NOT NULL AND NEW.total_capacity > v_venue_capacity THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'event capacity exceeds the capacity of the chosen venue';
  END IF;

  IF COALESCE(@campushub_seed_mode, 0) <> 1 THEN
    IF TIMESTAMP(NEW.event_date, NEW.start_time) <= NOW() THEN
      SIGNAL SQLSTATE '45000'
        SET MESSAGE_TEXT = 'an event must start in the future';
    END IF;
    IF NEW.registration_deadline >= TIMESTAMP(NEW.event_date, NEW.start_time) THEN
      SIGNAL SQLSTATE '45000'
        SET MESSAGE_TEXT = 'the registration deadline must be before the event starts';
    END IF;
  END IF;

  IF @campushub_current_user_id IS NOT NULL
     AND (SELECT COUNT(*) FROM users
           WHERE user_id = @campushub_current_user_id
             AND role = 'admin' AND account_status = 'active') = 0 THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'only an active administrator can create events';
  END IF;
END$$

CREATE TRIGGER trg_events_bu_validate
BEFORE UPDATE ON events
FOR EACH ROW
BEGIN
  DECLARE v_seats_taken SMALLINT UNSIGNED;
  DECLARE v_venue_capacity SMALLINT UNSIGNED;

  SET v_seats_taken = OLD.total_capacity - OLD.available_capacity;

  IF NEW.total_capacity < v_seats_taken THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'total_capacity cannot be lower than the number of seats already booked';
  END IF;

  IF NEW.total_capacity <> OLD.total_capacity
     AND NEW.available_capacity = OLD.available_capacity THEN
    SET NEW.available_capacity = NEW.total_capacity - v_seats_taken;
  END IF;

  SELECT capacity INTO v_venue_capacity
    FROM venues WHERE venue_id = NEW.venue_id;

  IF v_venue_capacity IS NOT NULL AND NEW.total_capacity > v_venue_capacity THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'event capacity exceeds the capacity of the chosen venue';
  END IF;

  IF OLD.event_status = 'completed' AND NEW.event_status <> 'completed' THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'a completed event cannot be reopened';
  END IF;

  IF @campushub_current_user_id IS NOT NULL
     AND (SELECT COUNT(*) FROM users
           WHERE user_id = @campushub_current_user_id
             AND role = 'admin' AND account_status = 'active') = 0 THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'only an active administrator can modify events';
  END IF;
END$$

CREATE TRIGGER trg_bookings_bi_validate
BEFORE INSERT ON bookings
FOR EACH ROW
BEGIN
  DECLARE v_status   VARCHAR(20);
  DECLARE v_deadline DATETIME;
  DECLARE v_available SMALLINT UNSIGNED;
  DECLARE v_starts   DATETIME;

  IF NEW.booking_reference IS NULL OR NEW.booking_reference = '' THEN
    SET NEW.booking_reference = CONCAT('CH-', DATE_FORMAT(NOW(), '%y%m%d'), '-',
                                       UPPER(SUBSTRING(REPLACE(UUID(), '-', ''), 1, 6)));
  END IF;

  SELECT event_status, registration_deadline, available_capacity,
         TIMESTAMP(event_date, start_time)
    INTO v_status, v_deadline, v_available, v_starts
  FROM events WHERE event_id = NEW.event_id;

  IF v_status IS NULL THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'event not found';
  END IF;

  IF COALESCE(@campushub_seed_mode, 0) <> 1 THEN
    IF v_status <> 'published' THEN
      SIGNAL SQLSTATE '45000'
        SET MESSAGE_TEXT = 'this event is not open for booking';
    END IF;
    IF NOW() > v_deadline THEN
      SIGNAL SQLSTATE '45000'
        SET MESSAGE_TEXT = 'the registration deadline for this event has passed';
    END IF;
    IF NOW() >= v_starts THEN
      SIGNAL SQLSTATE '45000'
        SET MESSAGE_TEXT = 'this event has already started';
    END IF;
  END IF;

  IF NEW.number_of_tickets > v_available THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'not enough seats left for the requested number of tickets';
  END IF;

  IF EXISTS (SELECT 1 FROM bookings b
              WHERE b.student_id = NEW.student_id
                AND b.event_id   = NEW.event_id
                AND b.booking_status IN ('pending', 'confirmed')) THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'this student already has an active booking for this event';
  END IF;
END$$

CREATE TRIGGER trg_bookings_bu_guard
BEFORE UPDATE ON bookings
FOR EACH ROW
BEGIN
  IF NEW.student_id        <> OLD.student_id
     OR NEW.event_id       <> OLD.event_id
     OR NEW.number_of_tickets <> OLD.number_of_tickets
     OR NEW.total_amount   <> OLD.total_amount THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'student, event, ticket count and amount cannot be changed; cancel and book again';
  END IF;

  IF OLD.booking_status IN ('cancelled', 'expired')
     AND NEW.booking_status IN ('pending', 'confirmed') THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'a cancelled or expired booking cannot be reactivated';
  END IF;

  IF OLD.booking_status = 'confirmed' AND NEW.booking_status = 'pending' THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'a confirmed booking cannot go back to pending';
  END IF;
END$$

CREATE TRIGGER trg_payments_bi_validate
BEFORE INSERT ON payments
FOR EACH ROW
BEGIN
  DECLARE v_total DECIMAL(10,2);

  SELECT total_amount INTO v_total
    FROM bookings WHERE booking_id = NEW.booking_id;

  IF v_total IS NULL THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'booking not found';
  END IF;

  IF NEW.amount <> v_total THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'the payment amount must equal the booking total';
  END IF;

  IF NEW.payment_status = 'successful'
     AND EXISTS (SELECT 1 FROM payments p
                  WHERE p.booking_id = NEW.booking_id
                    AND p.payment_status = 'successful') THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'this booking already has a successful payment';
  END IF;

  IF NEW.payment_status IN ('successful', 'failed') AND NEW.payment_date IS NULL THEN
    SET NEW.payment_date = NOW();
  END IF;
END$$

CREATE TRIGGER trg_payments_bu_guard
BEFORE UPDATE ON payments
FOR EACH ROW
BEGIN
  IF NEW.booking_id <> OLD.booking_id OR NEW.amount <> OLD.amount THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'the booking and amount of a payment record cannot be changed';
  END IF;

  IF OLD.payment_status = 'refunded' AND NEW.payment_status <> 'refunded' THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'a refunded payment is final';
  END IF;

  IF OLD.payment_status = 'failed' AND NEW.payment_status = 'successful' THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'a failed attempt cannot be flipped to successful; create a new payment attempt';
  END IF;
END$$

CREATE TRIGGER trg_tickets_bi_defaults
BEFORE INSERT ON tickets
FOR EACH ROW
BEGIN
  DECLARE v_bstatus VARCHAR(20);
  DECLARE v_student INT UNSIGNED;
  DECLARE v_event   INT UNSIGNED;

  SELECT booking_status, student_id, event_id
    INTO v_bstatus, v_student, v_event
  FROM bookings WHERE booking_id = NEW.booking_id;

  IF v_bstatus IS NULL THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'booking not found';
  END IF;

  IF v_bstatus <> 'confirmed' AND COALESCE(@campushub_seed_mode, 0) <> 1 THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'tickets can only be issued for a confirmed booking';
  END IF;

  IF NEW.student_id <> v_student OR NEW.event_id <> v_event THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'the ticket student and event must match the booking';
  END IF;

  IF NEW.ticket_code IS NULL OR NEW.ticket_code = '' THEN
    SET NEW.ticket_code = CONCAT('TKT-', UPPER(SUBSTRING(REPLACE(UUID(), '-', ''), 1, 10)));
  END IF;

  IF NEW.qr_code IS NULL OR NEW.qr_code = '' THEN
    SET NEW.qr_code = CONCAT('https://campushub.local/t/', NEW.ticket_code);
  END IF;
END$$

CREATE TRIGGER trg_tickets_bu_guard
BEFORE UPDATE ON tickets
FOR EACH ROW
BEGIN
  IF OLD.ticket_status = 'used' AND NEW.ticket_status <> 'used' THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'a used ticket is final';
  END IF;

  IF OLD.ticket_status = 'cancelled' AND NEW.ticket_status <> 'cancelled' THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'a cancelled ticket cannot be reactivated';
  END IF;

  IF NEW.ticket_status = 'used' AND NEW.checked_in_at IS NULL THEN
    SET NEW.checked_in_at = NOW();
  END IF;
END$$

CREATE PROCEDURE sp_generate_booking_reference(OUT p_reference VARCHAR(24))
BEGIN
  DECLARE v_try INT DEFAULT 0;

  REPEAT
    SET v_try = v_try + 1;
    SET p_reference = CONCAT('CH-', DATE_FORMAT(NOW(), '%y%m%d'), '-',
                             UPPER(SUBSTRING(REPLACE(UUID(), '-', ''), 1, 6)));
  UNTIL NOT EXISTS (SELECT 1 FROM bookings WHERE booking_reference = p_reference)
        OR v_try >= 5
  END REPEAT;
END$$

CREATE PROCEDURE sp_create_booking(
    IN  p_student_id INT UNSIGNED,
    IN  p_event_id   INT UNSIGNED,
    IN  p_tickets    TINYINT UNSIGNED,
    OUT p_booking_id BIGINT UNSIGNED,
    OUT p_reference  VARCHAR(24),
    OUT p_total      DECIMAL(10,2))
BEGIN
  DECLARE v_role     VARCHAR(20);
  DECLARE v_account  VARCHAR(20);
  DECLARE v_price    DECIMAL(10,2);
  DECLARE v_available SMALLINT UNSIGNED;
  DECLARE v_status   VARCHAR(20);
  DECLARE v_deadline DATETIME;
  DECLARE v_starts   DATETIME;
  DECLARE v_title    VARCHAR(150);
  DECLARE v_code     VARCHAR(24);
  DECLARE v_i        TINYINT DEFAULT 1;

  DECLARE EXIT HANDLER FOR SQLEXCEPTION
  BEGIN
    ROLLBACK;
    RESIGNAL;
  END;

  IF p_tickets IS NULL OR p_tickets < 1 OR p_tickets > 10 THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'the number of tickets must be between 1 and 10';
  END IF;

  START TRANSACTION;

  SELECT role, account_status INTO v_role, v_account
    FROM users WHERE user_id = p_student_id;

  IF v_role IS NULL THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'student not found';
  END IF;
  IF v_role <> 'student' THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'only student accounts can book tickets';
  END IF;
  IF v_account <> 'active' THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'this account is not active';
  END IF;

  SELECT ticket_price, available_capacity, event_status, registration_deadline,
         TIMESTAMP(event_date, start_time), title
    INTO v_price, v_available, v_status, v_deadline, v_starts, v_title
  FROM events
  WHERE event_id = p_event_id
  FOR UPDATE;

  IF v_status IS NULL THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'event not found';
  END IF;
  IF v_status <> 'published' THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'this event is not open for booking';
  END IF;
  IF NOW() > v_deadline THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'the registration deadline for this event has passed';
  END IF;
  IF NOW() >= v_starts THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'this event has already started';
  END IF;
  IF v_available < p_tickets THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'not enough seats left for the requested number of tickets';
  END IF;

  SET p_total = v_price * p_tickets;
  CALL sp_generate_booking_reference(p_reference);

  INSERT INTO bookings (booking_reference, student_id, event_id,
                        number_of_tickets, total_amount, booking_status)
  VALUES (p_reference, p_student_id, p_event_id, p_tickets, p_total, 'pending');

  SET p_booking_id = LAST_INSERT_ID();

  UPDATE events
     SET available_capacity = available_capacity - p_tickets
   WHERE event_id = p_event_id;

  IF p_total = 0 THEN
    UPDATE bookings SET booking_status = 'confirmed' WHERE booking_id = p_booking_id;

    WHILE v_i <= p_tickets DO
      SET v_code = CONCAT('TKT-', UPPER(SUBSTRING(REPLACE(UUID(), '-', ''), 1, 10)));
      INSERT INTO tickets (booking_id, student_id, event_id,
                           ticket_code, qr_code, ticket_status)
      VALUES (p_booking_id, p_student_id, p_event_id,
              v_code, CONCAT('https://campushub.local/t/', v_code), 'valid');
      SET v_i = v_i + 1;
    END WHILE;

    INSERT INTO notifications (user_id, title, message, notification_type, booking_id, event_id)
    VALUES (p_student_id,
            'Booking confirmed (free event)',
            CONCAT('Booking ', p_reference, ' for "', v_title, '" is confirmed. ', p_tickets,
                   ' free ticket(s) issued.'),
            'booking', p_booking_id, p_event_id);
  ELSE
    INSERT INTO notifications (user_id, title, message, notification_type, booking_id, event_id)
    VALUES (p_student_id,
            'Booking created - payment pending',
            CONCAT('Booking ', p_reference, ' for "', v_title, '" holds ', p_tickets,
                   ' ticket(s). Complete the payment within 15 minutes or the seats are released.'),
            'booking', p_booking_id, p_event_id);
  END IF;

  COMMIT;
END$$

CREATE PROCEDURE sp_process_payment(
    IN  p_booking_id       BIGINT UNSIGNED,
    IN  p_method           VARCHAR(20),
    IN  p_card_last4       CHAR(4),
    IN  p_card_brand       VARCHAR(20),
    IN  p_simulate_success TINYINT,
    OUT p_payment_id       BIGINT UNSIGNED,
    OUT p_status           VARCHAR(20),
    OUT p_transaction_ref  VARCHAR(40))
BEGIN
  DECLARE v_bstatus  VARCHAR(20);
  DECLARE v_amount   DECIMAL(10,2);
  DECLARE v_tickets  TINYINT UNSIGNED;
  DECLARE v_student  INT UNSIGNED;
  DECLARE v_event    INT UNSIGNED;
  DECLARE v_title    VARCHAR(150);
  DECLARE v_code     VARCHAR(24);
  DECLARE v_i        TINYINT DEFAULT 1;

  DECLARE EXIT HANDLER FOR SQLEXCEPTION
  BEGIN
    ROLLBACK;
    RESIGNAL;
  END;

  START TRANSACTION;

  SELECT booking_status, total_amount, number_of_tickets, student_id, event_id
    INTO v_bstatus, v_amount, v_tickets, v_student, v_event
  FROM bookings
  WHERE booking_id = p_booking_id
  FOR UPDATE;

  IF v_bstatus IS NULL THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'booking not found';
  END IF;
  IF v_bstatus <> 'pending' THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'only a pending booking can be paid';
  END IF;

  SELECT title INTO v_title FROM events WHERE event_id = v_event;

  SET p_transaction_ref = CONCAT('TXN-', DATE_FORMAT(NOW(), '%y%m%d%H%i%s'), '-',
                                 UPPER(SUBSTRING(REPLACE(UUID(), '-', ''), 1, 6)));

  IF p_simulate_success = 1 THEN

    INSERT INTO payments (booking_id, transaction_reference, amount, payment_method,
                          payment_status, payment_date, card_brand, card_last4)
    VALUES (p_booking_id, p_transaction_ref, v_amount, p_method,
            'successful', NOW(), p_card_brand, p_card_last4);
    SET p_payment_id = LAST_INSERT_ID();

    UPDATE bookings SET booking_status = 'confirmed' WHERE booking_id = p_booking_id;

    WHILE v_i <= v_tickets DO
      SET v_code = CONCAT('TKT-', UPPER(SUBSTRING(REPLACE(UUID(), '-', ''), 1, 10)));
      INSERT INTO tickets (booking_id, student_id, event_id,
                           ticket_code, qr_code, ticket_status)
      VALUES (p_booking_id, v_student, v_event,
              v_code, CONCAT('https://campushub.local/t/', v_code), 'valid');
      SET v_i = v_i + 1;
    END WHILE;

    INSERT INTO notifications (user_id, title, message, notification_type, booking_id, event_id)
    VALUES (v_student, 'Payment successful',
            CONCAT('Payment of ', FORMAT(v_amount, 2), ' EGP received for "', v_title,
                   '". ', v_tickets, ' ticket(s) issued - your QR codes are ready.'),
            'payment', p_booking_id, v_event);

    SET p_status = 'successful';

  ELSE

    INSERT INTO payments (booking_id, transaction_reference, amount, payment_method,
                          payment_status, payment_date, card_brand, card_last4)
    VALUES (p_booking_id, p_transaction_ref, v_amount, p_method,
            'failed', NOW(), p_card_brand, p_card_last4);
    SET p_payment_id = LAST_INSERT_ID();

    UPDATE bookings SET booking_status = 'expired' WHERE booking_id = p_booking_id;

    UPDATE events
       SET available_capacity = LEAST(total_capacity, available_capacity + v_tickets)
     WHERE event_id = v_event;

    INSERT INTO notifications (user_id, title, message, notification_type, booking_id, event_id)
    VALUES (v_student, 'Payment failed',
            CONCAT('The payment for "', v_title, '" was declined. Your ', v_tickets,
                   ' seat(s) have been released - you can try again.'),
            'payment', p_booking_id, v_event);

    SET p_status = 'failed';

  END IF;

  COMMIT;
END$$

CREATE PROCEDURE sp_request_cash_payment(
    IN  p_booking_id  BIGINT UNSIGNED,
    IN  p_student_id  INT UNSIGNED,
    OUT p_payment_id  BIGINT UNSIGNED,
    OUT p_reference   VARCHAR(40))
BEGIN
  DECLARE v_bstatus VARCHAR(20);
  DECLARE v_amount  DECIMAL(10,2);
  DECLARE v_owner   INT UNSIGNED;
  DECLARE v_event   INT UNSIGNED;
  DECLARE v_title   VARCHAR(150);
  DECLARE v_bref    VARCHAR(24);

  DECLARE EXIT HANDLER FOR SQLEXCEPTION
  BEGIN
    ROLLBACK;
    RESIGNAL;
  END;

  START TRANSACTION;

  SELECT booking_status, total_amount, student_id, event_id, booking_reference
    INTO v_bstatus, v_amount, v_owner, v_event, v_bref
  FROM bookings
  WHERE booking_id = p_booking_id
  FOR UPDATE;

  IF v_bstatus IS NULL THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'booking not found';
  END IF;
  IF v_owner <> p_student_id THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'this booking belongs to another student';
  END IF;
  IF v_bstatus <> 'pending' THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'only a pending booking can be paid';
  END IF;
  IF v_amount <= 0 THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'a free booking does not need a payment';
  END IF;
  IF EXISTS (SELECT 1 FROM payments
              WHERE booking_id = p_booking_id AND payment_status = 'pending') THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'this booking already has a pending payment';
  END IF;

  SELECT title INTO v_title FROM events WHERE event_id = v_event;

  SET p_reference = CONCAT('CASH-', DATE_FORMAT(NOW(), '%y%m%d%H%i%s'), '-',
                           UPPER(SUBSTRING(REPLACE(UUID(), '-', ''), 1, 6)));

  INSERT INTO payments (booking_id, transaction_reference, amount, payment_method,
                        payment_status, payment_date)
  VALUES (p_booking_id, p_reference, v_amount, 'cash', 'pending', NULL);
  SET p_payment_id = LAST_INSERT_ID();

  INSERT INTO notifications (user_id, title, message, notification_type, booking_id, event_id)
  VALUES (p_student_id, 'Cash payment requested',
          CONCAT('Pay ', FORMAT(v_amount, 2), ' EGP in cash at the admin office within 6 hours and show reference ',
                 v_bref, ' for "', v_title, '". Your seats are held until then.'),
          'payment', p_booking_id, v_event);

  COMMIT;
END$$

CREATE PROCEDURE sp_confirm_cash_payment(
    IN  p_booking_id BIGINT UNSIGNED,
    IN  p_admin_id   INT UNSIGNED,
    OUT p_message    VARCHAR(255))
BEGIN
  DECLARE v_role     VARCHAR(20);
  DECLARE v_bstatus  VARCHAR(20);
  DECLARE v_amount   DECIMAL(10,2);
  DECLARE v_tickets  TINYINT UNSIGNED;
  DECLARE v_student  INT UNSIGNED;
  DECLARE v_event    INT UNSIGNED;
  DECLARE v_title    VARCHAR(150);
  DECLARE v_payment  BIGINT UNSIGNED;
  DECLARE v_code     VARCHAR(24);
  DECLARE v_i        TINYINT DEFAULT 1;

  DECLARE EXIT HANDLER FOR SQLEXCEPTION
  BEGIN
    ROLLBACK;
    RESIGNAL;
  END;

  SELECT role INTO v_role FROM users WHERE user_id = p_admin_id;
  IF COALESCE(v_role, '') <> 'admin' THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'only an administrator can confirm a cash payment';
  END IF;

  START TRANSACTION;

  SELECT booking_status, total_amount, number_of_tickets, student_id, event_id
    INTO v_bstatus, v_amount, v_tickets, v_student, v_event
  FROM bookings
  WHERE booking_id = p_booking_id
  FOR UPDATE;

  IF v_bstatus IS NULL THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'booking not found';
  END IF;
  IF v_bstatus <> 'pending' THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'this booking is not waiting for a cash payment (it may have expired or been cancelled)';
  END IF;

  SELECT payment_id INTO v_payment
    FROM payments
   WHERE booking_id = p_booking_id AND payment_method = 'cash' AND payment_status = 'pending'
   ORDER BY payment_id DESC LIMIT 1;
  IF v_payment IS NULL THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'there is no pending cash payment for this booking';
  END IF;

  SELECT title INTO v_title FROM events WHERE event_id = v_event;

  UPDATE payments SET payment_status = 'successful', payment_date = NOW()
   WHERE payment_id = v_payment;

  UPDATE bookings SET booking_status = 'confirmed' WHERE booking_id = p_booking_id;

  WHILE v_i <= v_tickets DO
    SET v_code = CONCAT('TKT-', UPPER(SUBSTRING(REPLACE(UUID(), '-', ''), 1, 10)));
    INSERT INTO tickets (booking_id, student_id, event_id,
                         ticket_code, qr_code, ticket_status)
    VALUES (p_booking_id, v_student, v_event,
            v_code, CONCAT('https://campushub.local/t/', v_code), 'valid');
    SET v_i = v_i + 1;
  END WHILE;

  INSERT INTO notifications (user_id, title, message, notification_type, booking_id, event_id)
  VALUES (v_student, 'Cash payment received',
          CONCAT('Your cash payment of ', FORMAT(v_amount, 2), ' EGP for "', v_title,
                 '" was received. ', v_tickets, ' ticket(s) issued - your QR codes are ready.'),
          'payment', p_booking_id, v_event);

  SET p_message = CONCAT('OK - cash received, ', v_tickets, ' ticket(s) issued');

  COMMIT;
END$$

CREATE PROCEDURE sp_cancel_booking(
    IN  p_booking_id BIGINT UNSIGNED,
    IN  p_actor_id   INT UNSIGNED,
    IN  p_reason     VARCHAR(255),
    OUT p_refunded   DECIMAL(10,2),
    OUT p_message    VARCHAR(255))
BEGIN
  DECLARE v_bstatus   VARCHAR(20);
  DECLARE v_student   INT UNSIGNED;
  DECLARE v_event     INT UNSIGNED;
  DECLARE v_tickets   TINYINT UNSIGNED;
  DECLARE v_amount    DECIMAL(10,2);
  DECLARE v_starts    DATETIME;
  DECLARE v_actor_role VARCHAR(20);
  DECLARE v_pay_id    BIGINT UNSIGNED;
  DECLARE v_pay_status VARCHAR(20);
  DECLARE v_ref       VARCHAR(24);
  DECLARE v_title     VARCHAR(150);
  DECLARE v_hours     INT;

  DECLARE EXIT HANDLER FOR SQLEXCEPTION
  BEGIN
    ROLLBACK;
    RESIGNAL;
  END;

  START TRANSACTION;

  SELECT b.booking_status, b.student_id, b.event_id, b.number_of_tickets,
         b.total_amount, TIMESTAMP(e.event_date, e.start_time), b.booking_reference, e.title
    INTO v_bstatus, v_student, v_event, v_tickets,
         v_amount, v_starts, v_ref, v_title
  FROM bookings b
  JOIN events e ON e.event_id = b.event_id
  WHERE b.booking_id = p_booking_id
  FOR UPDATE;

  IF v_bstatus IS NULL THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'booking not found';
  END IF;

  SELECT role INTO v_actor_role FROM users WHERE user_id = p_actor_id;

  IF p_actor_id <> v_student AND COALESCE(v_actor_role, '') <> 'admin' THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'you are not allowed to cancel this booking';
  END IF;

  IF v_bstatus IN ('cancelled', 'expired') THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'this booking is already cancelled or expired';
  END IF;

  SET v_hours = TIMESTAMPDIFF(HOUR, NOW(), v_starts);

  IF COALESCE(v_actor_role, '') <> 'admin' AND v_hours < 24 THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'cancellation closes 24 hours before the event starts';
  END IF;

  SET p_refunded = 0.00;

  SELECT payment_id, payment_status INTO v_pay_id, v_pay_status
    FROM payments
   WHERE booking_id = p_booking_id AND payment_status = 'successful'
   LIMIT 1;

  IF v_pay_status = 'successful' THEN
    UPDATE payments SET payment_status = 'refunded' WHERE payment_id = v_pay_id;
    SET p_refunded = v_amount;
  END IF;

  UPDATE payments SET payment_status = 'failed'
   WHERE booking_id = p_booking_id AND payment_status = 'pending';

  UPDATE bookings SET booking_status = 'cancelled' WHERE booking_id = p_booking_id;

  UPDATE tickets SET ticket_status = 'cancelled'
   WHERE booking_id = p_booking_id AND ticket_status = 'valid';

  UPDATE events
     SET available_capacity = LEAST(total_capacity, available_capacity + v_tickets)
   WHERE event_id = v_event;

  INSERT INTO notifications (user_id, title, message, notification_type, booking_id, event_id)
  VALUES (v_student, 'Booking cancelled',
          CONCAT('Booking ', v_ref, ' for "', v_title, '" was cancelled',
                 IF(p_refunded > 0,
                    CONCAT('. Refund issued: ', FORMAT(p_refunded, 2), ' EGP.'),
                    '. No refund was due.'),
                 IFNULL(CONCAT(' Reason: ', p_reason), '')),
          'booking', p_booking_id, v_event);

  SET p_message = CONCAT('Booking ', v_ref, ' cancelled. Refunded: ',
                         FORMAT(p_refunded, 2), ' EGP.');

  COMMIT;
END$$

CREATE PROCEDURE sp_expire_stale_bookings(
    IN  p_minutes INT,
    OUT p_expired INT)
BEGIN
  DECLARE v_done    INT DEFAULT 0;
  DECLARE v_bid     BIGINT UNSIGNED;
  DECLARE v_event   INT UNSIGNED;
  DECLARE v_tickets TINYINT UNSIGNED;
  DECLARE v_student INT UNSIGNED;
  DECLARE v_ref     VARCHAR(24);

  DECLARE cur CURSOR FOR
    SELECT b.booking_id, b.event_id, b.number_of_tickets, b.student_id, b.booking_reference
      FROM bookings b
     WHERE b.booking_status = 'pending'
       AND b.booking_date < NOW() - INTERVAL
           (CASE WHEN EXISTS (SELECT 1 FROM payments p
                               WHERE p.booking_id = b.booking_id
                                 AND p.payment_method = 'cash'
                                 AND p.payment_status = 'pending')
                 THEN 360 ELSE p_minutes END) MINUTE;

  DECLARE CONTINUE HANDLER FOR NOT FOUND SET v_done = 1;

  SET p_expired = 0;

  OPEN cur;

  expire_loop: LOOP
    FETCH cur INTO v_bid, v_event, v_tickets, v_student, v_ref;
    IF v_done = 1 THEN
      LEAVE expire_loop;
    END IF;

    START TRANSACTION;

      UPDATE bookings SET booking_status = 'expired'
       WHERE booking_id = v_bid AND booking_status = 'pending';

      IF ROW_COUNT() = 1 THEN
        UPDATE payments SET payment_status = 'failed'
         WHERE booking_id = v_bid AND payment_status = 'pending';

        UPDATE events
           SET available_capacity = LEAST(total_capacity, available_capacity + v_tickets)
         WHERE event_id = v_event;

        INSERT INTO notifications (user_id, title, message, notification_type, booking_id, event_id)
        VALUES (v_student, 'Booking expired',
                CONCAT('Booking ', v_ref, ' expired because the payment was not completed in time. The seats have been released.'),
                'booking', v_bid, v_event);

        SET p_expired = p_expired + 1;
      END IF;

    COMMIT;
  END LOOP;

  CLOSE cur;
END$$

CREATE PROCEDURE sp_check_in_ticket(
    IN  p_ticket_code VARCHAR(24),
    IN  p_staff_id    INT UNSIGNED,
    OUT p_result      VARCHAR(255))
BEGIN
  DECLARE v_status  VARCHAR(20);
  DECLARE v_event   INT UNSIGNED;
  DECLARE v_student INT UNSIGNED;
  DECLARE v_staff   VARCHAR(20);

  DECLARE EXIT HANDLER FOR SQLEXCEPTION
  BEGIN
    ROLLBACK;
    RESIGNAL;
  END;

  SELECT role INTO v_staff FROM users WHERE user_id = p_staff_id;

  IF COALESCE(v_staff, '') <> 'admin' THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = 'only an administrator can check tickets in';
  END IF;

  START TRANSACTION;

  SELECT ticket_status, event_id, student_id
    INTO v_status, v_event, v_student
  FROM tickets
  WHERE ticket_code = p_ticket_code
  FOR UPDATE;

  IF v_status IS NULL THEN
    SET p_result = 'INVALID - no such ticket code';
    ROLLBACK;
  ELSEIF v_status = 'cancelled' THEN
    SET p_result = 'REJECTED - this ticket was cancelled';
    ROLLBACK;
  ELSEIF v_status = 'used' THEN
    SET p_result = 'REJECTED - this ticket was already checked in';
    ROLLBACK;
  ELSE
    UPDATE tickets
       SET ticket_status = 'used', checked_in_at = NOW()
     WHERE ticket_code = p_ticket_code;
    SET p_result = 'OK - checked in';
    COMMIT;
  END IF;
END$$

CREATE PROCEDURE sp_close_finished_events(OUT p_closed INT)
BEGIN
  UPDATE events
     SET event_status = 'completed'
   WHERE event_status = 'published'
     AND TIMESTAMP(event_date, end_time) < NOW();

  SET p_closed = ROW_COUNT();
END$$

CREATE PROCEDURE sp_send_event_reminders(IN p_now DATETIME, IN p_minutes INT, OUT p_sent INT)
BEGIN
  INSERT INTO notifications (user_id, title, message, notification_type, booking_id, event_id, email_sent)
  SELECT r.student_id,
         'Event starting soon',
         CONCAT('Reminder: "', r.title, '" starts at ',
                TIME_FORMAT(r.start_time, '%l:%i %p'), ' today at ',
                r.venue_name, ', ', r.building,
                '. Your tickets are in My Tickets.'),
         'reminder', r.booking_id, r.event_id, FALSE
    FROM (
          SELECT b.student_id, e.event_id, e.title, e.start_time, v.venue_name, v.building,
                 MIN(b.booking_id) AS booking_id
            FROM bookings b
            JOIN events e ON e.event_id = b.event_id
            JOIN venues v ON v.venue_id = e.venue_id
           WHERE b.booking_status = 'confirmed'
             AND e.event_status = 'published'
             AND TIMESTAMP(e.event_date, e.start_time) > p_now
             AND TIMESTAMP(e.event_date, e.start_time) <= DATE_ADD(p_now, INTERVAL p_minutes MINUTE)
           GROUP BY b.student_id, e.event_id, e.title, e.start_time, v.venue_name, v.building
         ) r
   WHERE NOT EXISTS (SELECT 1 FROM notifications n
                      WHERE n.user_id = r.student_id
                        AND n.event_id = r.event_id
                        AND n.notification_type = 'reminder');
  SET p_sent = ROW_COUNT();
END$$

DELIMITER ;

USE campushub_v2;

SET @campushub_seed_mode = 1;

DELETE FROM notifications;
DELETE FROM tickets;
DELETE FROM payments;
DELETE FROM bookings;
DELETE FROM events;
DELETE FROM venues;
DELETE FROM categories;
DELETE FROM users;

ALTER TABLE users         AUTO_INCREMENT = 100;
ALTER TABLE categories    AUTO_INCREMENT = 100;
ALTER TABLE venues        AUTO_INCREMENT = 100;
ALTER TABLE events        AUTO_INCREMENT = 100;
ALTER TABLE bookings      AUTO_INCREMENT = 2000;
ALTER TABLE payments      AUTO_INCREMENT = 3000;
ALTER TABLE tickets       AUTO_INCREMENT = 5000;
ALTER TABLE notifications AUTO_INCREMENT = 8000;

INSERT INTO users (user_id, full_name, email, password_hash, university_id, phone, role, account_status) VALUES
(1,  'Mohamed Kilany',    'mohamed.kilany@campushub.edu', '$2b$10$1fdA8F0XtcNRVVfprPICA.xEr0cQxsj70xD2/bit9QrhhqOMNmM.y', NULL, NULL, 'admin', 'active'),
(3,  'Sara Ahmed',        'sara.ahmed@campushub.edu',   '$2b$10$JyFXhPZsZG/TR7pBWT0dV.6abowhyCCFrrGUlPLWF9jRROHB41H4u', '20230145', '+201011110003', 'student', 'active'),
(4,  'Omar Khaled',       'omar.khaled@campushub.edu',  '$2b$10$JyFXhPZsZG/TR7pBWT0dV.6abowhyCCFrrGUlPLWF9jRROHB41H4u', '20230146', '+201011110004', 'student', 'active'),
(5,  'Nour Hassan',       'nour.hassan@campushub.edu',  '$2b$10$JyFXhPZsZG/TR7pBWT0dV.6abowhyCCFrrGUlPLWF9jRROHB41H4u', '20230147', '+201011110005', 'student', 'active'),
(6,  'Youssef Ibrahim',   'youssef.ibrahim@campushub.edu', '$2b$10$JyFXhPZsZG/TR7pBWT0dV.6abowhyCCFrrGUlPLWF9jRROHB41H4u', '20230148', '+201011110006', 'student', 'active'),
(7,  'Mariam Adel',       'mariam.adel@campushub.edu',  '$2b$10$JyFXhPZsZG/TR7pBWT0dV.6abowhyCCFrrGUlPLWF9jRROHB41H4u', '20230149', '+201011110007', 'student', 'active'),
(8,  'Ahmed Samir',       'ahmed.samir@campushub.edu',  '$2b$10$JyFXhPZsZG/TR7pBWT0dV.6abowhyCCFrrGUlPLWF9jRROHB41H4u', '20230150', '+201011110008', 'student', 'active'),
(9,  'Salma Mostafa',     'salma.mostafa@campushub.edu', '$2b$10$JyFXhPZsZG/TR7pBWT0dV.6abowhyCCFrrGUlPLWF9jRROHB41H4u', '20230151', '+201011110009', 'student', 'active'),
(10, 'Karim Nabil',       'karim.nabil@campushub.edu',  '$2b$10$JyFXhPZsZG/TR7pBWT0dV.6abowhyCCFrrGUlPLWF9jRROHB41H4u', '20230152', '+201011110010', 'student', 'active'),
(11, 'Habiba Tarek',      'habiba.tarek@campushub.edu', '$2b$10$JyFXhPZsZG/TR7pBWT0dV.6abowhyCCFrrGUlPLWF9jRROHB41H4u', '20230153', '+201011110011', 'student', 'active'),
(12, 'Ziad Farouk',       'ziad.farouk@campushub.edu',  '$2b$10$JyFXhPZsZG/TR7pBWT0dV.6abowhyCCFrrGUlPLWF9jRROHB41H4u', '20230154', '+201011110012', 'student', 'active'),
(13, 'Aya Mahmoud',       'aya.mahmoud@campushub.edu',  '$2b$10$JyFXhPZsZG/TR7pBWT0dV.6abowhyCCFrrGUlPLWF9jRROHB41H4u', '20230155', '+201011110013', 'student', 'active'),
(14, 'Mahmoud Ezzat',     'mahmoud.ezzat@campushub.edu', '$2b$10$JyFXhPZsZG/TR7pBWT0dV.6abowhyCCFrrGUlPLWF9jRROHB41H4u', '20230156', '+201011110014', 'student', 'active'),
(15, 'Hassan Ali',        'hassan.ali@campushub.edu',   '$2b$10$JyFXhPZsZG/TR7pBWT0dV.6abowhyCCFrrGUlPLWF9jRROHB41H4u', '20230157', '+201011110015', 'student', 'suspended'),
(16, 'Eyad Admin',        'eyadadmin@gmail.com',        '$2b$10$iKK5LSpdrOiJ.hjbXbdFtuEhu7ipOeoL9PG9Up4bNpCZJ/IkuuuPm', NULL, NULL, 'admin', 'active');

INSERT INTO categories (category_id, category_name, description) VALUES
(1, 'Technology',    'Artificial intelligence, software, robotics and everything digital'),
(2, 'Sports',        'Tournaments, matches and fitness activities'),
(3, 'Workshops',     'Hands-on training sessions with limited seats'),
(4, 'Entertainment', 'Concerts, cinema nights, trips and social events'),
(5, 'Academic',      'Career days, competitions and study support'),
(6, 'Cultural',      'Festivals, heritage walks and cultural exchange');

INSERT INTO venues (venue_id, venue_name, building, location_details, capacity, description) VALUES
(1, 'Grand Auditorium',      'Main Building',              'Ground floor, next to the main entrance', 600, 'Main hall with stage, professional sound and projection'),
(2, 'Conference Hall A',     'Faculty of Engineering',      'Second floor, room 210',                  250, 'Conference hall with round tables and a projector'),
(3, 'Sports Complex',        'Campus North',                'Behind the parking area',                 800, 'Indoor stadium with seating and changing rooms'),
(4, 'Innovation Hub',        'Library Building',            'First floor, glass wing',                 120, 'Open space for hackathons and tech talks'),
(5, 'Open Air Theatre',      'Campus Gardens',              'Central garden, beside the fountain',     400, 'Outdoor amphitheatre used for festivals and cinema nights'),
(6, 'Lab 204',               'Faculty of Computers & AI',   'Second floor, lab 204',                    45, 'Computer lab with 40 workstations'),
(7, 'Student Activity Center','Campus South',               'First floor, activities hall',            180, 'Multipurpose hall for workshops and club activities');

INSERT INTO events (event_id, title, description, category_id, venue_id, admin_id,
                    event_date, start_time, end_time, registration_deadline,
                    total_capacity, available_capacity, ticket_price, event_image,
                    event_status) VALUES
(1, 'AI & Machine Learning Bootcamp',
    'A three-hour intensive bootcamp covering the machine learning workflow: data preparation, model training, evaluation and deployment. Bring a laptop; Python basics are recommended. Certificates are issued to attendees.',
    1, 4, 1, DATE_ADD(CURDATE(), INTERVAL 12 DAY), '18:00:00', '21:00:00',
    TIMESTAMP(DATE_ADD(CURDATE(), INTERVAL 10 DAY), '23:59:00'),
    100, 100, 150.00, '/images/events/ai-bootcamp.jpg', 'published'),

(2, 'Interfaculty Football Cup',
    'The annual five-a-side tournament between faculties. 16 teams, group stage followed by knockout rounds. Registration is per team; each ticket covers one player for the full tournament.',
    2, 3, 1, DATE_ADD(CURDATE(), INTERVAL 20 DAY), '15:00:00', '18:00:00',
    TIMESTAMP(DATE_ADD(CURDATE(), INTERVAL 17 DAY), '23:59:00'),
    300, 300, 50.00, '/images/events/football-cup.jpg', 'published'),

(3, 'Startup Pitch Night',
    'Ten student teams pitch to a panel of investors and faculty mentors. Networking session afterwards with the Egyptian startup community. Open to all faculties.',
    1, 2, 1, DATE_ADD(CURDATE(), INTERVAL 7 DAY), '17:00:00', '20:00:00',
    TIMESTAMP(DATE_ADD(CURDATE(), INTERVAL 5 DAY), '23:59:00'),
    180, 180, 100.00, '/images/events/pitch-night.jpg', 'published'),

(4, 'Cybersecurity Hands-on Workshop',
    'Practical session on web application security: SQL injection, XSS, broken authentication and how to fix them. Includes a capture-the-flag exercise on a sandboxed environment.',
    3, 6, 1, DATE_ADD(CURDATE(), INTERVAL 5 DAY), '10:00:00', '14:00:00',
    TIMESTAMP(DATE_ADD(CURDATE(), INTERVAL 4 DAY), '23:59:00'),
    40, 40, 250.00, '/images/events/cybersecurity.jpg', 'published'),

(5, 'Spring Cultural Festival',
    'A full day of music, theatre, food stalls and art exhibitions from student clubs, closing with a concert on the main stage.',
    6, 5, 1, DATE_ADD(CURDATE(), INTERVAL 30 DAY), '16:00:00', '22:00:00',
    TIMESTAMP(DATE_ADD(CURDATE(), INTERVAL 27 DAY), '23:59:00'),
    350, 350, 75.00, '/images/events/cultural-festival.jpg', 'published'),

(6, 'Career Fair 2027',
    'Meet more than 40 companies recruiting interns and fresh graduates. Bring printed CVs; interview corners are available on site. Free entry with a student ticket.',
    5, 2, 1, DATE_ADD(CURDATE(), INTERVAL 25 DAY), '09:00:00', '16:00:00',
    TIMESTAMP(DATE_ADD(CURDATE(), INTERVAL 22 DAY), '23:59:00'),
    220, 220, 0.00, '/images/events/career-fair.jpg', 'published'),

(7, 'Robotics & IoT Expo',
    'Student-built robots, drones and IoT projects on display, with live demos every hour and a mini competition for the best prototype.',
    1, 7, 1, DATE_ADD(CURDATE(), INTERVAL 15 DAY), '11:00:00', '18:00:00',
    TIMESTAMP(DATE_ADD(CURDATE(), INTERVAL 13 DAY), '23:59:00'),
    150, 150, 120.00, '/images/events/robotics-expo.jpg', 'published'),

(8, 'Public Speaking Masterclass',
    'A practical masterclass on structuring a talk, controlling nerves and handling questions, ending with a two-minute speech from every participant.',
    3, 4, 1, DATE_ADD(CURDATE(), INTERVAL 3 DAY), '13:00:00', '16:00:00',
    TIMESTAMP(DATE_ADD(CURDATE(), INTERVAL 2 DAY), '23:59:00'),
    40, 40, 200.00, '/images/events/public-speaking.jpg', 'published'),

(9, 'Open Air Cinema Night',
    'Screening of a classic film under the stars with free popcorn for the first 100 attendees. Bring a blanket.',
    4, 5, 1, DATE_ADD(CURDATE(), INTERVAL 10 DAY), '19:00:00', '22:30:00',
    TIMESTAMP(DATE_ADD(CURDATE(), INTERVAL 9 DAY), '23:59:00'),
    250, 250, 60.00, '/images/events/cinema-night.jpg', 'published'),

(10, 'Photography Walk: Old Cairo',
    'Guided photo walk through Historic Cairo with a professional photographer. Limited to 30 participants to keep the group small.',
    6, 7, 1, DATE_ADD(CURDATE(), INTERVAL 18 DAY), '08:00:00', '13:00:00',
    TIMESTAMP(DATE_ADD(CURDATE(), INTERVAL 15 DAY), '23:59:00'),
    30, 30, 180.00, '/images/events/photo-walk.jpg', 'published'),

(11, 'Esports Tournament',
    'Draft event: FIFA and Valorant brackets, still waiting for the lab booking to be confirmed.',
    4, 4, 1, DATE_ADD(CURDATE(), INTERVAL 22 DAY), '12:00:00', '20:00:00',
    TIMESTAMP(DATE_ADD(CURDATE(), INTERVAL 20 DAY), '23:59:00'),
    100, 100, 90.00, '/images/events/esports.jpg', 'draft'),

(12, 'Desert Trip: Fayoum',
    'Cancelled by the organiser because the transport company withdrew. All paid bookings were refunded.',
    4, 5, 1, DATE_ADD(CURDATE(), INTERVAL 9 DAY), '07:00:00', '19:00:00',
    TIMESTAMP(DATE_ADD(CURDATE(), INTERVAL 7 DAY), '23:59:00'),
    200, 200, 300.00, '/images/events/desert-trip.jpg', 'cancelled'),

(13, 'Hackathon 2026',
    '36-hour hackathon on smart campus solutions. 24 teams, mentors from industry, and prizes for the top three projects.',
    1, 4, 1, DATE_SUB(CURDATE(), INTERVAL 30 DAY), '09:00:00', '21:00:00',
    TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 32 DAY), '23:59:00'),
    120, 120, 50.00, '/images/events/hackathon.jpg', 'completed'),

(14, 'Final Exams Prep Marathon',
    'Two weeks of revision sessions with senior students and teaching assistants, free for all students.',
    5, 2, 1, DATE_SUB(CURDATE(), INTERVAL 14 DAY), '10:00:00', '18:00:00',
    TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 16 DAY), '23:59:00'),
    100, 100, 0.00, '/images/events/exam-prep.jpg', 'completed');

INSERT INTO bookings (booking_id, booking_reference, student_id, event_id, booking_date,
                      number_of_tickets, total_amount, booking_status) VALUES
(2001, 'CH-2026-1001', 3,  13, DATE_SUB(NOW(), INTERVAL 32 DAY), 2, 100.00, 'confirmed'),
(2002, 'CH-2026-1002', 4,  13, DATE_SUB(NOW(), INTERVAL 31 DAY), 1,  50.00, 'confirmed'),
(2003, 'CH-2026-1003', 5,  13, DATE_SUB(NOW(), INTERVAL 31 DAY), 1,  50.00, 'confirmed'),
(2004, 'CH-2026-1004', 6,  13, DATE_SUB(NOW(), INTERVAL 30 DAY), 1,  50.00, 'cancelled'),

(2005, 'CH-2026-1005', 7,  14, DATE_SUB(NOW(), INTERVAL 16 DAY), 1,   0.00, 'confirmed'),
(2006, 'CH-2026-1006', 9,  14, DATE_SUB(NOW(), INTERVAL 15 DAY), 1,   0.00, 'confirmed'),

(2007, 'CH-2026-1007', 3,   1, DATE_SUB(NOW(), INTERVAL 2 DAY),  2, 300.00, 'confirmed'),
(2008, 'CH-2026-1008', 4,   1, DATE_SUB(NOW(), INTERVAL 1 DAY),  1, 150.00, 'confirmed'),
(2009, 'CH-2026-1009', 5,   1, DATE_SUB(NOW(), INTERVAL 1 DAY),  2, 300.00, 'confirmed'),
(2010, 'CH-2026-1010', 6,   1, DATE_SUB(NOW(), INTERVAL 40 MINUTE), 1, 150.00, 'pending'),
(2011, 'CH-2026-1011', 7,   1, DATE_SUB(NOW(), INTERVAL 3 DAY),  1, 150.00, 'cancelled'),

(2012, 'CH-2026-1012', 8,   2, DATE_SUB(NOW(), INTERVAL 1 DAY),  2, 100.00, 'confirmed'),
(2013, 'CH-2026-1013', 14,  2, DATE_SUB(NOW(), INTERVAL 6 HOUR), 2, 100.00, 'confirmed'),

(2014, 'CH-2026-1014', 9,   3, DATE_SUB(NOW(), INTERVAL 12 HOUR), 2, 200.00, 'confirmed'),
(2015, 'CH-2026-1015', 11,  3, DATE_SUB(NOW(), INTERVAL 5 MINUTE), 1, 100.00, 'pending'),

(2016, 'CH-2026-1016', 10,  4, DATE_SUB(NOW(), INTERVAL 2 DAY),  1, 250.00, 'confirmed'),
(2017, 'CH-2026-1017', 12,  4, DATE_SUB(NOW(), INTERVAL 2 DAY),  1, 250.00, 'confirmed'),
(2018, 'CH-2026-1018', 13,  4, DATE_SUB(NOW(), INTERVAL 1 DAY),  2, 500.00, 'confirmed'),

(2019, 'CH-2026-1019', 3,   5, DATE_SUB(NOW(), INTERVAL 1 DAY),  3, 225.00, 'confirmed'),
(2020, 'CH-2026-1020', 13,  5, DATE_SUB(NOW(), INTERVAL 5 HOUR), 2, 150.00, 'confirmed'),
(2021, 'CH-2026-1021', 14,  5, DATE_SUB(NOW(), INTERVAL 3 HOUR), 1,  75.00, 'confirmed'),

(2022, 'CH-2026-1022', 4,   9, DATE_SUB(NOW(), INTERVAL 2 HOUR), 2, 120.00, 'confirmed'),

(2023, 'CH-2026-1023', 9,  10, DATE_SUB(NOW(), INTERVAL 8 HOUR), 1, 180.00, 'confirmed'),

(2024, 'CH-2026-1024', 5,   8, DATE_SUB(NOW(), INTERVAL 4 HOUR), 1, 200.00, 'confirmed');

INSERT INTO payments (payment_id, booking_id, transaction_reference, amount, payment_method,
                      payment_status, payment_date, card_brand, card_last4) VALUES
(3001, 2001, 'TXN-20261028-0001', 100.00, 'card', 'successful', DATE_SUB(NOW(), INTERVAL 32 DAY), 'Visa',       '4242'),
(3002, 2002, 'TXN-20261029-0002',  50.00, 'card', 'successful', DATE_SUB(NOW(), INTERVAL 31 DAY), 'Mastercard', '4444'),
(3003, 2003, 'TXN-20261029-0003',  50.00, 'card', 'successful', DATE_SUB(NOW(), INTERVAL 31 DAY), 'Visa',       '4242'),
(3004, 2004, 'TXN-20261030-0004',  50.00, 'card', 'refunded',   DATE_SUB(NOW(), INTERVAL 30 DAY), 'Visa',       '1881'),
(3005, 2007, 'TXN-20261127-0005', 300.00, 'card', 'successful', DATE_SUB(NOW(), INTERVAL 2 DAY),  'Visa',       '4242'),
(3006, 2008, 'TXN-20261128-0006', 150.00, 'card', 'successful', DATE_SUB(NOW(), INTERVAL 1 DAY),  'Mastercard', '5555'),
(3007, 2009, 'TXN-20261128-0007', 300.00, 'card', 'successful', DATE_SUB(NOW(), INTERVAL 1 DAY),  'Visa',       '4242'),
(3008, 2010, 'TXN-20261129-0008', 150.00, 'card', 'pending',    NULL,                              'Visa',       '4000'),
(3009, 2011, 'TXN-20261126-0009', 150.00, 'card', 'refunded',   DATE_SUB(NOW(), INTERVAL 3 DAY),  'Visa',       '1881'),
(3010, 2012, 'TXN-20261128-0010', 100.00, 'card', 'successful', DATE_SUB(NOW(), INTERVAL 1 DAY),  'Visa',       '4242'),
(3011, 2013, 'TXN-20261129-0011', 100.00, 'card', 'successful', DATE_SUB(NOW(), INTERVAL 6 HOUR), 'Mastercard', '4444'),
(3012, 2014, 'TXN-20261129-0012', 200.00, 'card', 'successful', DATE_SUB(NOW(), INTERVAL 12 HOUR),'Visa',       '4242'),
(3013, 2015, 'TXN-20261129-0013', 100.00, 'card', 'pending',    NULL,                              'Mastercard', '5555'),
(3014, 2016, 'TXN-20261127-0014', 250.00, 'card', 'successful', DATE_SUB(NOW(), INTERVAL 2 DAY),  'Visa',       '4242'),
(3015, 2017, 'TXN-20261127-0015', 250.00, 'card', 'successful', DATE_SUB(NOW(), INTERVAL 2 DAY),  'Mastercard', '4444'),
(3016, 2018, 'TXN-20261128-0016', 500.00, 'card', 'successful', DATE_SUB(NOW(), INTERVAL 1 DAY),  'Visa',       '4242'),
(3017, 2019, 'TXN-20261128-0017', 225.00, 'card', 'successful', DATE_SUB(NOW(), INTERVAL 1 DAY),  'Visa',       '4242'),
(3018, 2020, 'TXN-20261129-0018', 150.00, 'wallet', 'successful', DATE_SUB(NOW(), INTERVAL 5 HOUR),'Visa',      '4242'),
(3019, 2021, 'TXN-20261129-0019',  75.00, 'card', 'successful', DATE_SUB(NOW(), INTERVAL 3 HOUR), 'Mastercard', '4444'),
(3020, 2022, 'TXN-20261129-0020', 120.00, 'card', 'successful', DATE_SUB(NOW(), INTERVAL 2 HOUR), 'Visa',       '4242'),
(3021, 2023, 'TXN-20261129-0021', 180.00, 'card', 'successful', DATE_SUB(NOW(), INTERVAL 8 HOUR), 'Visa',       '4242'),
(3022, 2024, 'TXN-20261129-0022', 200.00, 'card', 'successful', DATE_SUB(NOW(), INTERVAL 4 HOUR), 'Mastercard', '5555');

INSERT INTO tickets (booking_id, student_id, event_id, ticket_code, qr_code, ticket_status)
SELECT b.booking_id,
       b.student_id,
       b.event_id,
       CONCAT('TKT-', SUBSTRING(b.booking_reference, 4), '-', n.n),
       NULL,
       'valid'
FROM bookings b
JOIN (SELECT 1 AS n UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4
      UNION ALL SELECT 5 UNION ALL SELECT 6 UNION ALL SELECT 7 UNION ALL SELECT 8
      UNION ALL SELECT 9 UNION ALL SELECT 10) n
  ON n.n <= b.number_of_tickets
WHERE b.booking_status = 'confirmed'
ORDER BY b.booking_id, n.n;

UPDATE tickets t
JOIN events e ON e.event_id = t.event_id
   SET t.ticket_status = 'used',
       t.checked_in_at = TIMESTAMP(e.event_date, e.start_time)
 WHERE e.event_status = 'completed'
   AND t.ticket_status = 'valid';

INSERT INTO notifications (user_id, title, message, notification_type, is_read, booking_id, event_id, created_at) VALUES
(3,  'Payment successful', 'Payment of 300.00 EGP received for "AI & Machine Learning Bootcamp". 2 ticket(s) issued.', 'payment', 1, 2007, 1,  DATE_SUB(NOW(), INTERVAL 2 DAY)),
(3,  'Event reminder',     '"Spring Cultural Festival" starts in 30 days. Your 3 tickets are ready in My Tickets.', 'reminder', 0, 2019, 5, DATE_SUB(NOW(), INTERVAL 5 HOUR)),
(4,  'Payment successful', 'Payment of 150.00 EGP received for "AI & Machine Learning Bootcamp". 1 ticket(s) issued.', 'payment', 1, 2008, 1,  DATE_SUB(NOW(), INTERVAL 1 DAY)),
(5,  'Payment successful', 'Payment of 200.00 EGP received for "Public Speaking Masterclass". 1 ticket(s) issued.', 'payment', 0, 2024, 8, DATE_SUB(NOW(), INTERVAL 4 HOUR)),
(11, 'Booking created - payment pending', 'Booking CH-2026-1015 for "Startup Pitch Night" holds 1 ticket(s). Complete the payment within 15 minutes.', 'booking', 0, 2015, 3, DATE_SUB(NOW(), INTERVAL 5 MINUTE)),
(6,  'Booking cancelled',  'Booking CH-2026-1010 for "AI & Machine Learning Bootcamp" expired because the payment was not completed in time.', 'booking', 0, 2010, 1, DATE_SUB(NOW(), INTERVAL 25 MINUTE)),
(7,  'Booking cancelled',  'Booking CH-2026-1011 for "AI & Machine Learning Bootcamp" was cancelled. Refund issued: 150.00 EGP.', 'booking', 1, 2011, 1, DATE_SUB(NOW(), INTERVAL 3 DAY)),
(1,  'New booking received', 'Sara Ahmed booked 2 tickets for "AI & Machine Learning Bootcamp".', 'booking', 1, 2007, 1, DATE_SUB(NOW(), INTERVAL 2 DAY)),
(1,  'Event sold out soon', '"Cybersecurity Hands-on Workshop" is at 87% occupancy. Consider opening a second session.', 'event', 0, NULL, 4, DATE_SUB(NOW(), INTERVAL 1 DAY)),
(9,  'Payment successful', 'Payment of 180.00 EGP received for "Photography Walk: Old Cairo". 1 ticket(s) issued.', 'payment', 0, 2023, 10, DATE_SUB(NOW(), INTERVAL 8 HOUR));

UPDATE events e
   SET e.available_capacity = e.total_capacity - COALESCE((
         SELECT SUM(b.number_of_tickets)
           FROM bookings b
          WHERE b.event_id = e.event_id
            AND b.booking_status IN ('pending', 'confirmed')), 0);

SET @campushub_seed_mode = NULL;

SELECT 'users'         AS table_name, COUNT(*) AS rows_loaded FROM users
UNION ALL SELECT 'categories',    COUNT(*) FROM categories
UNION ALL SELECT 'venues',        COUNT(*) FROM venues
UNION ALL SELECT 'events',        COUNT(*) FROM events
UNION ALL SELECT 'bookings',      COUNT(*) FROM bookings
UNION ALL SELECT 'payments',      COUNT(*) FROM payments
UNION ALL SELECT 'tickets',       COUNT(*) FROM tickets
UNION ALL SELECT 'notifications', COUNT(*) FROM notifications;

