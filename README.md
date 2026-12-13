# JFSD Training — Java & Spring Boot Assignment Repository

Five independent assignment exercises, each in its own folder:

1. **`User_management/`** (`com.training.userregistration`, port `8081`) — User CRUD REST API backed by MongoDB (`users` collection in `event_management`, open endpoints without login)
2. **`Employee_management/`** (`com.training.employeemanagement`, port `8080`) — Employee CRUD REST API with validation and department/employment-type queries backed by MongoDB (`employees` collection in `event_management`, open endpoints without login)
3. **`Approval_workflow_no_auth/`** (`com.example.approval`, port `8080`) — Two-collection (`users` & `requests`) Approval Workflow REST API backed by MongoDB (`approval_flow_db`), using the `X-User-Id` header without login or JWT
4. **`ChennaiRideApp/`** (`com.ridehailing`, Core Java 17) — Pure Java OOPs ride-hailing simulation (`Bike`, `Auto`, `CabEconomy`, `CabPremium`, 12 working-day scenarios, interactive `--menu` mode, and 26-assertion `SelfCheck`)
5. **`Approval_workflow/`** (`com.example.approval`, port `8080`) — Two-collection (`users` & `requests`) Approval Workflow REST API backed by MongoDB (`approval_flow_db`) with **HttpOnly JWT cookie + CSRF (`X-XSRF-TOKEN`)**

---

## Documentation Index

- **[API Reference & Examples](docs/API.md)** — Endpoints and error handling across the Spring Boot services
- **[MongoDB Setup & Collections](docs/MONGODB_SETUP.md)** — MongoDB configuration and sample-data import guide
- **[Approval Workflow (No Auth) Guide](Approval_workflow_no_auth/README.md)** — Setup and `X-User-Id` workflow endpoints
- **[Approval Workflow (JWT + CSRF) Guide](Approval_workflow/README.md)** — Setup, `curl` workflow, and Swagger CSRF usage
- **[Chennai Ride App Guide](ChennaiRideApp/README.md)** — Core Java 17 build/run instructions and OOPs map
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
├── User_management/              # Exercise 1: User CRUD with MongoDB (no login)
├── Employee_management/          # Exercise 2: Employee CRUD with MongoDB (no login)
├── Approval_workflow_no_auth/    # Exercise 3: Approval Workflow (users + requests, no login)
├── ChennaiRideApp/               # Exercise 4: OOP in Java — Chennai Ride App (Java 17)
└── Approval_workflow/            # Exercise 5: Approval Workflow with HttpOnly JWT + CSRF
```

---

## Quickstart (Local)

### 1. User Management (`User_management/`)
```bash
cd User_management
./mvnw spring-boot:run
```
API: `http://localhost:8081/api/users` | Swagger UI: `http://localhost:8081/swagger-ui.html`

### 2. Employee Management (`Employee_management/`)
```bash
cd Employee_management
./mvnw spring-boot:run
```
API: `http://localhost:8080/api/employees` | Swagger UI: `http://localhost:8080/swagger-ui.html`

### 3. Approval Workflow — No Auth (`Approval_workflow_no_auth/`)
Import the sample collections once, then start:
```bash
cd Approval_workflow_no_auth
mongoimport --uri="mongodb://localhost:27017/approval_flow_db" --collection=users    --jsonArray --file=sample-data/users.json
mongoimport --uri="mongodb://localhost:27017/approval_flow_db" --collection=requests --jsonArray --file=sample-data/requests.json
./mvnw spring-boot:run
```
Swagger UI: `http://localhost:8080/swagger-ui/index.html`

### 4. Chennai Ride App (`ChennaiRideApp/`)
```bash
cd ChennaiRideApp
chmod +x build.sh
./build.sh
```

### 5. Approval Workflow — JWT + CSRF (`Approval_workflow/`)
```bash
cd Approval_workflow
./mvnw spring-boot:run
```
Swagger UI: `http://localhost:8080/swagger-ui/index.html`

---

## Tests & Build Verification

```bash
(cd User_management && ./mvnw test)
(cd Employee_management && ./mvnw test)
(cd Approval_workflow_no_auth && ./mvnw clean package)
(cd Approval_workflow && ./mvnw clean package)
(cd ChennaiRideApp && ./build.sh)
```
