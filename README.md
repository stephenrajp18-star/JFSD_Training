# JFSD Training — User & Employee Management System

A clean, production-structured **Spring Boot 3.5.7 (Java 21)** backend for **User Authentication/Management** and **Employee Management**, secured with **JWT + Role-Based Access Control** and persisted in **MongoDB Atlas**.

---

## Documentation Index

- **[API Reference & Examples](docs/API.md)** — Full endpoint specs, request/response payloads, and error codes
- **[MongoDB Setup & Collections](docs/MONGODB_SETUP.md)** — Atlas setup, environment variables, and collection schemas
- **[Environment Template](.env.example)** — Required `.env` keys (placeholders only)

---

## Project Structure

```text
JFSD_Training/
├── .env.example          # Environment variable template (never commit .env)
├── .gitignore            # Excludes .env, target/, IDE, and OS files
├── README.md             # Project overview & quickstart
├── docs/
│   ├── API.md            # REST API reference
│   └── MONGODB_SETUP.md  # Database setup & collection documentation
└── backend/
    ├── pom.xml
    └── src/
        ├── main/
        │   ├── java/com/training/management/
        │   │   ├── ManagementApplication.java
        │   │   ├── model/
        │   │   │   ├── Employee.java
        │   │   │   ├── Role.java
        │   │   │   └── User.java
        │   │   ├── repository/
        │   │   │   ├── EmployeeRepository.java
        │   │   │   └── UserRepository.java
        │   │   ├── dto/
        │   │   │   ├── AuthResponse.java
        │   │   │   ├── EmployeeRequest.java
        │   │   │   ├── EmployeeResponse.java
        │   │   │   ├── LoginRequest.java
        │   │   │   ├── RegisterRequest.java
        │   │   │   ├── UpdateUserRequest.java
        │   │   │   └── UserResponse.java
        │   │   ├── service/
        │   │   │   ├── AuthService.java
        │   │   │   ├── EmployeeService.java
        │   │   │   └── UserService.java
        │   │   ├── controller/
        │   │   │   ├── AuthController.java
        │   │   │   ├── EmployeeController.java
        │   │   │   ├── HealthController.java
        │   │   │   └── UserController.java
        │   │   ├── security/
        │   │   │   ├── JwtAuthFilter.java
        │   │   │   ├── JwtService.java
        │   │   │   └── SecurityConfig.java
        │   │   ├── config/
        │   │   │   ├── MongoConfig.java
        │   │   │   ├── OpenApiConfig.java
        │   │   │   └── PasswordConfig.java
        │   │   └── common/
        │   │       ├── ApiResponse.java
        │   │       ├── ErrorResponse.java
        │   │       └── exception/
        │   │           ├── DuplicateEmailException.java
        │   │           ├── DuplicateEmployeeException.java
        │   │           ├── DuplicateResourceException.java
        │   │           ├── GlobalExceptionHandler.java
        │   │           └── ResourceNotFoundException.java
        │   └── resources/
        │       └── application.properties
        └── test/java/com/training/management/
            └── ManagementApiTest.java
```

---

## Tech Stack

- **Language & Runtime:** Java 21, Apache Maven
- **Framework:** Spring Boot 3.5.7 (Spring Web, Spring Security, Bean Validation)
- **Database:** MongoDB Atlas via Spring Data MongoDB
- **Authentication:** Stateless JWT (`io.jsonwebtoken:jjwt` 0.12.6) + BCrypt password hashing
- **API Docs:** SpringDoc OpenAPI / Swagger UI (`2.8.9`)

---

## User Roles & Permissions

| Role | Capabilities |
|---|---|
| `USER` | Register, log in, view/update own profile, view/filter employees |
| `ORGANIZER` | All `USER` capabilities + list/manage all users + create, update, and delete employees |

---

## Quickstart (Local)

1. **Create `.env` in `JFSD_Training/`** from the template:
   ```bash
   cp .env.example .env
   ```
   Fill in your `MONGODB_URI`, `MONGODB_DATABASE`, and a 32+ character `JWT_SECRET`.

2. **Run tests:**
   ```bash
   cd backend
   mvn test
   ```

3. **Start the server:**
   ```bash
   cd backend
   mvn spring-boot:run
   ```

4. **Verify:**
   - Health check: `GET http://localhost:8080/api/health`
   - Swagger UI: `http://localhost:8080/swagger-ui.html`
