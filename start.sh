#!/bin/bash
# Universal startup script - automatically detects environment

# Set default environment
ENV=${1:-development}

# Validate environment
if [[ "$ENV" != "development" && "$ENV" != "production" ]]; then
    echo "Error: Invalid environment '$ENV'"
    echo "Usage: $0 [development|production]"
    echo "  Default: development"
    exit 1
fi

# Set environment variable
export ENVIRONMENT=$ENV

# Load appropriate environment file
ENV_FILE=".env.$ENV"

if [ -f "$ENV_FILE" ]; then
    echo "Loading $ENV environment configuration from $ENV_FILE..."

    # Load environment variables properly, handling special characters
    set -a  # automatically export all variables
    source "$ENV_FILE"
    set +a  # stop auto-export

    echo "✓ Configuration loaded successfully"
    echo "  Environment: $ENVIRONMENT"
    echo "  Database URL: $DB_URL"
    echo "  Database Schema: $DB_SCHEMA"
    echo "  SSL Mode: $DB_SSLMODE"
else
    echo "Error: Environment file '$ENV_FILE' not found"
    echo "Available environment files:"
    ls -la .env.* 2>/dev/null || echo "  No .env.* files found"
    exit 1
fi

echo ""
echo "Starting application in $(echo $ENV | tr '[:lower:]' '[:upper:]') mode..."
echo "Using database: $(echo $DB_URL | cut -d'@' -f2 | cut -d'/' -f1)"
echo ""

# Ensure environment variables are passed to docker-compose
docker-compose up --build -d

echo ""
echo "Application started successfully!"
echo "Frontend: http://localhost:3000"
echo "Backend API: http://localhost:8080"
echo ""
echo "To stop: docker-compose down"
echo "To view logs: docker-compose logs -f"