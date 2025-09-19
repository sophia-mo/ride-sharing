#!/bin/bash
# Start development environment
export ENVIRONMENT=development

# Load development environment variables
if [ -f .env.development ]; then
    # Load environment variables properly, handling special characters
    set -a  # automatically export all variables
    source .env.development
    set +a  # stop auto-export
    echo "Loaded development configuration from .env.development"
    echo "Database URL: $DB_URL"
    echo "Database Schema: $DB_SCHEMA"
else
    echo "Warning: .env.development file not found"
    exit 1
fi

echo "Starting application in DEVELOPMENT mode..."
echo "Using database: $(echo $DB_URL | cut -d'@' -f2 | cut -d'/' -f1)"

# Ensure environment variables are passed to docker-compose
docker-compose up --build -d