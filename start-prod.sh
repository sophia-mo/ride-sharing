#!/bin/bash
# Start production environment
export ENVIRONMENT=production

# Load production environment variables
if [ -f .env.production ]; then
    # Load environment variables properly, handling special characters
    set -a  # automatically export all variables
    source .env.production
    set +a  # stop auto-export
    echo "Loaded production configuration from .env.production"
    echo "Database URL: $DB_URL"
    echo "Database Schema: $DB_SCHEMA"
else
    echo "Warning: .env.production file not found"
    exit 1
fi

echo "Starting application in PRODUCTION mode..."
echo "Using database: $(echo $DB_URL | cut -d'@' -f2 | cut -d'/' -f1)"

# Ensure environment variables are passed to docker-compose
docker-compose up --build -d