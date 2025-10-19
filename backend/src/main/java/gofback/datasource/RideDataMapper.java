package gofback.datasource;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import gofback.domain.Driver;
import gofback.domain.Ride;
import gofback.domain.RideStatus;
import gofback.domain.Rider;
import gofback.jdbc.Connector;

/**
 * Data Mapper for Ride entities.
 * Implements Data Mapper pattern with explicit object-relational mapping.
 */
public class RideDataMapper {

    private final RiderDataMapper riderDataMapper;
    private final DriverDataMapper driverDataMapper;

    public RideDataMapper() {
        this(new RiderDataMapper(), new DriverDataMapper());
    }

    public RideDataMapper(RiderDataMapper riderDataMapper, DriverDataMapper driverDataMapper) {
        this.riderDataMapper = riderDataMapper;
        this.driverDataMapper = driverDataMapper;
    }

    /**
     * Save a new ride to the database
     */
    public boolean save(Ride ride) {
        String sql = """
            INSERT INTO ride (id, pickup_postcode, destination_postcode, fare_estimate,
                            requested_at, status, rider_id, driver_id)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?)
        """;

        try (Connection conn = Connector.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            mapRideToStatement(ride, stmt);
            int result = stmt.executeUpdate();
            return result > 0; 

        } catch (SQLException e) {
            System.err.println("Error saving ride: " + e.getMessage());
            return false;
        }
    }

    /**
     * Update an existing ride in the database
     */
    public boolean update(Ride ride) {
        String sql = """
            UPDATE ride
            SET pickup_postcode = ?, destination_postcode = ?, fare_estimate = ?,
                requested_at = ?, status = ?, rider_id = ?, driver_id = ?
            WHERE id = ?
        """;

        try (Connection conn = Connector.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, ride.getPickupPostcode());
            stmt.setString(2, ride.getDestinationPostcode());
            stmt.setBigDecimal(3, ride.getFareEstimate());
            stmt.setTimestamp(4, Timestamp.valueOf(ride.getRequestedAt()));
            stmt.setString(5, ride.getStatus().name());
            stmt.setString(6, ride.getRiderId());
            stmt.setString(7, ride.getDriverId());
            stmt.setString(8, ride.getId()); // WHERE clause

            int result = stmt.executeUpdate();
            return result > 0;

        } catch (SQLException e) {
            System.err.println("Error updating ride: " + e.getMessage());
            return false;
        }
    }

    /**
     * Find ride by ID
     */
    public Ride findById(String rideId) {
        String sql = "SELECT * FROM ride WHERE id = ?";

        try (Connection conn = Connector.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, rideId);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                return mapResultSetToRide(rs);
            }

        } catch (SQLException e) {
            System.err.println("Error finding ride by ID: " + e.getMessage());
        }

        return null;
    }

    /**
     * Get all rides with specific status
     */
    public List<Ride> getRidesByStatus(RideStatus status) {
        String sql = "SELECT * FROM ride WHERE status = ? ORDER BY requested_at ASC";
        List<Ride> rides = new ArrayList<>();

        try (Connection conn = Connector.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, status.name());
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                rides.add(mapResultSetToRide(rs));
            }

        } catch (SQLException e) {
            System.err.println("Error retrieving rides by status: " + e.getMessage());
        }

        return rides;
    }

    /**
     * Get all rides for a specific rider
     */
    public List<Ride> getRidesByRiderId(String riderId) {
        String sql = "SELECT * FROM ride WHERE rider_id = ? ORDER BY requested_at DESC";
        List<Ride> rides = new ArrayList<>();

        try (Connection conn = Connector.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, riderId);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                rides.add(mapResultSetToRide(rs));
            }

        } catch (SQLException e) {
            System.err.println("Error retrieving rides for rider: " + e.getMessage());
        }

        return rides;
    }

    /**
     * Check if rider has any active rides (REQUESTED, ACCEPTED, or ENROUTE).
     * Business rule: A rider can only have one active ride at a time.
     *
     * @param riderId The rider's ID
     * @return true if rider has at least one active ride, false otherwise
     */
    public boolean hasActiveRides(String riderId) {
        String sql = """
            SELECT COUNT(*) as count FROM ride
            WHERE rider_id = ? AND status IN ('REQUESTED', 'ACCEPTED', 'ENROUTE')
        """;

        try (Connection conn = Connector.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, riderId);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                int count = rs.getInt("count");
                return count > 0;
            }

        } catch (SQLException e) {
            System.err.println("Error checking active rides for rider: " + e.getMessage());
        }

        return false;
    }

    /**
     * Get all rides for a specific driver
     */
    public List<Ride> getRidesByDriverId(String driverId) {
        String sql = "SELECT * FROM ride WHERE driver_id = ? ORDER BY requested_at DESC";
        List<Ride> rides = new ArrayList<>();

        try (Connection conn = Connector.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, driverId);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                rides.add(mapResultSetToRide(rs));
            }

        } catch (SQLException e) {
            System.err.println("Error retrieving rides for driver: " + e.getMessage());
        }

        return rides;
    }

    /**
     * Get requested rides that are available for drivers to accept
     */
    public List<Ride> getAvailableRides() {
        return getRidesByStatus(RideStatus.REQUESTED);
    }

    /**
     * Update ride status only (optimized for status changes)
     * Includes concurrency control - validates current status before updating
     * @return number of rows affected (0 if status already changed)
     */
    public int updateRideStatus(String rideId, RideStatus currentStatus, RideStatus newStatus) {
        String sql = "UPDATE ride SET status = ? WHERE id = ? AND status = ?";

        try (Connection conn = Connector.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, newStatus.name());
            stmt.setString(2, rideId);
            stmt.setString(3, currentStatus.name());

            return stmt.executeUpdate();

        } catch (SQLException e) {
            System.err.println("Error updating ride status: " + e.getMessage());
            return 0;
        }
    }

    /**
     * Update ride status using provided connection (for transaction support)
     */
    public int updateRideStatus(String rideId, RideStatus currentStatus, RideStatus newStatus, Connection conn) throws SQLException {
        String sql = "UPDATE ride SET status = ? WHERE id = ? AND status = ?";

        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, newStatus.name());
            stmt.setString(2, rideId);
            stmt.setString(3, currentStatus.name());

            return stmt.executeUpdate();
        }
    }

    /**
     * Assign driver to ride and update status to ACCEPTED
     */
    public boolean acceptRide(String rideId, String driverId) {
        String sql = "UPDATE ride SET driver_id = ?, status = ? WHERE id = ? AND status = ?";

        try (Connection conn = Connector.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, driverId);
            stmt.setString(2, RideStatus.ACCEPTED.name());
            stmt.setString(3, rideId);
            stmt.setString(4, RideStatus.REQUESTED.name()); // Only accept REQUESTED rides

            int result = stmt.executeUpdate();
            return result > 0;

        } catch (SQLException e) {
            System.err.println("Error accepting ride: " + e.getMessage());
            return false;
        }
    }

    /**
     * Cancel a ride if it's in REQUESTED or ACCEPTED status
     * Includes concurrency control - only cancels if ride is still pending
     * @return number of rows affected (0 if ride status changed or already enroute)
     */
    public int cancelRideIfPending(String rideId) {
        String sql = "UPDATE ride SET status = ? WHERE id = ? AND status IN (?, ?)";

        try (Connection conn = Connector.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, RideStatus.CANCELLED.name());
            stmt.setString(2, rideId);
            stmt.setString(3, RideStatus.REQUESTED.name());
            stmt.setString(4, RideStatus.ACCEPTED.name());

            return stmt.executeUpdate();

        } catch (SQLException e) {
            System.err.println("Error cancelling ride: " + e.getMessage());
            return 0;
        }
    }

    /**
     * Get count of rides by status for reporting
     */
    public int getCountByStatus(RideStatus status) {
        String sql = "SELECT COUNT(*) FROM ride WHERE status = ?";

        try (Connection conn = Connector.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, status.name());
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                return rs.getInt(1);
            }

        } catch (SQLException e) {
            System.err.println("Error counting rides by status: " + e.getMessage());
        }

        return 0;
    }

    /**
     * Data Mapper: Map Ride object to PreparedStatement parameters
     */
    private void mapRideToStatement(Ride ride, PreparedStatement stmt) throws SQLException {
        stmt.setString(1, ride.getId());
        stmt.setString(2, ride.getPickupPostcode());
        stmt.setString(3, ride.getDestinationPostcode());
        stmt.setBigDecimal(4, ride.getFareEstimate());
        stmt.setTimestamp(5, Timestamp.valueOf(ride.getRequestedAt()));
        stmt.setString(6, ride.getStatus().name());
        stmt.setString(7, ride.getRiderId());
        stmt.setString(8, ride.getDriverId()); // Can be null
    }

    /**
     * Data Mapper: Map ResultSet to Ride object
     */
    private Ride mapResultSetToRide(ResultSet rs) throws SQLException {
        String id = rs.getString("id");
        String riderId = rs.getString("rider_id");
        String pickupPostcode = rs.getString("pickup_postcode");
        String destinationPostcode = rs.getString("destination_postcode");
        BigDecimal fareEstimate = rs.getBigDecimal("fare_estimate");
        LocalDateTime requestedAt = rs.getTimestamp("requested_at").toLocalDateTime();
        RideStatus status = RideStatus.valueOf(rs.getString("status"));
        String driverId = rs.getString("driver_id"); // Can be null

        Rider rider = riderDataMapper.findById(riderId);
        if (rider == null) {
            throw new IllegalStateException("Rider not found for ride_id=" + id);
        }

        Driver driver = null;
        if (driverId != null) {
            driver = driverDataMapper.findById(driverId);
        }

        Ride ride = new Ride(id, rider, pickupPostcode, destinationPostcode,
                       fareEstimate, requestedAt, status, driver);
        rider.addRide(ride);
        return ride;
    }

    /**
     * Delete ride (for testing or admin purposes)
     */
    public boolean delete(String rideId) {
        String sql = "DELETE FROM ride WHERE id = ?";

        try (Connection conn = Connector.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, rideId);
            int result = stmt.executeUpdate();
            return result > 0;

        } catch (SQLException e) {
            System.err.println("Error deleting ride: " + e.getMessage());
            return false;
        }
    }
}
