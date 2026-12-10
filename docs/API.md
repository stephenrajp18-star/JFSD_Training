# API Reference — User Registration & Employee Management

- **`user-registration` Base URL:** `http://localhost:8081` (Swagger: `http://localhost:8081/swagger-ui.html`)
- **`employeemanagement` Base URL:** `http://localhost:8080` (Swagger: `http://localhost:8080/swagger-ui.html`)

Both services share the same `JWT_SECRET` and MongoDB `event_management` database — register/log in via `user-registration` (`:8081`) and use the returned Bearer token on both services.

All protected endpoints require the header:
```http
Authorization: Bearer <JWT_TOKEN>
```

All success responses follow the `ApiResponse<T>` envelope:
```json
{
  "success": true,
  "message": "...",
  "data": { },
  "timestamp": "2026-12-10T05:30:00Z"
}
```

---

## 1. Health Check (Public)

### `GET /api/health`
Verifies application status and MongoDB connectivity on either service (`:8081` or `:8080`).

**Response (`200 OK`):**
```json
{
  "success": true,
  "message": "Service is healthy",
  "data": {
    "status": "UP",
    "service": "user-registration",
    "database": "event_management",
    "mongoPing": 1
  },
  "timestamp": "2026-12-10T05:30:00Z"
}
```

---

## 2. Authentication (`user-registration`:8081, Public)

### `POST /api/auth/register`
Registers a new user (`USER` or `ORGANIZER`; defaults to `USER` if omitted) and returns a signed JWT inside `data`.

**Request Body:**
```json
{
  "firstName": "Alice",
  "lastName": "Smith",
  "email": "alice@example.com",
  "password": "Password123",
  "mobileNumber": "9876543210",
  "role": "USER"
}
```

**Response (`201 Created`):**
```json
{
  "success": true,
  "message": "User registered successfully",
  "data": {
    "token": "<jwt-token>",
    "id": "67573a1b2c3d4e5f6a7b8c9d",
    "firstName": "Alice",
    "lastName": "Smith",
    "email": "alice@example.com",
    "mobileNumber": "9876543210",
    "role": "USER"
  },
  "timestamp": "2026-12-10T05:30:00Z"
}
```

### `POST /api/auth/login`
Authenticates an existing user and returns a signed JWT inside `data`.

**Request Body:**
```json
{
  "email": "alice@example.com",
  "password": "Password123"
}
```

**Response (`200 OK`):** Same `ApiResponse<AuthResponse>` structure with `"message": "Login successful"`.  
**Error (`401 Unauthorized`):** Invalid email or password.

---

## 3. User Management (`user-registration`:8081, JWT Required)

| Method | Endpoint | Access | Description |
|---|---|---|---|
| `GET` | `/api/users/me` | Any authenticated user | Fetch own profile |
| `PUT` | `/api/users/me` | Any authenticated user | Update own profile |
| `GET` | `/api/users` | `ORGANIZER` only | List all registered users |
| `GET` | `/api/users/{id}` | `ORGANIZER` or Owner | Get user by ID |
| `PUT` | `/api/users/{id}` | `ORGANIZER` or Owner | Update user by ID |
| `DELETE` | `/api/users/{id}` | `ORGANIZER` or Owner | Delete user by ID |

### `PUT /api/users/me` Request Body
```json
{
  "firstName": "Alice",
  "lastName": "Johnson",
  "email": "alice.johnson@example.com",
  "mobileNumber": "9876543210"
}
```

---

## 4. Employee Management (`employeemanagement`:8080, JWT Required)

| Method | Endpoint | Access | Description |
|---|---|---|---|
| `POST` | `/api/employees` | `ORGANIZER` only | Create a new employee |
| `GET` | `/api/employees` | Any authenticated user | List all employees |
| `GET` | `/api/employees/{id}` | Any authenticated user | Get employee by ID |
| `PUT` | `/api/employees/{id}` | `ORGANIZER` only | Update employee by ID |
| `DELETE` | `/api/employees/{id}` | `ORGANIZER` only | Delete employee by ID |
| `GET` | `/api/employees/department/{department}` | Any authenticated user | Filter by department |
| `GET` | `/api/employees/type/{type}` | Any authenticated user | Filter by employment type |

### Allowed Enumerated Values
- **gender:** `MALE`, `FEMALE`, `OTHER`
- **department:** `IT`, `HR`, `FINANCE`, `MARKETING`, `SALES`, `OPERATIONS`
- **employmentType:** `FULL_TIME`, `PART_TIME`, `CONTRACT`
- **Age rule:** Employee `dateOfBirth` must make them at least **18 years old**.

### `POST /api/employees` Request Body
```json
{
  "firstName": "Ravi",
  "lastName": "Kumar",
  "email": "ravi@example.com",
  "mobileNumber": "9888777666",
  "dateOfBirth": "1997-04-10",
  "gender": "MALE",
  "department": "IT",
  "designation": "Backend Engineer",
  "salary": 75000.0,
  "joiningDate": "2026-12-20",
  "employmentType": "FULL_TIME",
  "experience": 4,
  "skills": ["Java", "Spring Boot", "MongoDB"],
  "pinCode": "600001",
  "address": "10 Mount Road, Chennai, Tamil Nadu"
}
```

---

## 5. Standard Error Responses (`ErrorResponse`)

| Status | Cause |
|---|---|
| `400 Bad Request` | Bean validation errors (`messages` map) or invalid business rule (e.g., age < 18, invalid department) |
| `401 Unauthorized` | Missing, expired, or invalid JWT token / wrong login credentials |
| `403 Forbidden` | Authenticated user lacks required role (`ORGANIZER`) or ownership |
| `404 Not Found` | User or Employee ID not found |
| `409 Conflict` | Duplicate email or mobile number |
