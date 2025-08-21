# Database Setup Guide - PostgreSQL

This guide explains how to set up and configure PostgreSQL for the Gang of Four application, supporting both cloud providers (like Neon) and self-hosted PostgreSQL.

## Prerequisites

1. A PostgreSQL database (Neon, AWS RDS, self-hosted, etc.)
2. Java 17 or higher
3. Maven 3.6 or higher

## Step 1: Database Setup

### Option A: Cloud PostgreSQL (Neon, AWS RDS, etc.)

1. Create a PostgreSQL database in your preferred cloud provider
2. Note down the connection details:
   - Host (e.g., `ep-cool-forest-123456.us-east-2.aws.neon.tech`)
   - Port (usually 5432)
   - Database name
   - Username
   - Password
   - SSL requirements

### Option B: Self-Hosted PostgreSQL

1. Install PostgreSQL on your system
2. Create a database:
   ```bash
   createdb gof
   ```
3. Create a user (optional):
   ```bash
   createuser gof_user
   ```

## Step 2: Configure Database Connection

### Option A: Local Development (Recommended)

1. Copy the template file:
   ```bash
   cp src/main/resources/database-dev.properties src/main/resources/database-local.properties
   ```

2. Edit `database-local.properties` with your actual credentials:

   **For Cloud PostgreSQL (Neon, AWS RDS):**
   ```properties
   # PostgreSQL Connection
   db.host=your-host.neon.tech
   db.port=5432
   db.name=your-database-name
   db.username=your-username
   db.password=your-password
   
   # Schema configuration
   db.schema=gof_ride_share
   
   # SSL Settings (required for cloud providers)
   db.ssl=true
   db.sslmode=require
   ```

   **For Self-Hosted PostgreSQL:**
   ```properties
   # PostgreSQL Connection
   db.host=localhost
   db.port=5432
   db.name=gof
   db.username=postgres
   db.password=your-password
   
   # Schema configuration
   db.schema=gof_ride_share
   
   # SSL Settings (usually disabled for local)
   db.ssl=false
   db.sslmode=disable
   ```

3. This file is already in `.gitignore` and won't be committed.

### Option B: Environment Variables

You can also set environment variables to override the properties:

```bash
export DB_HOST=your-host
export DB_PORT=5432
export DB_NAME=your-database
export DB_USERNAME=your-username
export DB_PASSWORD=your-password
export DB_SCHEMA=gof_ride_share
export DB_SSL=true
export DB_SSLMODE=require
```

## Step 3: Schema Initialisation

The application uses an **automatic schema initialisation mechanism** via `SchemaInitialiser.java`:

### How It Works

1. **Application Startup**: When the web application starts, `AppStartupListener` runs automatically
2. **Schema Detection**: The system checks if the configured schema (`gof_ride_share` by default) exists
3. **Conditional Creation**: 
   - If schema exists → No action taken (safe for production)
   - If schema doesn't exist → Creates schema and all tables automatically
4. **Transaction Safety**: All operations are wrapped in transactions with rollback on errors

### Schema Initialisation Process

```java
// This happens automatically on app startup
SchemaInitialiser.initializeSchema(connection, "gof_ride_share");
```

The initialiser:
- Creates the schema if it doesn't exist
- Sets the search path to the target schema
- Executes `schema.sql` to create all tables
- Handles errors gracefully with rollback

### Manual Schema Setup (Optional)

If you prefer to set up the schema manually:

1. Connect to your database using a PostgreSQL client
2. Run the schema file:
   ```sql
   \i schema.sql
   ```
   Or copy and paste the contents of `src/main/resources/schema.sql`

## Step 4: Test Connection

1. Build the project:
   ```bash
   mvn clean compile
   ```

2. Run the application:
   ```bash
   mvn jetty:run
   ```

3. Check the logs for successful database connection and schema initialisation:
   ```
   Database schema check/initialisation completed for schema 'gof_ride_share'.
   ```

## Step 5: Production Deployment

For production deployment:

1. Create a `database-prod.properties` file with production credentials
2. Ensure this file is not committed to version control
3. Use environment variables or secure configuration management
4. The schema initialisation will run safely (no-op if schema exists)

## Configuration Details

### Schema Management

- **Default Schema**: `gof_ride_share`
- **Configurable**: Set via `db.schema` property
- **Automatic Creation**: Handled by `SchemaInitialiser`
- **Safe for Production**: Won't recreate existing schemas

### SSL Configuration

**Cloud Providers (Neon, AWS RDS):**
```properties
db.ssl=true
db.sslmode=require
```

**Self-Hosted (Local Development):**
```properties
db.ssl=false
db.sslmode=disable
```

### Connection Pooling

The application includes basic connection pooling configuration:
```properties
db.pool.initialSize=2
db.pool.maxActive=10
db.pool.maxIdle=5
db.pool.minIdle=2
```

## Security Best Practices

1. **Never commit credentials** to version control
2. Use environment variables in production
3. Rotate passwords regularly
4. Use the principle of least privilege for database users
5. Enable SSL for cloud providers
6. Consider using connection pooling for production workloads

## Troubleshooting

### Common Issues

1. **SSL Connection Error**: 
   - Cloud providers: Ensure `db.ssl=true` and `db.sslmode=require`
   - Self-hosted: Set `db.ssl=false` and `db.sslmode=disable`

2. **Driver Not Found**: Ensure PostgreSQL dependency is in `pom.xml`

3. **Connection Timeout**: Check firewall settings and network access

4. **Authentication Failed**: Verify username/password and database name

5. **Schema Initialisation Failed**: Check database permissions and connection

### Connection String Format

The application builds the connection string automatically, but if you need to test manually:

```
jdbc:postgresql://host:port/database?ssl=true&sslmode=require
```

### Logs to Check

- Application startup logs for schema initialisation
- Database connection logs
- Any SQL errors in the application logs

## Performance Tuning

1. **Connection Pooling**: Adjust pool settings in properties file
2. **Indexes**: The schema includes basic indexes for common queries
3. **Monitoring**: Use your database provider's monitoring tools

## Backup and Recovery

1. **Cloud Providers**: Use built-in backup features
2. **Self-Hosted**: Use `pg_dump` for manual backups
3. **Test Recovery**: Test recovery procedures regularly

## Support

- PostgreSQL Documentation: [postgresql.org/docs](https://www.postgresql.org/docs/)
- Application Issues: Check the application logs and error messages
- Schema Issues: Review the `SchemaInitialiser` logs during startup
