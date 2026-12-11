# MongoDB Setup & Schema Guide

All three services use **Spring Data MongoDB** (`spring-boot-starter-data-mongodb`) with `auto-index-creation=true`.

---

## 1. Environment Configuration

- **`User_management` & `Employee_management`:** copy `.env.example` to `.env` in `JFSD_Training/` and set `JWT_SECRET` (plus `MONGODB_URI` if using MongoDB Atlas instead of `mongodb://localhost:27017/event_management`).
- **`Approval_workflow`:** defaults to `mongodb://localhost:27017/approval_flow_db` (override via `MONGODB_URI` and `JWT_SECRET` in production).

> Never commit `.env` to Git. `.gitignore` excludes `.env` automatically.

---

## 2. Databases & Collections

### Database: `event_management` (`User_management` & `Employee_management`)
- **`users`**: `id`, `firstName`, `lastName`, `email` (unique index), `password` (BCrypt hash), `mobileNumber`, `role` (`USER` | `ORGANIZER`), `createdAt`, `updatedAt`
- **`employees`**: `id`, `firstName`, `lastName`, `email` (unique index), `mobileNumber` (unique index), `dateOfBirth`, `gender`, `department`, `designation`, `salary`, `joiningDate`, `employmentType`, `experience`, `skills`, `pinCode`, `address`, `createdBy`, `createdAt`, `updatedAt`

### Database: `approval_flow_db` (`Approval_workflow`)
- **`users`**: `id`, `name`, `email` (unique index), `passwordHash`, `role` (`ADMIN` | `REVIEWER` | `USER`), `active` (`boolean`), `activeRequestCount`, `lastLoginAt`, `createdAt`, `updatedAt`, `version`
- **`requests`**: `id`, `requestNo` (unique index), `title`, `description`, `category` (`IT` | `HR` | `PROCUREMENT` | `FINANCE` | `GENERAL`), `priority` (`LOW` | `MEDIUM` | `HIGH` | `CRITICAL`), `status` (`DRAFT` | `PENDING` | `APPROVED` | `REJECTED` | `ESCALATED` | `CLOSED`), embedded `createdBy`, `assignedReviewer`, `sla`, `decision`, `history`, flags (`archived`, `deleted`), timestamps, `version`

---

## 3. Importing Sample Data (`Approval_workflow`)

Run once from `Approval_workflow/` into local `approval_flow_db`:
```bash
mongoimport --uri="mongodb://localhost:27017/approval_flow_db" --collection=users    --jsonArray --file=sample-data/users.json
mongoimport --uri="mongodb://localhost:27017/approval_flow_db" --collection=requests --jsonArray --file=sample-data/requests.json
```
Or via **MongoDB Compass** → select `approval_flow_db` → **Add Data → Import JSON**.
