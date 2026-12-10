# MongoDB Setup & Schema Guide

All three services use **Spring Data MongoDB** (`spring-boot-starter-data-mongodb`) with `auto-index-creation=true` and auditing (`@CreatedDate`, `@LastModifiedDate`).

---

## 1. Environment Configuration

Copy `.env.example` to `.env` in `JFSD_Training/`:
```env
MONGODB_URI=mongodb+srv://<username>:<password>@<cluster-url>/event_management?retryWrites=true&w=majority
MONGODB_DATABASE=event_management
APPROVAL_MONGODB_URI=mongodb+srv://<username>:<password>@<cluster-url>/approval_flow_db?retryWrites=true&w=majority
APPROVAL_MONGODB_DATABASE=approval_flow_db
JWT_SECRET=<at-least-32-char-random-secret>
```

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

## 3. Importing `users.json` & `requests.json` (`Approval_workflow`)

To import supplied Extended JSON files (`$oid`, `$date` wrappers kept intact):
```bash
mongoimport --uri="<YOUR_APPROVAL_MONGODB_URI>" --collection=users --jsonArray --file=users.json
mongoimport --uri="<YOUR_APPROVAL_MONGODB_URI>" --collection=requests --jsonArray --file=requests.json
```
Or via **MongoDB Compass** → select `approval_flow_db` → **Add Data → Import JSON**.
