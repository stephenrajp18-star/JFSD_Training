# JFSD Training — Spring Boot & MongoDB Microservices

Three independent **Spring Boot 3.5.7 (Java 21)** Maven projects connected to **MongoDB Atlas**:

1. **`User_management/`** (`com.training.userregistration`, port `8081`) — User registration, login, JWT authentication, and profile management
2. **`Employee_management/`** (`com.training.employeemanagement`, port `8080`) — Employee CRUD, validation, department/type filtering with JWT & role checks
3. **`Approval_workflow/`** (`com.example.approvalflow`, port `8082`) — Two-collection (`users` & `requests`) Approval Workflow API (`DRAFT` → `PENDING` → `APPROVED` / `REJECTED` / `ESCALATED` → `CLOSED`, archive, soft-delete, SLA & history tracking)

---

## Documentation Index

- **[API Reference & Examples](docs/API.md)** — Endpoints, payloads, ports, and error formats across all 3 services
- **[MongoDB Setup & Collections](docs/MONGODB_SETUP.md)** — Atlas setup, `.env` instructions, collection schemas, and `mongoimport` guide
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
└── Approval_workflow/                 # Port 8082 (users & requests collections in approval_flow_db)
    ├── mvnw
    ├── pom.xml
    └── src/main/java/com/example/approvalflow/
        ├── ApprovalFlowApplication.java
        ├── enums/       (Role, RequestStatus, RequestPriority, RequestCategory)
        ├── model/       (User, ApprovalRequest)
        ├── repository/  (UserRepository, RequestRepository)
        ├── dto/         (CreateUserDto, UserActiveDto, UserResponseDto, CreateRequestDto, SubmitRequestDto, RequestDecisionDto, RequestActionDto, RequestResponseDto)
        ├── service/     (UserService, RequestNumberService, RequestService)
        ├── controller/  (UserController, RequestController, HealthController)
        ├── exception/   (BadRequestException, ConflictException, ForbiddenOperationException, ResourceNotFoundException, GlobalExceptionHandler)
        ├── config/      (CorsConfig, MongoConfig, OpenApiConfig, PasswordConfig)
        └── common/      (ApiResponse, ApiErrorResponse)
```

---

## Quickstart (Local)

1. **Create `.env` in `JFSD_Training/`** from `.env.example` and fill in your `MONGODB_URI`, `APPROVAL_MONGODB_URI`, and `JWT_SECRET`.

2. **Run each service:**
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
   - `Approval_workflow` (port `8082`):
     ```bash
     cd Approval_workflow && ./mvnw spring-boot:run
     ```
     Swagger UI: `http://localhost:8082/swagger-ui.html`

3. **Run Tests:**
   ```bash
   (cd User_management && ./mvnw test)
   (cd Employee_management && ./mvnw test)
   (cd Approval_workflow && ./mvnw test)
   ```
