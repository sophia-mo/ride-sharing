DROP TABLE IF EXISTS User;
DROP TABLE IF EXISTS Rider;
DROP TABLE IF EXISTS Driver;
DROP TABLE IF EXISTS Wallet;
DROP TABLE IF EXISTS DriverAvailability;
DROP TABLE IF EXISTS Postcode;
DROP TABLE IF EXISTS Ride;
DROP TABLE IF EXISTS PaymentRecord;

-- User table
CREATE TABLE IF NOT EXISTS User (
    id TEXT PRIMARY KEY,
    name TEXT NOT NULL,
    email TEXT NOT NULL UNIQUE,
    password TEXT NOT NULL,
    role TEXT NOT NULL
);

-- Rider table
CREATE TABLE IF NOT EXISTS Rider (
    userId TEXT PRIMARY KEY,
    membershipLevel TEXT,
    preferredPaymentMethod TEXT,
    FOREIGN KEY (userId) REFERENCES User(id)
);

-- Driver table
CREATE TABLE IF NOT EXISTS Driver (
    userId TEXT PRIMARY KEY,
    licenseNumber TEXT,
    vehicleInfo TEXT,
    rating REAL,
    FOREIGN KEY (userId) REFERENCES User(id)
);

-- Wallet table
CREATE TABLE IF NOT EXISTS Wallet (
    id TEXT PRIMARY KEY,
    balance REAL NOT NULL,
    currency TEXT NOT NULL,
    userId TEXT NOT NULL UNIQUE,
    FOREIGN KEY (userId) REFERENCES User(id)
);

-- DriverAvailability table
CREATE TABLE IF NOT EXISTS DriverAvailability (
    id TEXT PRIMARY KEY,
    dayOfWeek TEXT NOT NULL,
    startTime TEXT NOT NULL,
    endTime TEXT NOT NULL,
    driverId TEXT NOT NULL,
    FOREIGN KEY (driverId) REFERENCES Driver(userId)
);

-- Postcode table
CREATE TABLE IF NOT EXISTS Postcode (
    code TEXT PRIMARY KEY,
    area TEXT,
    district TEXT
);

-- Ride table
CREATE TABLE IF NOT EXISTS Ride (
    id TEXT PRIMARY KEY,
    pickupPostcode TEXT NOT NULL,
    destinationPostcode TEXT NOT NULL,
    fareEstimate REAL NOT NULL,
    requestedAt TEXT NOT NULL,
    status TEXT NOT NULL,
    riderId TEXT NOT NULL,
    driverId TEXT,
    FOREIGN KEY (riderId) REFERENCES Rider(userId),
    FOREIGN KEY (driverId) REFERENCES Driver(userId),
    FOREIGN KEY (pickupPostcode) REFERENCES Postcode(code),
    FOREIGN KEY (destinationPostcode) REFERENCES Postcode(code)
);

-- PaymentRecord table
CREATE TABLE IF NOT EXISTS PaymentRecord (
    id TEXT PRIMARY KEY,
    amount REAL NOT NULL,
    currency TEXT NOT NULL,
    paidAt TEXT NOT NULL,
    rideId TEXT NOT NULL UNIQUE,
    FOREIGN KEY (rideId) REFERENCES Ride(id)
);