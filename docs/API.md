# API Reference — User_management, Employee_management & Approval_workflow

- **`User_management`:** `http://localhost:8081` (Swagger: `http://localhost:8081/swagger-ui.html`)
- **`Employee_management`:** `http://localhost:8080` (Swagger: `http://localhost:8080/swagger-ui.html`)
- **`Approval_workflow`:** `http://localhost:8082` (Swagger: `http://localhost:8082/swagger-ui.html`)

---

## 1. User_management (`:8081`) & Employee_management (`:8080`)

Both services share `JWT_SECRET` and the `event_management` database. Protected endpoints require `Authorization: Bearer <JWT_TOKEN>`, and responses use `ApiResponse<T>`.

| Service | Method | Endpoint | Access | Purpose |
|---|---|---|---|---|
| `User_management` | `GET` | `/api/health` | Public | Health & MongoDB ping |
| `User_management` | `POST` | `/api/auth/register` | Public | Register (`USER` or `ORGANIZER`) & get JWT |
| `User_management` | `POST` | `/api/auth/login` | Public | Login & get JWT |
| `User_management` | `GET` | `/api/users/me` | Authenticated | Fetch own profile |
| `User_management` | `PUT` | `/api/users/me` | Authenticated | Update own profile |
| `User_management` | `GET` | `/api/users` | `ORGANIZER` | List all users |
| `User_management` | `GET/PUT/DELETE` | `/api/users/{id}` | `ORGANIZER` or Owner | Manage user by ID |
| `Employee_management` | `GET` | `/api/health` | Public | Health & MongoDB ping |
| `Employee_management` | `POST` | `/api/employees` | `ORGANIZER` | Create employee |
| `Employee_management` | `GET` | `/api/employees` | Authenticated | List all employees |
| `Employee_management` | `GET` | `/api/employees/{id}` | Authenticated | Fetch employee by ID |
| `Employee_management` | `PUT/DELETE` | `/api/employees/{id}` | `ORGANIZER` | Update or delete employee |
| `Employee_management` | `GET` | `/api/employees/department/{department}` | Authenticated | Filter by department |
| `Employee_management` | `GET` | `/api/employees/type/{type}` | Authenticated | Filter by employment type |

---

## 2. Approval_workflow (`:8082`)

Backed by two MongoDB collections (`users` and `requests`) in `approval_flow_db`.

### User Endpoints
| Method | Endpoint | Purpose |
|---|---|---|
| `GET` | `/api/users` | List safe `UserResponseDto` records (`passwordHash` never returned) |
| `GET` | `/api/users/{id}` | Fetch user by ID |
| `POST` | `/api/users` | Create a user (`ADMIN`, `REVIEWER`, `USER`) |
| `PATCH` | `/api/users/{id}/active` | Activate or deactivate a user (`{"active": true|false}`) |

### Request Workflow Endpoints
| Method | Endpoint | Transition / Purpose |
|---|---|---|
| `POST` | `/api/requests` | Create a `DRAFT` request (`createdByUserId` must be active) |
| `GET` | `/api/requests` | List/filter/paginate non-deleted requests (`?status=PENDING&page=0&size=20`) |
| `GET` | `/api/requests/{id}` | Fetch non-deleted request details |
| `GET` | `/api/requests/by-user/{userId}` | List non-deleted requests created by user |
| `POST` | `/api/requests/{id}/submit` | `DRAFT → PENDING` (assigns active `REVIEWER`, sets SLA, increments `activeRequestCount`) |
| `POST` | `/api/requests/{id}/approve` | `PENDING/ESCALATED → APPROVED` (requires active `REVIEWER` or `ADMIN`) |
| `POST` | `/api/requests/{id}/reject` | `PENDING/ESCALATED → REJECTED` (requires active `REVIEWER` or `ADMIN` and `reason`) |
| `POST` | `/api/requests/{id}/escalate` | `PENDING → ESCALATED` (marks SLA breached) |
| `POST` | `/api/requests/{id}/close` | Closes request (`→ CLOSED`) |
| `POST` | `/api/requests/{id}/archive` | Archives completed/closed request (`archived=true`) |
| `DELETE` | `/api/requests/{id}?actorUserId=...` | Soft-deletes request (`deleted=true`) |
