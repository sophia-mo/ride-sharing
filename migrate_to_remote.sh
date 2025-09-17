#!/bin/bash

# Complete migration from local to Render PostgreSQL (with schema creation)
echo "Starting complete migration from local database to Render..."

# Render database configuration
REMOTE_HOST="dpg-d358a6r3fgac73b8cabg-a.singapore-postgres.render.com"
REMOTE_PORT="5432"
REMOTE_DB="gof1"
REMOTE_USER="gof_owner"
REMOTE_SCHEMA="gof_ride_share"

echo "Configuration:"
echo "Host: $REMOTE_HOST"
echo "Port: $REMOTE_PORT"
echo "Database: $REMOTE_DB"
echo "Username: $REMOTE_USER"
echo "Schema: $REMOTE_SCHEMA"
echo ""

# Prompt for password only
echo "Please enter the Render database password:"
read -s REMOTE_PASSWORD
echo ""

# Step 1: Clear remote schema and export complete local database
echo "Step 1: Clearing remote schema and exporting complete local database..."

# Drop and recreate schema on remote
echo "Dropping and recreating remote schema..."
PGPASSWORD="$REMOTE_PASSWORD" psql \
  -h "$REMOTE_HOST" \
  -p "$REMOTE_PORT" \
  -U "$REMOTE_USER" \
  -d "$REMOTE_DB" \
  -c "DROP SCHEMA IF EXISTS $REMOTE_SCHEMA CASCADE; CREATE SCHEMA $REMOTE_SCHEMA;"

if [ $? -ne 0 ]; then
    echo "Failed to reset remote schema"
    exit 1
fi

# Step 2: Export complete schema and data from local database
echo "Step 2: Exporting complete schema and data from local database..."
docker exec backend-postgres-1 pg_dump \
  -U gof_owner \
  -d gof \
  --schema=gof_ride_share \
  --no-owner \
  --no-privileges \
  --verbose \
  > local_complete.sql

if [ $? -ne 0 ]; then
    echo "Failed to export local database"
    exit 1
fi

# Step 3: Import complete database into Render
echo "Step 3: Importing complete database into Render..."
PGPASSWORD="$REMOTE_PASSWORD" psql \
  -h "$REMOTE_HOST" \
  -p "$REMOTE_PORT" \
  -U "$REMOTE_USER" \
  -d "$REMOTE_DB" \
  -f local_complete.sql

if [ $? -eq 0 ]; then
    echo "Complete migration to Render finished successfully!"

    # Clean up temporary files
    echo "Cleaning up temporary files..."
    rm -f local_complete.sql local_data.sql

    echo ""
    echo "Migration completed!"
    echo "Remote schema '$REMOTE_SCHEMA' has been completely replaced with local database."
else
    echo "Database import to Render failed"
    echo "Please check:"
    echo "1. Render database password is correct"
    echo "2. Render database is accessible"
    echo "3. Network connectivity to Render"
    exit 1
fi