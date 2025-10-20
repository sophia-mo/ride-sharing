# Gang-of-Four Ride-Sharing Platform

## Project Background

This repo is a comprehensive ride-sharing application designed to connect riders with drivers through an intuitive and robust platform. The application facilitates seamless ride requests, driver-rider matching, and complete transaction management with real-time availability scheduling and dynamic fare calculation.

## Overview

This repository contains the complete source code and documentation for the Gang-of-Four ride-sharing platform

### File structure

```
|- docs/ # Documents
|   |- part1/ # Part1 documentation
|   |   |- part1A/ # Part 1A documentation
|   |   |- part1B/ # Part 1B documentation
|   |- part2/ # Part2 documentation
|   |- part3/ # Part3 documentation
|- src/ # Source code
|- README.md
```

### Team Info

| Name         | Student ID | Unimelb Username | GitHub Username | Email                           |
| ------------ | ---------- | ---------------- | --------------- | ------------------------------- |
| Mo Chen      | 1453286    | mcc3             | sophia-mo       | mcc3@student.unimelb.edu.au     |
| Justin Zhang | 1153289    | SHENGYEZ         | Justinalovado   | shengyez@student.unimelb.edu.au |
| Gaoyuan Hao  | 1245722    | gaoyuanh         | BlueTriangleG   | gaoyuanh@student.unimelb.edu.au |
| Xin Zhou     | 1445951    | xzzho10          | XinZhou0417     | xzzho10@student.unimelb.edu.au  |

## Getting Started

### Prerequisites

Before running the application, ensure you have the following installed:

- **Java 17 or higher** - Required for backend development
- **Maven 3.6+** - For dependency management and building
- **Node.js 16+** - Required for React frontend
- **npm** - Package manager for frontend dependencies

### Installation and Setup

#### 1. Clone the Repository

```bash
git clone <repository-url>
cd Gang-of-Four
```

#### 2. Quick Start (Recommended)

For development environment:
```bash
./start-dev.sh
```

For production environment:
```bash
./start-prod.sh
```

These scripts will automatically:
- Set up the database
- Start the backend server on `http://localhost:8080`
- Install frontend dependencies and start the React app on `http://localhost:3000`

#### 3. Manual Setup (Alternative)

If you prefer to run components separately:

**Backend Setup:**
```bash
cd backend
# Build and run with Maven Tomcat
mvn clean compile
mvn tomcat10:run
```

**Frontend Setup:**
```bash
cd frontend
npm install
npm start
```

**Note:** The manual setup requires you to have Maven and Java properly configured. The Quick Start scripts handle all dependencies automatically.

### Running the Application

Once both servers are running, you can access:

- **React Frontend:** `http://localhost:3000` - Main application interface
- **API Documentation:** `http://localhost:8080` - Backend API documentation
- **API Endpoints:** `http://localhost:8080/api/driver-availability` - REST API

### Sample Data for Testing

The application comes pre-loaded with sample users for testing different roles:

#### Driver Accounts
```
Email: driver1@example.com
Password: driver1
Role: DRIVER

Email: driver2@example.com
Password: driver2
Role: DRIVER
```

#### Rider Accounts
```
Email: rider1@example.com
Password: rider1
Role: RIDER

Email: rider2@example.com
Password: rider2
Role: RIDER
```

#### Testing Workflows

**As a Driver:**
1. Login with driver1@example.com / driver1
2. Set your availability status
3. View and accept ride requests

**As a Rider:**
1. Login with rider1@example.com / rider1
2. Request a ride by entering pickup/destination
3. Wait for driver acceptance

**Note:** You can also create new accounts using the registration form with any valid email and password.

### Project Structure

```
Gang-of-Four/
├── backend/                     # Backend Java application
│   ├── src/main/java/gofback/  # Java source code
│   ├── src/main/webapp/        # Web resources
│   ├── src/main/resources/     # Configuration files
│   ├── pom.xml                 # Maven configuration
│   └── docker-compose.yml      # Database setup
├── frontend/                   # React frontend application
│   ├── src/                    # React source code
│   ├── public/                 # Static assets
│   └── package.json           # npm configuration
├── docs/                       # Project documentation
│   ├── part1/                  # Part 1 documentation
│   ├── part2/                  # Part 2 documentation
│   └── part3/                  # Part 3 documentation
├── start-dev.sh               # Development startup script
├── start-prod.sh              # Production startup script
└── README.md                  # This file
```

### Development Workflow

1. **Quick Development Setup:**
   ```bash
   ./start-dev.sh
   ```
   This command starts both backend and frontend in development mode with hot reloading.

2. **Backend Development:**
   - Modify Java files in `backend/src/main/java/gofback/`
   - For manual setup: Restart with `mvn tomcat10:run` after changes
   - For script setup: Server automatically reloads changes
   - View API documentation at `http://localhost:8080`

3. **Frontend Development:**
   - Modify React components in `frontend/src/`
   - Hot reload is enabled for development
   - Access application at `http://localhost:3000`

4. **Database:**
   - Database is set up automatically via Docker
   - Sample data is pre-loaded for testing
   - Reset database by running `docker-compose down -v` in the backend directory

## Deployed App

The app is deployed on Render and available at:  
👉 [https://gof-ui.onrender.com](https://gof-ui.onrender.com)

This is the production demo of the project. You can explore all core features directly in the browser.  
⚠️ First load might take ~30 seconds if the server is waking up.

## System Architecture

### Architectural Overview

The Gang-of-Four platform follows a **Layered Architecture** pattern with clear separation of concerns across four distinct layers:

```
|---------------------------------|
| Presentation Layer              |
| (JSP/React Frontend + Servlets) |
|---------------------------------|
| Service Layer                   |
| (Business Logic Services)       |
|---------------------------------|
│ Domain Model Layer              |
| (Rich Domain Objects)           |
|---------------------------------|
| Data Source Layer               |
| (Data Mappers + Database)       |
|---------------------------------|
```

### Design Patterns Implementation

Our architecture incorporates several enterprise design patterns to ensure maintainability, scalability, and robust data management:

#### Core Patterns

- **Domain Model Pattern**: Rich domain objects that encapsulate both data and business behavior

- **Data Mapper Pattern**: Clean separation between domain objects and database persistence

- **Identity Field Pattern**: Unique database identifiers maintained in domain objects (UUID)

- **Foreign Key Mapping**: Efficient relationship management between domain entities

- **Unit of Work Pattern**: Coordinated transaction management for business operations

#### Inheritance Strategy

The system implements **Single Table Inheritance** for user role management, allowing efficient storage and retrieval of Driver and Rider entities while maintaining type safety and polymorphic behavior.

#### Concurrency Control

The application employs a **hybrid concurrency control strategy** to ensure data consistency and prevent conflicts during concurrent operations:

- **Pessimistic Locking**: Application-level lock management using `LockManager` for wallet operations
  - In-memory `lockMap` with atomic `putIfAbsent()` operations
  - Lock ordering (rider → driver) to prevent deadlocks
  - Exponential backoff retry mechanism for lock contention
  - Finally blocks ensure locks are always released
  - Prevents lost updates during payment processing

- **Conditional Updates**: Database-level concurrency checks for ride status changes
  - UPDATE statements with current state in WHERE clause
  - Detects concurrent modifications across multiple application instances
  - Triggers rollback when state has changed unexpectedly

This hybrid approach provides:
- **Strong consistency**: Pessimistic locks prevent concurrent wallet modifications
- **Cross-instance safety**: Database-level checks work across multiple servers
- **Deadlock prevention**: Fixed lock ordering prevents circular wait conditions
- **Graceful degradation**: Retry mechanisms handle contention without system failure

### Technology Stack

- **Backend**: Java with Servlet API

- **Frontend**: JSP/React (flexible implementation)

- **Database**: Relational database with JDBC connectivity

- **Deployment**: Render cloud platform

- **Security**: Custom authentication and authorization framework

### Data Flow Architecture

```

User Request → Servlet → Service Layer → Domain Model → Data Mapper → Database

↓

Response ← JSP/React ← Service Response ← Domain Objects ← Data Mapper ← Database

```

## Design Principles

### SOLID Principles Adherence

- **Single Responsibility**: Each class has a single, well-defined purpose

- **Open/Closed**: System is extensible without modifying existing code

- **Liskov Substitution**: Inheritance hierarchies maintain behavioral consistency

- **Interface Segregation**: Clients depend only on interfaces they use

- **Dependency Inversion**: High-level modules don't depend on low-level modules

### Enterprise Quality Attributes

- **Scalability**: Layered architecture supports horizontal scaling

- **Maintainability**: Clear separation of concerns and consistent patterns

- **Reliability**: Robust error handling and transaction management

- **Security**: Role-based access control and secure authentication

- **Performance**: Efficient data access patterns and optimized queries
