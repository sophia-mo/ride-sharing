-- PostgreSQL Schema for Gang of Four Application
-- This schema is compatible with Neon PostgreSQL

DROP TABLE IF EXISTS payment_record CASCADE;
DROP TABLE IF EXISTS ride CASCADE;
DROP TABLE IF EXISTS driver_availability CASCADE;
DROP TABLE IF EXISTS postcode CASCADE;
DROP TABLE IF EXISTS wallet CASCADE;
DROP TABLE IF EXISTS driver CASCADE;
DROP TABLE IF EXISTS rider CASCADE;
DROP TABLE IF EXISTS app_user CASCADE;

-- User table
CREATE TABLE IF NOT EXISTS app_user (
    id VARCHAR(255) PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    email VARCHAR(255) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    role VARCHAR(50) NOT NULL
);

-- Rider table
CREATE TABLE IF NOT EXISTS rider (
    id VARCHAR(255) PRIMARY KEY,
    FOREIGN KEY (id) REFERENCES app_user(id) ON DELETE CASCADE
);

-- Driver table
CREATE TABLE IF NOT EXISTS driver (
    id VARCHAR(255) PRIMARY KEY,
    FOREIGN KEY (id) REFERENCES app_user(id) ON DELETE CASCADE
);

-- Wallet table
CREATE TABLE IF NOT EXISTS wallet (
    id VARCHAR(255) PRIMARY KEY,
    balance DECIMAL(10,2) NOT NULL,
    currency VARCHAR(3) NOT NULL,
    user_id VARCHAR(255) NOT NULL UNIQUE,
    FOREIGN KEY (user_id) REFERENCES app_user(id) ON DELETE CASCADE
);

-- DriverAvailability table
CREATE TABLE IF NOT EXISTS driver_availability (
    id VARCHAR(255) PRIMARY KEY,
    day_of_week VARCHAR(20) NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    driver_id VARCHAR(255) NOT NULL,
    FOREIGN KEY (driver_id) REFERENCES driver(id) ON DELETE CASCADE
);

-- Postcode table
CREATE TABLE IF NOT EXISTS postcode (
    code VARCHAR(10) PRIMARY KEY,
    area VARCHAR(255),
);

-- Ride table
CREATE TABLE IF NOT EXISTS ride (
    id VARCHAR(255) PRIMARY KEY,
    pickup_postcode VARCHAR(10) NOT NULL,
    destination_postcode VARCHAR(10) NOT NULL,
    fare_estimate DECIMAL(10,2) NOT NULL,
    requested_at TIMESTAMP NOT NULL,
    status VARCHAR(50) NOT NULL,
    rider_id VARCHAR(255) NOT NULL,
    driver_id VARCHAR(255),
    FOREIGN KEY (rider_id) REFERENCES rider(id) ON DELETE CASCADE,
    FOREIGN KEY (driver_id) REFERENCES driver(id) ON DELETE CASCADE,
    FOREIGN KEY (pickup_postcode) REFERENCES postcode(code) ON DELETE CASCADE,
    FOREIGN KEY (destination_postcode) REFERENCES postcode(code) ON DELETE CASCADE
);

-- PaymentRecord table
CREATE TABLE IF NOT EXISTS payment_record (
    id VARCHAR(255) PRIMARY KEY,
    amount DECIMAL(10,2) NOT NULL,
    currency VARCHAR(3) NOT NULL,
    paid_at TIMESTAMP NOT NULL,
    ride_id VARCHAR(255) NOT NULL UNIQUE,
    FOREIGN KEY (ride_id) REFERENCES ride(id) ON DELETE CASCADE
);

-- Create indexes for better performance
CREATE INDEX IF NOT EXISTS idx_user_email ON app_user(email);
CREATE INDEX IF NOT EXISTS idx_ride_rider ON ride(rider_id);
CREATE INDEX IF NOT EXISTS idx_ride_driver ON ride(driver_id);
CREATE INDEX IF NOT EXISTS idx_driver_availability ON driver_availability(driver_id, day_of_week);
CREATE INDEX IF NOT EXISTS idx_wallet_user ON wallet(user_id);