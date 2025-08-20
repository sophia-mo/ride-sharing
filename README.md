# Gang-of-Four Ride-Sharing Platform

## Project Background

Gang-of-Four is a comprehensive ride-sharing application designed to connect riders with drivers through an intuitive and robust platform. The application facilitates seamless ride requests, driver-rider matching, and complete transaction management with real-time availability scheduling and dynamic fare calculation.

Our platform addresses the growing demand for efficient transportation solutions by providing a scalable, enterprise-grade system that handles complex business logic including user authentication, wallet management, ride lifecycle tracking, and concurrent transaction processing.

The application supports two primary user roles - Riders who can request and manage rides, and Drivers who can set availability schedules and accept ride requests. The system features intelligent fare calculation based on geographic zones, secure payment processing, and comprehensive ride history tracking.

## Key Features

- **User Management**: Secure registration and authentication system with role-based access control

- **Driver Availability**: Flexible scheduling system allowing drivers to set recurring availability windows

- **Ride Matching**: Intelligent system for matching ride requests with available drivers

- **Dynamic Fare Calculation**: Zone-based pricing model covering metro, regional, airport, and interstate trips

- **Wallet System**: Integrated payment solution with balance management and transaction history

- **Real-time Updates**: Live ride status tracking from request to completion

- **Concurrency Management**: Enterprise-grade handling of concurrent operations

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

| Name | Student ID | Unimelb Username | GitHub Username | Email |
| ---- | ---------- | ---------------- | --------------- | ----- |
| Mo Chen | 1453286 | mcc3 | sophia-mo | mcc3@student.unimelb.edu.au |
| Justin Zhang| 1153289| SHENGYEZ | Justinalovado | shengyez@student.unimelb.edu.au |
| Gaoyuan Hao| 1245722| gaoyuanh | BlueTriangleG | gaoyuanh@student.unimelb.edu.au |
|Xin Zhou| 1445951 | xzzho10 |XinZhou0417|xzzho10@student.unimelb.edu.au|

## Deployed App

[Coming soon...]()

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

- **Identity Field Pattern**: Unique database identifiers maintained in domain objects

- **Foreign Key Mapping**: Efficient relationship management between domain entities

- **Unit of Work Pattern**: Coordinated transaction management for business operations

#### Inheritance Strategy

The system implements **Single Table Inheritance** for user role management, allowing efficient storage and retrieval of Driver and Rider entities while maintaining type safety and polymorphic behavior.

#### Concurrency Management

To handle concurrent access in a multi-user environment, the platform employs:

- **Optimistic Locking**: For wallet balance updates during ride completion

- **Pessimistic Locking**: For critical ride state transitions to prevent race conditions

- **Database-level Constraints**: Ensuring data integrity at the storage layer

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

## Change Log

|Name|Date|Change Link|
|----|----|-----------|
| | | |
