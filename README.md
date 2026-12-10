# JFSD Training — User Registration & Employee Management Systems

Two independent **Spring Boot 3.5.7 (Java 21)** Maven services following the exact layer-first package structure, connected to **MongoDB Atlas** (`event_management` database) and secured with shared **JWT + Role-Based Access Control**.

---

## Documentation Index

- **[API Reference & Examples](docs/API.md)** — Endpoints, payloads, ports, and error codes for both services
- **[MongoDB Setup & Collections](docs/MONGODB_SETUP.md)** — Atlas setup, `.env` instructions, and collection schemas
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
├── user-registration/                 # Port 8081 (User Auth & Management)
│   ├── pom.xml
│   └── src/main/java/com/training/userregistration/
│       ├── UserRegistrationApplication.java
│       ├── model/
│       │   ├── Role.java
│       │   └── User.java
│       ├── repository/
│       │   └── UserRepository.java
│       ├── dto/
│       │   ├── AuthResponse.java
│       │   ├── LoginRequest.java
│       │   ├── RegisterRequest.java
│       │   ├── UpdateUserRequest.java
│       │   └── UserResponse.java
│       ├── service/
│       │   ├── AuthService.java
│       │   └── UserService.java
│       ├── controller/
│       │   ├── AuthController.java
│       │   ├── HealthController.java
│       │   └── UserController.java
│       ├── security/
│       │   ├── JwtAuthFilter.java
│       │   ├── JwtService.java
│       │   └── SecurityConfig.java
│       ├── config/
│       │   ├── MongoConfig.java
│       │   ├── OpenApiConfig.java
│       │   └── PasswordConfig.java
│       └── common/
│           ├── ApiResponse.java
│           ├── ErrorResponse.java
│           └── exception/
│               ├── DuplicateEmailException.java
│               ├── GlobalExceptionHandler.java
│               └── ResourceNotFoundException.java
└── employeemanagement/                # Port 8080 (Employee Management)
    ├── pom.xml
    └── src/main/java/com/training/employeemanagement/
        ├── EmployeeManagementApplication.java
        ├── model/
        │   └── Employee.java
        ├── repository/
        │   └── EmployeeRepository.java
        ├── dto/
        │   ├── EmployeeRequest.java
        │   └── EmployeeResponse.java
        ├── service/
        │   └── EmployeeService.java
        ├── controller/
        │   ├── EmployeeController.java
        │   └── HealthController.java
        ├── security/
        │   ├── JwtAuthFilter.java
        │   ├── JwtService.java
        │   └── SecurityConfig.java
        ├── config/
        │   ├── MongoConfig.java
        │   └── OpenApiConfig.java
        └── common/
            ├── ApiResponse.java
            ├── ErrorResponse.java
            └── exception/
                ├── DuplicateEmployeeException.java
                ├── GlobalExceptionHandler.java
                └── ResourceNotFoundException.java
```

---

## Quickstart (Local)

1. **Create `.env` in `JFSD_Training/`** from `.env.example` with your `MONGODB_URI`, `MONGODB_DATABASE`, and `JWT_SECRET`.

2. **Run `user-registration` (port `8081`):**
   ```bash
   cd user-registration
   ./mvnw spring-boot:run
   ```
   Swagger UI: `http://localhost:8081/swagger-ui.html`

3. **Run `employeemanagement` (port `8080`):**
   ```bash
   cd employeemanagement
   ./mvnw spring-boot:run
   ```
   Swagger UI: `http://localhost:8080/swagger-ui.html`

4. **Run Tests:**
   ```bash
   ./user-registration/mvnw -f user-registration/pom.xml test
   ./employeemanagement/mvnw -f employeemanagement/pom.xml test
   ```
