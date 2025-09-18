#!/bin/bash
# Start production environment
export ENVIRONMENT=production

# Load production environment variables
if [ -f .env.production ]; then
    export $(cat .env.production | grep -v '^#' | xargs)
    echo "Loaded production configuration"
else
    echo "Warning: .env.production file not found"
fi

echo "Starting application in PRODUCTION mode..."
echo "Using database: $(echo $DB_URL | cut -d'@' -f2 | cut -d'/' -f1)"
docker-compose up --build -d