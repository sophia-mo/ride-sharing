-- Sample data for testing
-- Insert sample users
INSERT INTO app_user (id, name, email, password, role) VALUES
('driver_001', 'John Driver', 'john.driver@example.com', 'password123', 'DRIVER'),
('driver_002', 'Jane Driver', 'jane.driver@example.com', 'password123', 'DRIVER'),
('rider_001', 'Bob Rider', 'bob.rider@example.com', 'password123', 'RIDER'),
('rider_002', 'Alice Rider', 'alice.rider@example.com', 'password123', 'RIDER')
ON CONFLICT (id) DO NOTHING;

-- Insert drivers
INSERT INTO driver (id) VALUES
('driver_001'),
('driver_002')
ON CONFLICT (id) DO NOTHING;

-- Insert riders
INSERT INTO rider (id) VALUES
('rider_001'),
('rider_002')
ON CONFLICT (id) DO NOTHING;

-- Insert sample postcodes
INSERT INTO postcode (code, area) VALUES
('3000', 'Melbourne CBD'),
('3141', 'South Yarra'),
('3182', 'St Kilda'),
('3006', 'Southbank'),
('3121', 'Richmond')
ON CONFLICT (code) DO NOTHING;

-- Insert wallets
INSERT INTO wallet (id, balance, currency, user_id) VALUES
('wallet_driver_001', 100.00, 'AUD', 'driver_001'),
('wallet_driver_002', 150.00, 'AUD', 'driver_002'),
('wallet_rider_001', 200.00, 'AUD', 'rider_001'),
('wallet_rider_002', 250.00, 'AUD', 'rider_002')
ON CONFLICT (id) DO NOTHING;