-- PostgreSQL Schema for Gang of Four Application
-- This schema is compatible with Neon PostgreSQL

DROP TABLE IF EXISTS PaymentRecord CASCADE;
DROP TABLE IF EXISTS Ride CASCADE;
DROP TABLE IF EXISTS DriverAvailability CASCADE;
DROP TABLE IF EXISTS Postcode CASCADE;
DROP TABLE IF EXISTS Wallet CASCADE;
DROP TABLE IF EXISTS Driver CASCADE;
DROP TABLE IF EXISTS Rider CASCADE;
DROP TABLE IF EXISTS "User" CASCADE;

-- User table
CREATE TABLE IF NOT EXISTS "User" (
    id VARCHAR(255) PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    email VARCHAR(255) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    role VARCHAR(50) NOT NULL
);

-- Rider table
CREATE TABLE IF NOT EXISTS Rider (
    userId VARCHAR(255) PRIMARY KEY,
    membershipLevel VARCHAR(50),
    preferredPaymentMethod VARCHAR(100),
    FOREIGN KEY (userId) REFERENCES "User"(id) ON DELETE CASCADE
);

-- Driver table
CREATE TABLE IF NOT EXISTS Driver (
    userId VARCHAR(255) PRIMARY KEY,
    licenseNumber VARCHAR(100),
    vehicleInfo TEXT,
    rating DECIMAL(3,2),
    FOREIGN KEY (userId) REFERENCES "User"(id) ON DELETE CASCADE
);

-- Wallet table
CREATE TABLE IF NOT EXISTS Wallet (
    id VARCHAR(255) PRIMARY KEY,
    balance DECIMAL(10,2) NOT NULL,
    currency VARCHAR(3) NOT NULL,
    userId VARCHAR(255) NOT NULL UNIQUE,
    FOREIGN KEY (userId) REFERENCES "User"(id) ON DELETE CASCADE
);

-- DriverAvailability table
CREATE TABLE IF NOT EXISTS DriverAvailability (
    id VARCHAR(255) PRIMARY KEY,
    dayOfWeek VARCHAR(20) NOT NULL,
    startTime TIME NOT NULL,
    endTime TIME NOT NULL,
    driverId VARCHAR(255) NOT NULL,
    FOREIGN KEY (driverId) REFERENCES Driver(userId) ON DELETE CASCADE
);

-- Postcode table
CREATE TABLE IF NOT EXISTS Postcode (
    code VARCHAR(10) PRIMARY KEY,
    area VARCHAR(255),
    district VARCHAR(255)
);

-- Ride table
CREATE TABLE IF NOT EXISTS Ride (
    id VARCHAR(255) PRIMARY KEY,
    pickupPostcode VARCHAR(10) NOT NULL,
    destinationPostcode VARCHAR(10) NOT NULL,
    fareEstimate DECIMAL(10,2) NOT NULL,
    requestedAt TIMESTAMP NOT NULL,
    status VARCHAR(50) NOT NULL,
    riderId VARCHAR(255) NOT NULL,
    driverId VARCHAR(255),
    FOREIGN KEY (riderId) REFERENCES Rider(userId) ON DELETE CASCADE,
    FOREIGN KEY (driverId) REFERENCES Driver(userId) ON DELETE CASCADE,
    FOREIGN KEY (pickupPostcode) REFERENCES Postcode(code) ON DELETE CASCADE,
    FOREIGN KEY (destinationPostcode) REFERENCES Postcode(code) ON DELETE CASCADE
);

-- PaymentRecord table
CREATE TABLE IF NOT EXISTS PaymentRecord (
    id VARCHAR(255) PRIMARY KEY,
    amount DECIMAL(10,2) NOT NULL,
    currency VARCHAR(3) NOT NULL,
    paidAt TIMESTAMP NOT NULL,
    rideId VARCHAR(255) NOT NULL UNIQUE,
    FOREIGN KEY (rideId) REFERENCES Ride(id) ON DELETE CASCADE
);

-- Create indexes for better performance
CREATE INDEX IF NOT EXISTS idx_user_email ON "User"(email);
CREATE INDEX IF NOT EXISTS idx_ride_rider ON Ride(riderId);
CREATE INDEX IF NOT EXISTS idx_ride_driver ON Ride(driverId);
CREATE INDEX IF NOT EXISTS idx_driver_availability ON DriverAvailability(driverId, dayOfWeek);
CREATE INDEX IF NOT EXISTS idx_wallet_user ON Wallet(userId);