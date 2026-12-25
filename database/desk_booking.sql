-- ==========================================================
-- Desk and Meeting Room Booking System - DDL Schema (MySQL)
-- Run this file in phpMyAdmin (SQL tab) or in the MySQL console
-- ==========================================================

DROP DATABASE IF EXISTS desk_booking;
CREATE DATABASE IF NOT EXISTS desk_booking;
USE desk_booking;

-- ---------- Table 1: users (parent table) ----------
CREATE TABLE IF NOT EXISTS users
( user_id   INT NOT NULL AUTO_INCREMENT,
  user_name VARCHAR(50) NOT NULL,
  full_name VARCHAR(100) NULL,
  PRIMARY KEY (user_id),
  CONSTRAINT uq_user_name UNIQUE (user_name)
) Engine= InnoDB;

-- ---------- Table 2: spaces (parent table) ----------
-- space_type is 'DESK' or 'ROOM'
-- has_monitor is used by desks, capacity and has_projector by rooms
CREATE TABLE IF NOT EXISTS spaces
( space_id      INT NOT NULL AUTO_INCREMENT,
  space_name    VARCHAR(50) NOT NULL,
  space_type    VARCHAR(10) NOT NULL,
  floor_no      INT DEFAULT 1,
  has_monitor   BIT DEFAULT 0,
  capacity      INT DEFAULT 1,
  has_projector BIT DEFAULT 0,
  PRIMARY KEY (space_id),
  CONSTRAINT chk_space_type CHECK (space_type IN ('DESK', 'ROOM'))
) Engine= InnoDB;

-- ---------- Table 3: bookings (child table) ----------
CREATE TABLE IF NOT EXISTS bookings
( booking_id   INT NOT NULL AUTO_INCREMENT,
  user_id      INT NOT NULL,
  space_id     INT NOT NULL,
  booking_date DATE NOT NULL,
  start_time   TIME NOT NULL,
  end_time     TIME NOT NULL,
  created_at   DATETIME DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (booking_id),
  CONSTRAINT fk_booking_user FOREIGN KEY (user_id)
      REFERENCES users(user_id) ON UPDATE CASCADE ON DELETE CASCADE,
  CONSTRAINT fk_booking_space FOREIGN KEY (space_id)
      REFERENCES spaces(space_id) ON UPDATE CASCADE ON DELETE CASCADE,
  CONSTRAINT chk_booking_time CHECK (end_time > start_time)
) Engine= InnoDB;

-- Index to make the "is this space free?" search fast
CREATE INDEX idx_space_date ON bookings (space_id, booking_date);

-- ---------- Sample data ----------
INSERT INTO users (user_name, full_name) VALUES
('ahmed', 'Ahmed Ali'),
('sara',  'Sara Omar'),
('admin', 'System Admin');

INSERT INTO spaces (space_name, space_type, floor_no, has_monitor, capacity, has_projector) VALUES
('Desk A1',     'DESK', 1, 1, 1,  0),
('Desk A2',     'DESK', 1, 0, 1,  0),
('Desk A3',     'DESK', 1, 1, 1,  0),
('Desk B1',     'DESK', 2, 1, 1,  0),
('Desk B2',     'DESK', 2, 0, 1,  0),
('Room Nile',   'ROOM', 1, 0, 10, 1),
('Room Sahara', 'ROOM', 2, 0, 6,  0),
('Room Medina', 'ROOM', 3, 0, 20, 1);

-- ---------- Example query (JOIN) used by "My bookings" ----------
-- SELECT b.booking_id, s.space_name, b.booking_date, b.start_time, b.end_time
-- FROM bookings b INNER JOIN spaces s ON b.space_id = s.space_id
-- WHERE b.user_id = 1
-- ORDER BY b.booking_date, b.start_time;
