#!/bin/bash

# Migrate from Render PostgreSQL DB to local
echo "Starting data migration from remote database to local..."

# Prompt user to enter the remote database password
echo "Please enter the remote database password:"
read -s REMOTE_PASSWORD

# Export data from remote database
echo "Exporting data from remote database..."
PGPASSWORD="$REMOTE_PASSWORD" pg_dump \
  -h dpg-d358a6r3fgac73b8cabg-a.singapore-postgres.render.com/gof1 \
  -p 5432 \
  -U gof_owner \
  -d gof \
  --schema=gof_ride_share \
  --data-only \
  --inserts \
  --column-inserts \
  --no-owner \
  --no-privileges \
  --verbose \
  > remote_data.sql

if [ $? -eq 0 ]; then
    echo "Remote data export successful"

    # Import into local database
    echo "Importing data into local database..."
    docker exec -i backend-postgres-1 psql -U gof_owner -d gof < remote_data.sql

    if [ $? -eq 0 ]; then
        echo "Data migration completed"
        echo "Cleaning up temporary files..."
        rm remote_data.sql
    else
        echo "Data import failed"
        exit 1
    fi
else
    echo "Remote data export failed"
    exit 1
fi