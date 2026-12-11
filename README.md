# JFSD Training — Spring Boot & MongoDB Projects

Three independent **Spring Boot 3.5.7 (Java 21)** Maven projects backed by **MongoDB**:

1. **`User_management/`** (`com.training.userregistration`, port `8081`) — User registration, login, JWT authentication, and profile management
2. **`Employee_management/`** (`com.training.employeemanagement`, port `8080`) — Employee CRUD, validation, department/type filtering with JWT & role checks
3. **`Approval_workflow/`** (`com.example.approval`, port `8080`, configurable via `PORT`) — Two-collection (`users` & `requests`) Approval Workflow REST API with **HttpOnly JWT cookie + CSRF (`X-XSRF-TOKEN`)** (`DRAFT` → `PENDING` → `APPROVED` / `REJECTED` / `ESCALATED` → `CLOSED`, archive, soft-delete, SLA & history tracking)

---

## Documentation Index

- **[API Reference & Examples](docs/API.md)** — Endpoints, auth modes, ports, and error handling across all 3 services
- **[MongoDB Setup & Collections](docs/MONGODB_SETUP.md)** — MongoDB configuration, collection schemas, and `sample-data` import guide
- **[Approval Workflow Guide](Approval_workflow/README.md)** — Detailed setup, `curl` workflow, and Swagger CSRF usage for `Approval_workflow`
- **[Environment Template](.env.example)** — Required environment variables (placeholders only)

---

## Project Structure

```text
JFSD_Training/
├── .env.example
├── .gitignore
├── README.md
├── docs/
│   ├── API.md
│   └── MONGODB_SETUP.md
├── User_management/                   # Port 8081 (users collection in event_management)
│   ├── mvnw
│   ├── pom.xml
│   └── src/main/java/com/training/userregistration/
│       ├── UserRegistrationApplication.java
│       ├── model/       (User, Role)
│       ├── repository/  (UserRepository)
│       ├── dto/         (RegisterRequest, LoginRequest, AuthResponse, UpdateUserRequest, UserResponse)
│       ├── service/     (AuthService, UserService)
│       ├── controller/  (AuthController, UserController, HealthController)
│       ├── security/    (JwtAuthFilter, JwtService, SecurityConfig)
│       ├── config/      (MongoConfig, OpenApiConfig, PasswordConfig)
│       └── common/      (ApiResponse, ErrorResponse, exception/*)
├── Employee_management/               # Port 8080 (employees collection in event_management)
│   ├── mvnw
│   ├── pom.xml
│   └── src/main/java/com/training/employeemanagement/
│       ├── EmployeeManagementApplication.java
│       ├── model/       (Employee)
│       ├── repository/  (EmployeeRepository)
│       ├── dto/         (EmployeeRequest, EmployeeResponse)
│       ├── service/     (EmployeeService)
│       ├── controller/  (EmployeeController, HealthController)
│       ├── security/    (JwtAuthFilter, JwtService, SecurityConfig)
│       ├── config/      (MongoConfig, OpenApiConfig)
│       └── common/      (ApiResponse, ErrorResponse, exception/*)
└── Approval_workflow/                 # Port 8080 default (users & requests in approval_flow_db)
    ├── docker-compose.yml
    ├── mvnw
    ├── pom.xml
    ├── README.md
    ├── sample-data/     (users.json, requests.json)
    └── src/main/java/com/example/approval/
        ├── ApprovalWorkflowApplication.java
        ├── model/       (User, ApprovalRequest, enums/*)
        ├── repository/  (UserRepository, RequestRepository)
        ├── dto/         (auth/*, user/*, request/*, common/*)
        ├── mapper/      (DtoMapper)
        ├── service/     (AuthService, UserService, RequestNumberService, RequestService)
        ├── controller/  (AuthController, UserController, RequestController)
        ├── security/    (UserPrincipal, CustomUserDetailsService, JwtService, JwtAuthenticationFilter, CsrfCookieFilter, SecurityConfig)
        ├── config/      (OpenApiConfig)
        └── exception/   (BadRequestException, ForbiddenException, ResourceNotFoundException, GlobalExceptionHandler)
```

---

## Quickstart (Local)

1. **For `User_management` & `Employee_management`:** create `.env` in `JFSD_Training/` from `.env.example` and set `JWT_SECRET` (and `MONGODB_URI` if using Atlas instead of `localhost:27017`).

2. **For `Approval_workflow`:** ensure MongoDB is running on `localhost:27017` and import the sample data once:
   ```bash
   cd Approval_workflow
   mongoimport --uri="mongodb://localhost:27017/approval_flow_db" --collection=users    --jsonArray --file=sample-data/users.json
   mongoimport --uri="mongodb://localhost:27017/approval_flow_db" --collection=requests --jsonArray --file=sample-data/requests.json
   ```

3. **Run each service:**
   - `User_management` (port `8081`):
     ```bash
     cd User_management && ./mvnw spring-boot:run
     ```
     Swagger UI: `http://localhost:8081/swagger-ui.html`
   - `Employee_management` (port `8080`):
     ```bash
     cd Employee_management && ./mvnw spring-boot:run
     ```
     Swagger UI: `http://localhost:8080/swagger-ui.html`
   - `Approval_workflow` (default port `8080`; pass `PORT=8082` if running alongside `Employee_management`):
     ```bash
     cd Approval_workflow && ./mvnw spring-boot:run
     ```
     Swagger UI: `http://localhost:8080/swagger-ui/index.html`

4. **Run Tests (`User_management` & `Employee_management`):**
   ```bash
   (cd User_management && ./mvnw test)
   (cd Employee_management && ./mvnw test)
   ```
   Build package for `Approval_workflow`:
   ```bash
   (cd Approval_workflow && ./mvnw clean package)
   ```
