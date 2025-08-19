package gofback.db;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.sql.Connection;
import java.sql.Statement;
import java.sql.SQLException;
import java.nio.charset.StandardCharsets;

public class SchemaInitialiser {

    public static void initializeSchema(Connection connection) {
        try (Statement statement = connection.createStatement();
             InputStream is = SchemaInitialiser.class.getClassLoader().getResourceAsStream("schema.sql");
             BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            
            String line;
            StringBuilder sqlScript = new StringBuilder();

            while ((line = reader.readLine()) != null) {
                sqlScript.append(line).append("\n");
            }

            // Split the script by semicolon to handle multiple statements
            String[] statements = sqlScript.toString().split(";");
            
            for (String sql : statements) {
                if (sql.trim().length() > 0) {
                    statement.execute(sql);
                }
            }
            System.out.println("Database schema initialized successfully.");

        } catch (SQLException e) {
            System.err.println("Error executing SQL script: " + e.getMessage());
        } catch (Exception e) {
            System.err.println("Error reading schema file: " + e.getMessage());
        }
    }
}