# Development container for local docker-compose
FROM node:18-alpine

WORKDIR /app

# Copy package files
COPY package*.json ./

# Install dependencies
RUN npm install

# Copy source code
COPY . .

# Build argument for environment
ARG REACT_APP_ENVIRONMENT=development
ENV REACT_APP_ENVIRONMENT=$REACT_APP_ENVIRONMENT

# Expose port 3000
EXPOSE 3000

# Start development server
CMD ["npm", "start"]