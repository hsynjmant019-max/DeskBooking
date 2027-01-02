-- ==========================================================
-- Co-Working Space Desk & Meeting Pod Booking (T09)
-- DDL Schema + sample data (MySQL)
-- Run this file in phpMyAdmin (SQL tab) or in the MySQL console
-- WARNING: it deletes the old desk_booking database and creates it again
-- ==========================================================

DROP DATABASE IF EXISTS desk_booking;
CREATE DATABASE desk_booking;
USE desk_booking;

-- ---------- Table 1: workspace_units (parent table) ----------
-- unit_type is 'DESK' (class HotDesk) or 'POD' (class MeetingPod)
-- has_monitor is used by desks, has_projector by pods
CREATE TABLE workspace_units
( unit_id       INT NOT NULL AUTO_INCREMENT,
  unit_name     VARCHAR(50) NOT NULL,
  unit_type     VARCHAR(10) NOT NULL,
  floor_no      INT NOT NULL DEFAULT 1,
  capacity      INT NOT NULL DEFAULT 1,
  has_monitor   BIT NOT NULL DEFAULT 0,
  has_projector BIT NOT NULL DEFAULT 0,
  PRIMARY KEY (unit_id),
  CONSTRAINT uq_unit_name UNIQUE (unit_name),
  CONSTRAINT chk_unit_type CHECK (unit_type IN ('DESK', 'POD')),
  CONSTRAINT chk_capacity CHECK (capacity >= 1)
) Engine= InnoDB;

-- ---------- Table 2: member_subscriptions (parent table) ----------
-- A member can book only if is_active = 1 and the booking day
-- is between start_date and end_date
CREATE TABLE member_subscriptions
( member_id  INT NOT NULL AUTO_INCREMENT,
  user_name  VARCHAR(50) NOT NULL,
  full_name  VARCHAR(100) NOT NULL,
  plan_name  VARCHAR(20) NOT NULL DEFAULT 'TRIAL',
  start_date DATE NOT NULL,
  end_date   DATE NOT NULL,
  is_active  BIT NOT NULL DEFAULT 1,
  PRIMARY KEY (member_id),
  CONSTRAINT uq_user_name UNIQUE (user_name),
  CONSTRAINT chk_member_dates CHECK (end_date >= start_date)
) Engine= InnoDB;

-- ---------- Table 3: pod_bookings (child of tables 1 and 2) ----------
CREATE TABLE pod_bookings
( booking_id   INT NOT NULL AUTO_INCREMENT,
  member_id    INT NOT NULL,
  unit_id      INT NOT NULL,
  booking_date DATE NOT NULL,
  start_time   TIME NOT NULL,
  end_time     TIME NOT NULL,
  people_count INT NOT NULL DEFAULT 1,
  created_at   DATETIME DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (booking_id),
  CONSTRAINT fk_booking_member FOREIGN KEY (member_id)
      REFERENCES member_subscriptions(member_id) ON UPDATE CASCADE ON DELETE CASCADE,
  CONSTRAINT fk_booking_unit FOREIGN KEY (unit_id)
      REFERENCES workspace_units(unit_id) ON UPDATE CASCADE ON DELETE CASCADE,
  CONSTRAINT chk_booking_time CHECK (end_time > start_time),
  CONSTRAINT chk_people CHECK (people_count >= 1)
) Engine= InnoDB;

-- Index to make the "is this unit free?" search fast
CREATE INDEX idx_unit_date ON pod_bookings (unit_id, booking_date);

-- ---------- Table 4: usage_sessions (child of table 3) ----------
-- One row for each booking that was really used (check in / check out)
CREATE TABLE usage_sessions
( session_id INT NOT NULL AUTO_INCREMENT,
  booking_id INT NOT NULL,
  check_in   DATETIME NOT NULL,
  check_out  DATETIME NULL,
  PRIMARY KEY (session_id),
  CONSTRAINT uq_session_booking UNIQUE (booking_id),
  CONSTRAINT fk_session_booking FOREIGN KEY (booking_id)
      REFERENCES pod_bookings(booking_id) ON UPDATE CASCADE ON DELETE CASCADE
) Engine= InnoDB;

-- ---------- Sample data ----------
INSERT INTO workspace_units (unit_name, unit_type, floor_no, capacity, has_monitor, has_projector) VALUES
('Desk A1',    'DESK', 1, 1,  1, 0),
('Desk A2',    'DESK', 1, 1,  0, 0),
('Desk A3',    'DESK', 1, 1,  1, 0),
('Desk B1',    'DESK', 2, 1,  1, 0),
('Desk B2',    'DESK', 2, 1,  0, 0),
('Pod Nile',   'POD',  1, 10, 0, 1),
('Pod Sahara', 'POD',  2, 6,  0, 0),
('Pod Medina', 'POD',  3, 20, 0, 1);

-- omar's subscription is finished, use him to test MembershipInactiveException
INSERT INTO member_subscriptions (user_name, full_name, plan_name, start_date, end_date, is_active) VALUES
('ahmed', 'Ahmed Ali',  'YEARLY',  CURDATE(), DATE_ADD(CURDATE(), INTERVAL 1 YEAR), 1),
('sara',  'Sara Omar',  'MONTHLY', CURDATE(), DATE_ADD(CURDATE(), INTERVAL 30 DAY), 1),
('omar',  'Omar Salem', 'MONTHLY', DATE_SUB(CURDATE(), INTERVAL 60 DAY), DATE_SUB(CURDATE(), INTERVAL 30 DAY), 0);

-- A booking for today, use it to test check in and check out
INSERT INTO pod_bookings (member_id, unit_id, booking_date, start_time, end_time, people_count) VALUES
(1, 6, CURDATE(), '08:00', '18:00', 4);
