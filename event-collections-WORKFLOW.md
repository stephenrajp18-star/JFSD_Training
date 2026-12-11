# Event Registration Management System: Collections, ER Diagram and Workflow

> Reference: `WORKFLOW.md` (MongoDB collections, JWT with revoked tokens, audit log, guarded updates) applied to the FSD-07 requirements: ORGANIZER creates events with a capacity limit; USER registers; registration closes automatically when the event is full.

## 1. Collections

| Collection name | Why the collection exists | Sample data |
|---|---|---|
| `users` | Stores every account (USER self-registers, ORGANIZER is seeded) with the hashed password and role. Login and role-based access control read from it. | `{ _id: "u001", name: "Priya", email: "priya@events.com", passwordHash: "$2b$10$Xk...", role: "ORGANIZER", active: true }`<br>`{ _id: "u002", name: "Asha", email: "asha@events.com", passwordHash: "$2b$10$Qm...", role: "USER", active: true }` |
| `events` | Stores each event an ORGANIZER creates, with its capacity, the number of seats taken and its status. | `{ _id: "e101", title: "React Workshop", venue: "Lab 2", eventDate: "2026-12-20", capacity: 50, registeredCount: 12, status: "OPEN", createdBy: "u001" }`<br>`{ _id: "e102", title: "AI Seminar", venue: "Main Hall", eventDate: "2026-12-22", capacity: 2, registeredCount: 2, status: "CLOSED", createdBy: "u001" }` (full) |
| `registrations` | Links a USER to an event. The USER reads their own status; the ORGANIZER sees all registrations. | `{ _id: "r201", eventId: "e101", userId: "u002", status: "CONFIRMED", registeredAt: "2026-12-04T10:15:00Z" }` |
| `audit_logs` | Records logins, event changes and registrations. | `{ _id: "l501", actorId: "u002", action: "EVENT_REGISTERED", entityType: "registration", entityId: "r201", createdAt: "2026-12-04T10:15:00Z" }` |
| `revoked_tokens` | Holds the JWT id (jti) of logged-out tokens so they are rejected. A TTL index removes expired rows. | `{ _id: "t301", jti: "9f2c1e7a-4b0d", userId: "u002", expiresAt: "2026-12-04T18:00:00Z" }` |

## 2. Relations

| Relation | Type | Field |
|---|---|---|
| users → events (creates) | One-to-many (1 : N) | `events.createdBy` → `users._id` |
| users → registrations (makes) | One-to-many (1 : N) | `registrations.userId` → `users._id` |
| events → registrations (receives) | One-to-many (1 : N) | `registrations.eventId` → `events._id` |
| users ↔ events (attends) | Many-to-many (M : N) | through `registrations` |
| users → audit_logs (performs) | One-to-many (1 : N) | `audit_logs.actorId` → `users._id` |
| users → revoked_tokens (owns) | One-to-many (1 : N) | `revoked_tokens.userId` → `users._id` |

Relations are stored as `ObjectId` references (MongoDB has no foreign-key constraint), so the application checks them. `audit_logs.entityId` can point to an event or a registration, based on `entityType`.

## 3. ER diagram

```mermaid
erDiagram
    users ||--o{ events : creates
    users ||--o{ registrations : makes
    events ||--o{ registrations : receives
    users ||--o{ audit_logs : performs
    users ||--o{ revoked_tokens : owns

    users {
        ObjectId _id PK
        string name
        string email UK
        string passwordHash
        enum role
        boolean active
        date createdAt
    }
    events {
        ObjectId _id PK
        string title
        string description
        string venue
        date eventDate
        int capacity
        int registeredCount
        enum status
        ObjectId createdBy FK
        date createdAt
        date updatedAt
    }
    registrations {
        ObjectId _id PK
        ObjectId eventId FK
        ObjectId userId FK
        enum status
        date registeredAt
    }
    audit_logs {
        ObjectId _id PK
        ObjectId actorId FK
        string action
        string entityType
        ObjectId entityId
        date createdAt
    }
    revoked_tokens {
        ObjectId _id PK
        string jti UK
        ObjectId userId FK
        date expiresAt
    }
```

## 4. Registration workflow

```mermaid
flowchart TD
    A([USER clicks Register]) --> B{Valid JWT?}
    B -- no --> E1[401 Unauthorized]
    B -- yes --> C{Role is USER?}
    C -- no --> E2[403 Forbidden]
    C -- yes --> X{Event exists?}
    X -- no --> E5[404 Not Found]
    X -- yes --> D{Already registered?}
    D -- yes --> E3[409 Already registered]
    D -- no --> F["Atomic seat reservation<br/>only if OPEN and registeredCount < capacity"]
    F --> G{Seat reserved?}
    G -- no --> E4[409 Registration closed]
    G -- yes --> H[Insert registration]
    H --> I{Insert succeeded?}
    I -- no --> J["Release the seat, reopen event<br/>return error"]
    I -- yes --> K[Write audit log]
    K --> L([201 CONFIRMED])
```

**Capacity rule:** the check and the increment happen in one update, so two users cannot both take the last seat. The same update closes the event when it becomes full.

```javascript
db.events.findOneAndUpdate(
  { _id: eventId, status: "OPEN", $expr: { $lt: ["$registeredCount", "$capacity"] } },
  [
    { $set: { registeredCount: { $add: ["$registeredCount", 1] } } },
    { $set: { status: { $cond: [{ $gte: ["$registeredCount", "$capacity"] }, "CLOSED", "OPEN"] } } }
  ],
  { returnDocument: "after" }
)
```

**Capacity edits:** an ORGANIZER cannot set `capacity` below `registeredCount`. Raising it above `registeredCount` sets the status back to `OPEN`.

**Available seats:** `capacity - registeredCount`, calculated on every request.

**Indexes:** `users.email` unique; `registrations (eventId, userId)` unique (no double registration); `registrations.userId`; `revoked_tokens.jti` unique; `revoked_tokens.expiresAt` TTL (`expireAfterSeconds: 0`).

## 5. API endpoints and access

| Method | Endpoint | Who | Purpose |
|---|---|---|---|
| POST | `/api/auth/register` | Public | Create a USER account |
| POST | `/api/auth/login` | Public | Log in, receive JWT |
| POST | `/api/auth/logout` | USER, ORGANIZER | Revoke the token |
| GET | `/api/events` | USER, ORGANIZER | List events with available seats |
| POST | `/api/events` | ORGANIZER | Create an event |
| PUT | `/api/events/{id}` | ORGANIZER | Update an event |
| DELETE | `/api/events/{id}` | ORGANIZER | Delete an event with no registrations |
| POST | `/api/events/{id}/register` | USER | Register for an event |
| GET | `/api/registrations/me` | USER | View own registration status |
| GET | `/api/registrations` | ORGANIZER | View all registrations |
