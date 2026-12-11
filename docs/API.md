# API Reference — User_management, Employee_management & Approval_workflow

- **`User_management`:** `http://localhost:8081` (Swagger: `http://localhost:8081/swagger-ui.html`)
- **`Employee_management`:** `http://localhost:8080` (Swagger: `http://localhost:8080/swagger-ui.html`)
- **`Approval_workflow`:** `http://localhost:8080` default or `PORT=8082` (Swagger: `http://localhost:8080/swagger-ui/index.html`)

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

## 2. Approval_workflow (`:8080` / `PORT=8082`)

Backed by two MongoDB collections (`users` and `requests`) in `approval_flow_db`. Uses an **HttpOnly `accessToken` cookie** for JWT auth and **`X-XSRF-TOKEN`** header (matching `XSRF-TOKEN` cookie) on all state-changing requests (`POST`, `PUT`, `PATCH`, `DELETE`).

### Auth & User Endpoints
| Method | Endpoint | Access | Purpose |
|---|---|---|---|
| `GET` | `/api/auth/csrf` | Public | Issue `XSRF-TOKEN` cookie and CSRF token |
| `POST` | `/api/auth/register` | Public + CSRF | Self-register a `USER` |
| `POST` | `/api/auth/login` | Public + CSRF | Authenticate & set HttpOnly `accessToken` cookie |
| `POST` | `/api/auth/logout` | Authenticated + CSRF | Clear `accessToken` cookie |
| `GET` | `/api/users/me` | Authenticated | Fetch logged-in user's profile |
| `GET` | `/api/users` | `ADMIN` | Paginated list of users (`passwordHash` never returned) |
| `GET` | `/api/users/{id}` | `ADMIN` | Fetch user by ID |
| `PUT` | `/api/users/{id}` | `ADMIN` | Update user name/email |
| `PATCH` | `/api/users/{id}/active` | `ADMIN` | Activate or deactivate a user |

### Request Workflow Endpoints
| Method | Endpoint | Access / Notes |
|---|---|---|
| `POST` | `/api/requests` | Create a `DRAFT` request (`createdBy` taken from logged-in principal) |
| `GET` | `/api/requests` | Filter/paginate non-deleted requests (`USER` sees own only; `REVIEWER`/`ADMIN` see all) |
| `GET` | `/api/requests/by-user/{userId}` | Requests created by user (own ID or `REVIEWER`/`ADMIN`) |
| `GET` | `/api/requests/{id}` | Fetch non-deleted request details |
| `PUT` | `/api/requests/{id}` | Creator updates `DRAFT` request |
| `POST` | `/api/requests/{id}/submit` | Creator submits `DRAFT → PENDING` (sets 3-day SLA) |
| `PATCH` | `/api/requests/{id}/assign/{reviewerId}` | `ADMIN` assigns a `REVIEWER` |
| `POST` | `/api/requests/{id}/approve` | `REVIEWER` or `ADMIN` approves `PENDING`/`ESCALATED` request |
| `POST` | `/api/requests/{id}/reject` | `REVIEWER` or `ADMIN` rejects `PENDING`/`ESCALATED` request |
| `POST` | `/api/requests/{id}/escalate` | `REVIEWER` or `ADMIN` escalates `PENDING` request after SLA due date |
| `POST` | `/api/requests/{id}/close` | `ADMIN` closes `APPROVED`/`REJECTED` request (`→ CLOSED`) |
| `POST` | `/api/requests/{id}/archive` | `ADMIN` archives `CLOSED` request (`archived=true`) |
| `DELETE` | `/api/requests/{id}` | Creator or `ADMIN` soft-deletes `DRAFT` request (`deleted=true`) |
