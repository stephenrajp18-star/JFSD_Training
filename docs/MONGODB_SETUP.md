# MongoDB Setup & Schema Guide

This project uses **Spring Data MongoDB** (`spring-boot-starter-data-mongodb`) with automatic index creation (`spring.data.mongodb.auto-index-creation=true`) and auditing (`@CreatedDate`, `@LastModifiedDate`).

---

## 1. MongoDB Atlas Setup

1. Create a free cluster (`M0`) at https://www.mongodb.com/cloud/atlas.
2. Under **Security → Database Access**, create a database user with **Read and write to any database** privileges.
3. Under **Security → Network Access**, allow your IP address (or `0.0.0.0/0` for development/deployment).
4. Under **Database → Connect → Drivers**, copy your connection string:
   ```text
   mongodb+srv://<username>:<password>@<cluster-url>/<database>?retryWrites=true&w=majority
   ```
5. Copy `.env.example` to `.env` in `JFSD_Training/` and set:
   ```env
   MONGODB_URI=mongodb+srv://<username>:<password>@<cluster-url>/event_management?retryWrites=true&w=majority
   MONGODB_DATABASE=event_management
   JWT_SECRET=<at-least-32-char-random-secret>
   ```

> Never commit `.env` to Git. `.gitignore` is configured to exclude `.env` automatically.

---

## 2. Collections & Indexes

### `users` Collection
| Field | Type | Constraints / Notes |
|---|---|---|
| `_id` | `ObjectId` (`String`) | Primary key |
| `firstName` | `String` | Required (2–50 chars) |
| `lastName` | `String` | Required (2–50 chars) |
| `email` | `String` | **Unique index**, normalized lowercase |
| `password` | `String` | BCrypt hash (never returned in API responses) |
| `mobileNumber` | `String` | 10 digits |
| `role` | `String` | `USER` or `ORGANIZER` |
| `createdAt` | `Instant` | Auto-populated on insert |
| `updatedAt` | `Instant` | Auto-populated on update |

### `employees` Collection
| Field | Type | Constraints / Notes |
|---|---|---|
| `_id` | `ObjectId` (`String`) | Primary key |
| `firstName` | `String` | Required (2–50 chars) |
| `lastName` | `String` | Required (2–50 chars) |
| `email` | `String` | **Unique index**, normalized lowercase |
| `mobileNumber` | `String` | **Unique index**, 10 digits |
| `dateOfBirth` | `LocalDate` | Past date, age ≥ 18 |
| `gender` | `String` | `MALE`, `FEMALE`, or `OTHER` |
| `department` | `String` | `IT`, `HR`, `FINANCE`, `MARKETING`, `SALES`, `OPERATIONS` |
| `designation` | `String` | 3–50 chars |
| `salary` | `Double` | Minimum `10000.00` |
| `joiningDate` | `LocalDate` | Today or future date |
| `employmentType` | `String` | `FULL_TIME`, `PART_TIME`, or `CONTRACT` |
| `experience` | `Integer` | `0`–`40` years |
| `skills` | `List<String>` | 1–5 non-blank skills |
| `pinCode` | `String` | 6 digits |
| `address` | `String` | 10–200 chars |
| `createdBy` | `String` | Email of the authenticated `ORGANIZER` |
| `createdAt` | `Instant` | Auto-populated on insert |
| `updatedAt` | `Instant` | Auto-populated on update |
