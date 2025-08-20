# Gang-of-Four Ride-Sharing Platform

## Overview

This repository contains the complete source code and documentation for the Gang-of-Four ride-sharing platform

### File structure

```

docs/ # Documents

└── part1/ # Part1 documentation

├── part1A/ # Part 1A documentation

└── part1B/ # Part 1B documentation

└── part2/ # Part2 documentation

└── part3/ # Part3 documentation

src/ # Source code

README.md

```

### Team Info

| Name | Student ID | Unimelb Username | GitHub Username | Email |

| ---- | ---------- | ---------------- | --------------- | ----- |

| Mo Chen | 1453286 | mcc3 | sophia-mo | mcc3@student.unimelb.edu.au |

| Justin Zhang| 1153289| SHENGYEZ | Justinalovado | shengyez@student.unimelb.edu.au |

| Gaoyuan Hao| 1245722| gaoyuanh | BlueTriangleG | gaoyuanh@student.unimelb.edu.au |

|Xin Zhou| 1445951 | xzzho10 |XinZhou0417|xzzho10@student.unimelb.edu.au|

## Deployed App

## System Architecture

### Architectural Overview

The Gang-of-Four platform follows a **Layered Architecture** pattern with clear separation of concerns across four distinct layers:

```

┌─────────────────────────────────────────┐

│ Presentation Layer │

│ (JSP/React Frontend + Servlets) │

├─────────────────────────────────────────┤

│ Service Layer │

│ (Business Logic Services) │

├─────────────────────────────────────────┤

│ Domain Model Layer │

│ (Rich Domain Objects) │

├─────────────────────────────────────────┤

│ Data Source Layer │

│ (Data Mappers + Database) │

└─────────────────────────────────────────┘

```

### Design Patterns Implementation

Our architecture incorporates several enterprise design patterns to ensure maintainability, scalability, and robust data management:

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
