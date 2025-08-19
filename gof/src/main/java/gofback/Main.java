package gofback;

import gofback.jdbc.Connector;
import gofback.db.SchemaInitialiser;

import java.sql.Connection;
import java.sql.SQLException;

public class Main {
    public static void main(String[] args) {
        try {
            Connection connection = Connector.getConnection();
            System.out.println("Connected to the database");
            SchemaInitialiser.initializeSchema(connection);
            System.out.println("Schema initialized");
            connection.close();
        } catch (SQLException e) {
            System.err.println("Failed to connect to the database");
            e.printStackTrace();
        }
    }
}