# Gang of Four Ride-Sharing System - Design Document

## Table of Contents
1. [Executive Summary](#executive-summary)
2. [System Architecture](#system-architecture)
3. [Design Patterns Implementation](#design-patterns-implementation)
4. [Domain Model Design](#domain-model-design)
5. [Data Mapping Strategy](#data-mapping-strategy)
6. [Implementation Roadmap](#implementation-roadmap)

## Executive Summary

This document outlines the design for implementing SWEN90007 Part 2 requirements for the Gang of Four ride-sharing system. The design builds upon the existing Driver Availability functionality to add User Authentication, Ride Management, and complete the core ride-sharing workflow.

### Part 2 Requirements Implementation
**Functionality:**
- ✅ Driver Availability Schedule (already implemented)
- ❌ User Registration and Authentication (2 patterns needed)
- ❌ View Rides - Driver (4 patterns needed)
- ❌ Accept Ride - Driver (5 patterns needed)
- ❌ Request Ride - Rider (8 patterns needed)

**Design Patterns:**
- ✅ Layered Architecture (already implemented)
- ✅ Domain Model Pattern (partially implemented)
- ✅ Identity Field Pattern (already implemented)
- ✅ Foreign Key Mapping (schema ready)
- ❌ Inheritance Pattern (needs implementation)
- ❌ Data Mapper (needs implementation)
- ❌ Authentication & Authorization (needs implementation)

## System Architecture

### Current Architecture Foundation
The system already implements a solid **Layered Architecture** with:
- **Presentation Layer**: `DriverAvailabilityServlet.java`
- **Service Layer**: `DriverAvailabilityService.java`
- **Domain Layer**: `Driver.java`, `DriverAvailability.java`, `TimeSlot.java`
- **Data Access Layer**: `DriverAvailabilityDAO.java`

### Database Schema Analysis
Based on your `schema.sql`, the database structure is complete and well-designed:

```
app_user (id, name, email, password, role)  ← Base table for inheritance
    ↓
driver (id) ← Inherits from app_user         rider (id) ← Inherits from app_user
    ↓                                            ↓
driver_availability (id, day_of_week, ...)      ride (id, pickup_postcode, ...)
                                                 ↓
wallet (id, balance, currency, user_id)     payment_record (id, amount, ...)
```

## Design Patterns Implementation

### 1. Inheritance Pattern: Table Per Class Hierarchy
**Strategy**: Use existing `app_user` → `driver`/`rider` structure

**Design Decision**:
- `AppUser` as abstract base class with common attributes (id, name, email, password, role)
- `Driver` and `Rider` as concrete subclasses with specialized behavior
- Database mapping uses separate tables with shared primary key

### 2. Domain Model Pattern Enhancement
**Current State**: Already implemented for `DriverAvailability` with business logic
**Extension Needed**: Rich domain objects for:
- `Ride` with status transition validation and availability checking
- `FareCalculator` with business rules for zone-based pricing
- `Wallet` with transaction validation

### 3. Identity Field Pattern
**Current Implementation**: UUID generation in `DriverAvailability`
**Extension**: Apply same pattern to `Ride`, `Wallet`, `PaymentRecord`

### 4. Foreign Key Mapping
**Current Implementation**: `driver_availability.driver_id` → `driver.id`
**Extension**: Complete mapping for:
- `ride.rider_id` → `rider.id`
- `ride.driver_id` → `driver.id`
- `wallet.user_id` → `app_user.id`
- `payment_record.ride_id` → `ride.id`

### 5. Data Mapper Pattern
**Implementation Strategy**: Explicit mapping between domain objects and database records
- Separate mapping methods for object-to-SQL and ResultSet-to-object
- No ORM framework - manual mapping to demonstrate pattern understanding

### 6. Authentication & Authorization
**Design**: Role-based access control using `app_user.role` field
- Session-based authentication through servlets
- Authorization based on user role (DRIVER/RIDER) and business rules

## Domain Model Design

### Core Business Entities

#### User Hierarchy (Inheritance Pattern)
```
AppUser (abstract)
├── name, email, password, role
├── authenticate(), canPerformAction()
│
├── Driver extends AppUser
│   ├── Business Logic: isEligibleToAcceptRides(), isWithinAvailability()
│   └── Behavior: Can view/accept rides, view wallet
│
└── Rider extends AppUser
    ├── Business Logic: canRequestRide(), hasSufficientFunds()
    └── Behavior: Can request rides, top up wallet, view history
```

#### Ride Lifecycle Management
```
Ride
├── Status: REQUESTED → ACCEPTED → ENROUTE → COMPLETED
├── Business Logic: canBeAcceptedBy(), isWithinAvailabilityWindow()
├── Validation: validateStatusTransition()
└── Integration: Works with DriverAvailability to check eligibility
```

#### Fare Calculation Engine
```
FareCalculator
├── Airport Fare: 3045 → $60.00 (highest priority)
├── Interstate Fare: non-3xxx → $500.00
├── Regional Fare: 3300-3999 → $220.00
└── Metro Fare: 3000-3299 → $40.00 (default)
```

#### Wallet & Payment System
```
Wallet
├── Business Logic: debit(), credit(), hasSufficientFunds()
├── Validation: amount limits, balance checks
└── Integration: PaymentRecord creation for audit trail
```

## Data Mapping Strategy

### Key Mapping Requirements

#### 1. User Inheritance Mapping
```sql
-- Query to load Driver with user details
SELECT u.*, d.license_number, d.vehicle_info, d.rating
FROM app_user u
JOIN driver d ON u.id = d.id
WHERE u.id = ?
```

#### 2. Ride with Availability Checking
```sql
-- Query for available rides considering driver availability
SELECT r.* FROM ride r
WHERE r.status = 'REQUESTED'
AND (driver has no availability OR ride time within availability window)
```

#### 3. Payment Processing
```sql
-- Multi-table transaction for ride completion
UPDATE wallet SET balance = balance - ? WHERE user_id = ?  -- Debit rider
UPDATE wallet SET balance = balance + ? WHERE user_id = ?  -- Credit driver
UPDATE ride SET status = 'COMPLETED' WHERE id = ?
INSERT INTO payment_record (id, amount, paid_at, ride_id) VALUES (?, ?, ?, ?)
```

### Data Mapper Implementation Strategy
- **Separate Concern**: Mapping logic separate from domain objects
- **Bidirectional**: Object → SQL and ResultSet → Object methods
- **Consistent**: Follow existing `DriverAvailabilityDAO` pattern
- **Transactional**: Handle complex operations (payment processing)

## Implementation Roadmap

### Phase 1: Core Infrastructure (Priority 1)

#### 1.1 User Authentication System
**Components to Create:**
- `AppUser.java` (abstract base class)
- `Driver.java` (extends AppUser)
- `Rider.java` (extends AppUser)
- `UserDAO.java` (Data Mapper implementation)
- `AuthenticationService.java` (business logic)
- `AuthenticationServlet.java` (API endpoint)

**Key Implementation Points:**
- Demonstrate Inheritance Pattern with Table Per Class Hierarchy
- Implement role-based authorization
- Use existing database schema structure

#### 1.2 Ride Domain Model
**Components to Create:**
- `Ride.java` (rich domain object)
- `RideStatus.java` (enum with transition validation)
- `RideDAO.java` (Data Mapper)
- `RideService.java` (business logic coordination)
- `RideServlet.java` (API endpoints)

**Business Logic Focus:**
- Status transition validation (REQUESTED → ACCEPTED → ENROUTE → COMPLETED)
- Integration with existing DriverAvailability system
- Driver eligibility checking

### Phase 2: Business Logic Integration (Priority 2)

#### 2.1 Fare Calculation Engine
**Components to Create:**
- `FareCalculator.java` (domain service)
- Integration with Ride request process
- Postcode validation using existing `postcode` table

#### 2.2 Wallet & Payment System
**Components to Create:**
- `Wallet.java` (domain object)
- `PaymentRecord.java` (domain object)
- `WalletDAO.java` (Data Mapper)
- `PaymentRecordDAO.java` (Data Mapper)
- `WalletService.java` (transaction coordination)

### Phase 3: Frontend Integration (Priority 3)

#### 3.1 API Integration
**Updates Needed:**
- Enhance `DriverViewRidesPage.jsx` with real API calls
- Implement `RiderRequestRidePage.jsx` functionality
- Add authentication flow to React app

#### 3.2 User Experience Flow
- Login/Register → Role-based dashboard → Core functionality

### Implementation Success Criteria

#### Design Pattern Demonstration
1. **Inheritance Pattern**: `AppUser` → `Driver`/`Rider` with different behaviors
2. **Domain Model Pattern**: Rich business logic in `Ride`, `Wallet`, `FareCalculator`
3. **Identity Field Pattern**: UUID generation for all new entities
4. **Foreign Key Mapping**: Complete relationship handling across all entities
5. **Data Mapper Pattern**: Explicit mapping methods in all DAO classes
6. **Authentication & Authorization**: Role-based access control

#### Functional Requirements
1. **User Registration**: Create accounts with role selection
2. **Authentication**: Login with email/password
3. **View Rides (Driver)**: Show rides based on availability schedule
4. **Accept Ride (Driver)**: Update ride status and assign driver
5. **Request Ride (Rider)**: Calculate fare and check wallet balance

#### Technical Requirements
- Build upon existing `DriverAvailability` architecture
- Use existing database schema without modifications
- Maintain layered architecture consistency
- Follow existing coding patterns and conventions

### Sample Data Requirements

**Test Users:**
```sql
INSERT INTO app_user VALUES ('driver-1', 'John Driver', 'john@test.com', 'password', 'DRIVER');
INSERT INTO app_user VALUES ('rider-1', 'Jane Rider', 'jane@test.com', 'password', 'RIDER');
INSERT INTO driver VALUES ('driver-1');
INSERT INTO rider VALUES ('rider-1');
INSERT INTO wallet VALUES ('wallet-1', 500.00, 'AUD', 'driver-1');
INSERT INTO wallet VALUES ('wallet-2', 100.00, 'AUD', 'rider-1');
```

**Test Postcodes:**
```sql
INSERT INTO postcode VALUES ('3000', 'Melbourne CBD');    -- Metro
INSERT INTO postcode VALUES ('3045', 'Melbourne Airport'); -- Airport
INSERT INTO postcode VALUES ('3350', 'Ballarat');         -- Regional
INSERT INTO postcode VALUES ('4000', 'Brisbane');         -- Interstate
```

**Test Rides:**
```sql
INSERT INTO ride VALUES ('ride-1', '3000', '3141', 40.00, NOW(), 'REQUESTED', 'rider-1', NULL);
```

This roadmap provides a clear path to implementing all Part 2 requirements while building upon your existing solid foundation and demonstrating all required design patterns.