-- Sample data for testing
-- Insert sample users
INSERT INTO app_user (id, name, email, password, role) VALUES
('driver_001', 'John Driver', 'john.driver@example.com', 'password123', 'DRIVER'),
('driver_002', 'Jane Driver', 'jane.driver@example.com', 'password123', 'DRIVER'),
('rider_001', 'Bob Rider', 'bob.rider@example.com', 'password123', 'RIDER'),
('rider_002', 'Alice Rider', 'alice.rider@example.com', 'password123', 'RIDER'),
('test-driver-1', 'Test Driver', 'test.driver@example.com', 'password123', 'DRIVER'),
('test-rider-1', 'Test Rider', 'test.rider@example.com', 'password123', 'RIDER')
ON CONFLICT (id) DO NOTHING;

-- Insert drivers
INSERT INTO driver (id) VALUES
('driver_001'),
('driver_002'),
('test-driver-1')
ON CONFLICT (id) DO NOTHING;

-- Insert riders
INSERT INTO rider (id) VALUES
('rider_001'),
('rider_002'),
('test-rider-1')
ON CONFLICT (id) DO NOTHING;

-- Insert sample postcodes
INSERT INTO postcode (code, area) VALUES
('3000', 'Melbourne CBD'),
('3001', 'Richmond'),
('3002', 'East Melbourne'),
('3003', 'West Melbourne'),
('3004', 'St Kilda Road'),
('3005', 'World Trade Centre'),
('3006', 'Southbank'),
('3121', 'Richmond'),
('3122', 'Hawthorn'),
('3123', 'Hawthorn East'),
('3124', 'Camberwell'),
('3125', 'Burnley'),
('3141', 'South Yarra'),
('3142', 'Toorak'),
('3143', 'Armadale'),
('3144', 'Malvern'),
('3181', 'Prahran'),
('3182', 'St Kilda'),
('3183', 'St Kilda West'),
('3184', 'Elwood'),
('3045', 'Melbourne Airport'),
('3400', 'Bendigo'),
('2000', 'Sydney CBD'),
('4000', 'Brisbane CBD'),
('5000', 'Adelaide CBD')
ON CONFLICT (code) DO NOTHING;

-- Insert wallets
INSERT INTO wallet (id, balance, currency, user_id) VALUES
('wallet_driver_001', 100.00, 'AUD', 'driver_001'),
('wallet_driver_002', 150.00, 'AUD', 'driver_002'),
('wallet_rider_001', 200.00, 'AUD', 'rider_001'),
('wallet_rider_002', 250.00, 'AUD', 'rider_002'),
('wallet_test_driver_1', 300.00, 'AUD', 'test-driver-1'),
('wallet_test_rider_1', 400.00, 'AUD', 'test-rider-1')
ON CONFLICT (id) DO NOTHING;

-- Insert sample driver availability for testing
INSERT INTO driver_availability (id, day_of_week, start_time, end_time, driver_id) VALUES
('avail_test_driver_1_weekday', 'MONDAY', '09:00:00', '17:00:00', 'test-driver-1'),
('avail_test_driver_1_weekday2', 'TUESDAY', '09:00:00', '17:00:00', 'test-driver-1'),
('avail_test_driver_1_weekday3', 'WEDNESDAY', '09:00:00', '17:00:00', 'test-driver-1'),
('avail_test_driver_1_weekday4', 'THURSDAY', '09:00:00', '17:00:00', 'test-driver-1'),
('avail_test_driver_1_weekday5', 'FRIDAY', '09:00:00', '17:00:00', 'test-driver-1'),
('avail_test_driver_1_weekend', 'SATURDAY', '10:00:00', '14:00:00', 'test-driver-1')
ON CONFLICT (id) DO NOTHING;