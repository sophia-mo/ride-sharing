1. Enterprise Systems

Handle persistent data (long-lived, often years).

Support millions of concurrent users.

Require performance, scalability, integration with other enterprise apps.

Key performance concepts: response time, responsiveness, latency, throughput, load sensitivity, scalability, efficiency.

2. Architectural & Design Patterns
Levels

Architectural Patterns → system-wide structure (monolith, microservices, MVC, data store, pipe-and-filter).

Design Patterns → reusable solutions at component level (Singleton, Adapter, Observer).

Idioms → language-specific coding conventions.

Monolith vs Microservices

Monolith: simple deployment, centralized debugging, faster early development; poor scalability & flexibility.

Microservices: modular, scalable; but complex, costly, and slower to start.

4+1 View Model (for communicating architecture)

Logical View (functionality, class diagrams, state diagrams).

Process View (concurrency, sequence/activity diagrams).

Development View (package/component structure).

Physical View (deployment, mapping software → hardware).

+1 Scenarios (use cases to validate design).

3. Layered Architecture

Golden Rule: higher layer can only talk to the one directly below.

Typical 3 layers:

Presentation Layer → UI (React, JSP, CLI).

Business Layer → core rules & logic.

Data Layer → database/API access.

Benefits: maintainability, testability, reusability, parallel development.

Avoids Spaghetti Code → “Big Ball of Mud”.

4. Domain Logic Patterns

How to organise the “brains” (business rules):

Transaction Script

Straightforward, procedure per transaction.

✅ Simple, easy to trace.

❌ Doesn’t scale, duplicates logic, messy with complex rules.

Domain Model

Rich OO model; objects encapsulate both data + behaviour.

✅ Extensible, natural mapping to business, reusable.

❌ High complexity, requires strong OO skills.

Table Module

One class per table; methods act on table rows.

✅ More structure than transaction script, easier to manage.

❌ Still limited extensibility, doesn’t scale like a domain model.

5. Data Source Patterns

How domain logic talks to databases without SQL spaghetti:

Table Data Gateway (TDG): one gateway class per table, holds SQL for CRUD.

Row Data Gateway (RDG): one object per row, good with Transaction Script.

Active Record (AR): RDG + domain logic inside object, e.g. product.save().

Data Mapper: dedicated layer that maps between domain objects & DB, best for complex Domain Models.

6. Object-to-Relational Behavioural Patterns

Unit of Work: tracks changed/new/deleted objects, writes back efficiently in one commit.

Identity Map: ensures each DB row → only one in-memory object instance (prevents duplication).

Lazy Load: delay loading of heavy data until needed (e.g., Netflix viewing history).

7. Object-to-Relational Structural Patterns

How to map objects ↔ relational DB:

Identity Field: store DB ID in object (maintain object ↔ row mapping).

Foreign Key Mapping: object reference = foreign key column.

Association Table Mapping: for many-to-many relationships.

Inheritance Mapping:

Single Table: all classes → one table (null columns, simple).

Class Table: one table per class (normalized, but JOIN-heavy).

Concrete Table: one table per concrete subclass (fast reads, messy maintenance).