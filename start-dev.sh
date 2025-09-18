#!/bin/bash
# Start development environment
export ENVIRONMENT=development

# Load development environment variables
if [ -f .env.development ]; then
    export $(cat .env.development | grep -v '^#' | xargs)
    echo "Loaded development configuration"
else
    echo "Warning: .env.development file not found"
fi

echo "Starting application in DEVELOPMENT mode..."
echo "Using database: $(echo $DB_URL | cut -d'@' -f2 | cut -d'/' -f1)"
docker-compose up --build -d