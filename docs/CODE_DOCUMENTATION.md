# Library System - Code Documentation

Spring Boot 3.5.6 | Spring Cloud 2025.0.0 | Java 17 | PostgreSQL 16 | Docker Compose


**Faculty:** Faculty of Computers & Artificial Intelligence, Capital University
**Course:** Software Engineering-2 | **Team number:** ________

| # | Name | ID |
|:-:|---|---|
| 1 | | |
| 2 | | |
| 3 | | |
| 4 | | |
| 5 | | |
| 6 | | |
| 7 | | |

---

## 1. Overview

The Library System is a set of Spring Boot microservices. A frontend or Postman talks only to the **API Gateway**. The gateway finds the right service by its name in **Eureka**. Every service has its own database (same PostgreSQL server, separate databases).

| Module | Project folder | Eureka name | Port (host : container) | Database |
|---|---|---|---|---|
| Service registry | `eureka-service` | - | 8761 : 8761 | - |
| API Gateway | `api-gateway` | `api-gateway` | 8085 : 8085 | - |
| Members + login | `member-service` | `member-service` | **8090** : 8080 | `member_db` |
| Books | `book-service` | `book-service` | 8082 : 8082 | `book_db` |
| Loans | `loan-service` | `loan-service` | 8081 : 8081 | `loan_db` |
| Fines | `fines-service` | `fine-service` | 8084 : 8084 | `fine_db` |
| PostgreSQL | (image `postgres:16`) | - | 5433 : 5432 | the four databases above |

![Architecture](diagrams/10_architecture.png)

### 1.1 Repository structure
```
LibrarySystem/
├── docker-compose.yml          # starts everything
├── init-db.sql                 # creates the 4 databases
├── README.md
├── eureka-service/   (Dockerfile, pom.xml, src)
├── api-gateway/      (Dockerfile, pom.xml, src, static/index.html = simple frontend)
├── member-service/   (Dockerfile, pom.xml, src)
├── book-service/     (Dockerfile, pom.xml, src)
├── loan-service/     (Dockerfile, pom.xml, src)   <- Feign clients + AOP
├── fines-service/    (Dockerfile, pom.xml, src)
└── docs/             (SRS, diagrams, OCL, CODE_DOCUMENTATION, Postman collection)
```

### 1.2 Layers inside every business service
```
controller  -> receives HTTP, @Valid, @PreAuthorize, returns DTOs
service     -> business rules, @Transactional
repository  -> Spring Data JPA
model       -> @Entity classes
dto         -> request / response records (entities are never returned)
config      -> SecurityConfig, GlobalExceptionHandler (+ FeignConfig, DataSeeder where needed)
```
loan-service also has `client/` (OpenFeign) and `aspect/` (Spring AOP).

---

## 2. How a request travels

1. The client sends a request to `http://localhost:8085/api/...`.
2. The gateway matches the path and forwards it with `lb://<service-name>`. The name is resolved in Eureka (no fixed host and port).

| Path | Route id | Target |
|---|---|---|
| `/api/auth/**`, `/api/members/**` | member-service | `lb://member-service` |
| `/api/books/**` | book-service | `lb://book-service` |
| `/api/loans/**` | loan-service | `lb://loan-service` |
| `/api/fines/**` | fine-service | `lb://fine-service` |

3. The service checks the JWT, then the role (`@PreAuthorize`), then validates the body (`@Valid`), then runs the business rule in the service layer.
4. Any error goes to `GlobalExceptionHandler` and is returned in the common format (section 6).

Sequence diagrams: [borrow](diagrams/05_sequence_borrow.png), [late return](diagrams/06_sequence_return_late.png), [login](diagrams/07_sequence_login.png).

---

## 3. Services in detail

### 3.1 member-service (users, registration, login)
**Entity `Member`**: id, firstName, lastName, email (unique), phone, address, password (BCrypt), role (`ADMIN | LIBRARIAN | MEMBER`), active, createdAt. Methods: `updateProfile(...)`, `deactivate()`.

| Method | Path | Roles | Success | Errors |
|---|---|---|---|---|
| POST | `/api/auth/register` | public | 201 | 400, 409 |
| POST | `/api/auth/login` | public | 200 | 400, 401 |
| GET | `/api/members` | ADMIN, LIBRARIAN | 200 | 401, 403 |
| GET | `/api/members/me` | MEMBER | 200 | 401, 403 |
| PUT | `/api/members/me` | MEMBER | 200 | 400, 401, 403 |
| GET | `/api/members/{id}` | ADMIN, LIBRARIAN, SERVICE | 200 | 403, 404 |
| PUT | `/api/members/{id}` | ADMIN, LIBRARIAN | 200 | 400, 403, 404 |
| DELETE | `/api/members/{id}` | ADMIN | 204 | 403, 404, 409 |

Key logic (`MemberService`):
- `register`: refuses an existing e-mail (409), hashes the password with BCrypt, role is always `MEMBER`.
- `login`: finds the member by e-mail, requires `active`, checks BCrypt, builds a JWT: `sub = member id`, claim `role`, expiry 2 hours, HS256. Wrong data always gives the same 401 message, so an attacker cannot learn which e-mails exist.
- `deactivate`: soft delete; refuses if already inactive (409).
- `DataSeeder` creates `admin@library.com / admin12345` and `librarian@library.com / librarian123` on the first run (admin gets id 1, librarian id 2 on an empty database).

### 3.2 book-service
**Entity `Book`**: id, title, author, isbn (unique), category, totalCopies, availableCopies, publishedYear, active, `@Version` version. Methods: `update`, `borrowCopy`, `returnCopy`, `deactivate`. Database check: `available_copies >= 0 and available_copies <= total_copies`.

| Method | Path | Roles | Success | Errors |
|---|---|---|---|---|
| POST | `/api/books` | ADMIN, LIBRARIAN | 201 | 400, 403, 409 |
| GET | `/api/books` | ADMIN, LIBRARIAN, MEMBER | 200 | 401 |
| GET | `/api/books/{id}` | ADMIN, LIBRARIAN, MEMBER | 200 | 401, 404 |
| PUT | `/api/books/{id}` | ADMIN, LIBRARIAN | 200 | 400, 403, 404, 409 |
| DELETE | `/api/books/{id}` | ADMIN, LIBRARIAN | 204 | 403, 404, 409 |
| POST | `/api/books/{id}/borrow` | SERVICE (internal) | 204 | 403, 409 |
| POST | `/api/books/{id}/return` | SERVICE (internal) | 204 | 403, 409 |

Key logic (`BookService`): unique ISBN on add/update; `update` refuses a total lower than the borrowed copies; `deactivate` refuses if any copy is borrowed; `borrowCopy` refuses an inactive book or zero available copies; `returnCopy` refuses when all copies are already in the library. `@Version` makes two parallel "take the last copy" requests fail instead of both succeeding.

### 3.3 loan-service
**Entity `Loan`**: id, memberId, bookId, borrowDate, dueDate (= borrowDate + 14), returnDate. `getStatus()` is *calculated*: `RETURNED` if `returnDate != null`, `OVERDUE` if today is after `dueDate`, otherwise `BORROWED` (it is not stored). Database check: `due_date > borrow_date`.

| Method | Path | Roles | Success | Errors |
|---|---|---|---|---|
| POST | `/api/loans` | ADMIN, LIBRARIAN, or `memberId` = own id | 201 | 400, 403, 404, 409, 503 |
| PATCH | `/api/loans/{id}/return` | ADMIN, LIBRARIAN | 200 | 403, 404, 409, 503 |
| GET | `/api/loans` | ADMIN, LIBRARIAN | 200 | 403 |
| GET | `/api/loans/{id}` | ADMIN, LIBRARIAN | 200 | 403, 404 |
| GET | `/api/loans/member/{memberId}` | ADMIN, LIBRARIAN, or own id | 200 | 403 |
| GET | `/api/loans/book/{bookId}` | ADMIN, LIBRARIAN | 200 | 403 |

**Borrow** (`LoanService.borrow`), in this order:
1. `MemberClient.getMember` -> member must be active, else 409 "Member is not active".
2. `countByMemberIdAndReturnDateIsNull >= 3` -> 409 "Member already has 3 books".
3. `FineClient.getFines` -> any unpaid fine -> 409 "Member has unpaid fines".
4. Save the loan, then `BookClient.borrowCopy`. If book-service answers 404/409 the exception rolls the whole `@Transactional` method back, so the loan is not stored.

**Return** (`LoanService.returnBook`): 404 if not found; 409 if already returned; `markReturned()`; if `lateDays > 0` -> `FineClient.createFine` (a 409 "fine already exists" is ignored, so a retry is safe); then `BookClient.returnCopy`.

**Feign clients** (`client/`): `@FeignClient(name = "member-service")`, `"book-service"`, `"fine-service"`. They use the **name in Eureka**, no host or port. `FeignConfig` adds a `RequestInterceptor` that creates a 60-second JWT with `role = SERVICE` for every outgoing call. The called services accept `SERVICE` on exactly the internal endpoints.

**Errors from other services** (`GlobalExceptionHandler`): Feign 404 -> 404 "Member or book not found"; Feign 409 -> 409 "The book is not available"; anything else (service down) -> 503 "Another service is not available, try again".

### 3.4 fine-service (folder `fines-service`)
**Entity `Fine`**: id, loanId (unique), memberId, amount, issuedDate, paid. Database check: `amount > 0`.

| Method | Path | Roles | Success | Errors |
|---|---|---|---|---|
| POST | `/api/fines` | ADMIN, LIBRARIAN, SERVICE | 201 | 400, 403, 409 |
| GET | `/api/fines` | ADMIN, LIBRARIAN | 200 | 403 |
| GET | `/api/fines/{id}` | ADMIN, LIBRARIAN | 200 | 403, 404 |
| GET | `/api/fines/member/{memberId}` | ADMIN, LIBRARIAN, SERVICE, or own id | 200 | 403 |
| PATCH | `/api/fines/{id}/pay` | ADMIN, LIBRARIAN | 200 | 403, 404, 409 |

Key logic (`FineService`): amount = `10 x overdueDays` (`FINE_PER_DAY = 10`); one fine per loan (409); a paid fine cannot be paid again (409).

### 3.5 eureka-service and api-gateway
- `eureka-service`: `@EnableEurekaServer`, dashboard on `http://localhost:8761`.
- `api-gateway`: Spring Cloud Gateway (WebFlux). Routes are in `application.yaml` (table in section 2). It also serves the simple frontend `static/index.html` at `http://localhost:8085/index.html`. The JWT is checked by each service (allowed by the project guidelines: "in the gateway or in each service").

---

## 4. Security

| Topic | How it works |
|---|---|
| Password storage | BCrypt hash (`BCryptPasswordEncoder`). |
| Login | member-service builds a JWT with `NimbusJwtEncoder` (HS256, secret `jwt.secret`). Claims: `sub` = member id, `role`, `exp` = +2 hours. |
| Verification | Every service is an OAuth2 resource server with a `JwtDecoder` built from the same secret; signature and expiry are checked on every request. |
| Roles | The `role` claim becomes the authority `ROLE_<role>` (`JwtGrantedAuthoritiesConverter`, prefix `ROLE_`). Controllers use `@PreAuthorize("hasAnyRole(...)")`. |
| "Own data only" | `@PreAuthorize("... or #memberId.toString() == authentication.name")`: the token subject is the member id. |
| Service-to-service | `FeignConfig` creates a 60-second token with `role = SERVICE`. |
| 401 / 403 | No or bad token -> 401 `{"status":401,"message":"Missing or invalid token","errors":{}}`. Wrong role -> 403 `"You are not allowed to do this"`. |
| Open paths | Only `/api/auth/**` (member-service), Swagger (`/swagger-ui/**`, `/v3/api-docs/**`) and `/error`. Everything else needs a token. |
| CSRF / sessions | Disabled / stateless (token based API). |

---

## 5. Inter-service communication
loan-service -> member-service, book-service, fine-service with OpenFeign and the **Eureka service name**. `@EnableFeignClients` is on `LoanApplication`. See the [class diagram of the layers](diagrams/04_class_layers.png).

---

## 6. Error format (all services)
```json
{ "status": 400, "message": "Validation failed", "errors": { "email": "must be a well-formed email address" } }
```
| Exception | Status | Message |
|---|---|---|
| `MethodArgumentNotValidException` (`@Valid`) | 400 | "Validation failed" + field errors |
| `HttpMessageNotReadableException` | 400 | "Invalid request body" |
| `ResponseStatusException` (business rules) | 404 / 409 / 401 | the reason text |
| `AccessDeniedException` | 403 | "You are not allowed to do this" |
| `DataIntegrityViolationException` | 409 | "Data conflicts with an existing record" |
| `FeignException` (loan-service only) | 404 / 409 / 503 | see 3.3 |

---

## 7. Aspect-Oriented Programming (loan-service)

Dependency: `spring-boot-starter-aop`. Package `com.library.loan.aspect`.

### 7.1 `ExecutionTimeAspect` - `@Around`
```text
@Around("execution(* com.library.loan.service.*.*(..))")
```
**Pointcut explained:** `execution(...)` selects method executions; the first `*` = any return type; `com.library.loan.service.*` = any class in the service package; the second `.*` = any method; `(..)` = any parameters. So it wraps **every method of `LoanService`**. The advice records the start time, calls `joinPoint.proceed()`, and in a `finally` block logs the duration, so the time is logged even when the method throws.

### 7.2 `AuditAspect` - `@AfterReturning` and `@AfterThrowing`
```java
@Pointcut("execution(* com.library.loan.service.LoanService.borrow(..)) || "
        + "execution(* com.library.loan.service.LoanService.returnBook(..))")
public void changes() { }
```
**Pointcut explained:** a named pointcut `changes()` that matches exactly two methods, `borrow` and `returnBook` (`||` = or), the only methods that change data. 
- `@AfterReturning(pointcut = "changes()", returning = "result")` logs `AUDIT user=<token subject> action=<method> result=<LoanResponse>` when the method succeeds.
- `@AfterThrowing(pointcut = "changes()", throwing = "error")` logs a warning `AUDIT user=... action=... failed: <message>` when it throws (for example "Member has unpaid fines").

### 7.3 Output of the aspects
Command (PowerShell):
```
docker compose logs loan-service | Select-String "took|AUDIT"
```
Lines from a real run (shortened):
```
ExecutionTimeAspect : LoanService.borrow(..) took 2065 ms
AuditAspect : AUDIT user=6 action=borrow result=LoanResponse[id=11, memberId=6, bookId=4, ..., status=BORROWED]
AuditAspect : AUDIT user=6 action=borrow failed: 409 CONFLICT "Member already has 3 books"
AuditAspect : AUDIT user=6 action=borrow failed: 409 CONFLICT "Member has unpaid fines"
AuditAspect : AUDIT user=2 action=returnBook failed: 409 CONFLICT "Book has already been returned"
```
`user` is the token subject (the member id of the caller).

---

## 8. Database
- One PostgreSQL container, four databases created by `init-db.sql`: `member_db`, `book_db`, `loan_db`, `fine_db`. User `library`, password `library123`, host port **5433**.
- Tables are created by Hibernate (`ddl-auto: update`): `members`, `books`, `loans`, `fines`.
- Relations between services are **logical** (ids only), because a database foreign key cannot cross databases.
- ERD: ![ERD](diagrams/02_erd.png)

---

## 9. OCL constraints and where each one is enforced

![Class diagram](diagrams/03_class_domain.png)

| # | Context | Constraint | Enforced in |
|---|---|---|---|
| 1 | Member | `inv uniqueEmail` | `@Column(unique = true)` on `Member.email` + check in `MemberService.register` |
| 2 | Member::deactivate() | `pre isActive`, `post inactive` | check in `MemberService.deactivate` |
| 3 | Book | `inv validCopies` (0 <= available <= total) | `@Check` on `Book` + check in `BookService.update` |
| 4 | Book | `inv uniqueIsbn` | `@Column(unique = true)` on `Book.isbn` + check in `BookService.add` |
| 5 | Book::borrowCopy() | `pre copyAvailable`, `post oneLess` | check in `BookService.borrowCopy` |
| 6 | Book::deactivate() | `pre noBorrowedCopies` | check in `BookService.deactivate` |
| 7 | Loan | `inv validDates` (due > borrow) | `@Check` on `Loan` |
| 8 | LoanService::borrow() | `pre activeMember`, `pre maxThreeLoans`, `pre noUnpaidFines` | checks in `LoanService.borrow` |
| 9 | LoanService::returnBook() | `pre notReturned`, `post lateFine` | checks in `LoanService.returnBook` |
| 10 | Fine | `inv positiveAmount` | `@Check` on `Fine` + `@Positive` on `FineRequest.overdueDays` |
| 11 | Fine | `inv oneFinePerLoan` | `@Column(unique = true)` on `Fine.loanId` + check in `FineService.create` |
| 12 | Fine::pay() | `pre notPaid`, `post isPaid` | check in `FineService.pay` |

The full OCL text is in [`OCL.md`](OCL.md). Each constraint is tested by a Postman request (see section 11).

---

## 10. Docker and how to run
- Every service has its own `Dockerfile` (multi-stage: Maven 3.9 + Temurin 17 build, then `eclipse-temurin:17-jre` runtime). `docker-compose.yml` is in the project root.
- Start: `docker compose up --build`. Wait until the four services appear at `http://localhost:8761`, then about 30 seconds more. Stop: `docker compose down` (`-v` also deletes the data).
- Service environment: `DB_HOST=postgres`, `DB_PORT=5432`, `EUREKA_URL=http://eureka:8761/eureka/`. `JWT_SECRET` can be set to replace the default secret.

| What | Link |
|---|---|
| Eureka dashboard | http://localhost:8761 |
| Gateway + simple frontend | http://localhost:8085/index.html |
| Swagger member-service | http://localhost:**8090**/swagger-ui.html |
| Swagger loan-service | http://localhost:8081/swagger-ui.html |
| Swagger book-service | http://localhost:8082/swagger-ui.html |
| Swagger fine-service | http://localhost:8084/swagger-ui.html |

---

## 11. API documentation and tests
- **Swagger UI** (springdoc-openapi 2.8.9) in each business service. Every endpoint has `@Operation` and `@ApiResponse` for its status codes; request DTOs have `@Schema(example = ...)`. Use the *Authorize* button and paste a token from the login response.
- **Postman**: `docs/Library.postman_collection.json` - 85 requests, grouped by service, with tests on every request, saved example responses, and requests for valid data, invalid data (400), no token (401), wrong role (403), not found (404) and broken business rules (409). Steps: [`POSTMAN_GUIDE.md`](POSTMAN_GUIDE.md).

**Test result:** the whole collection was run through the gateway: **188 tests passed, 0 failed**.

---

## 12. Diagrams and the code they describe
| Diagram | File | Matches |
|---|---|---|
| Use case | `diagrams/01_use_case.png` | roles in `@PreAuthorize`, SRS use cases |
| ERD | `diagrams/02_erd.png` | `@Entity` classes and table constraints |
| Class (domain) | `diagrams/03_class_domain.png` | `Member`, `Role`, `Book`, `Loan`, `LoanStatus`, `Fine` |
| Class (layers) | `diagrams/04_class_layers.png` | `LoanController`, `LoanService`, `LoanRepository`, Feign clients, aspects |
| Sequence | `diagrams/05..07_sequence_*.png` | `LoanService.borrow`, `returnBook`, `MemberService.login` |
| Activity | `diagrams/08_activity_borrow.png`, `09_activity_return.png` | the same methods, step by step |
| Architecture | `diagrams/10_architecture.png` | `docker-compose.yml`, gateway routes |

The `.puml` sources are next to the PNG files (PlantUML). Re-create a PNG with `java -jar plantuml.jar -tpng file.puml`.

---

## 13. Known limitations (good to know for the discussion)
1. **No distributed transaction.** In `borrow`, the loan is saved first and the copy is taken afterwards; if book-service fails the loan rolls back (correct). But if book-service succeeds and the loan transaction then fails to commit, a copy stays taken. A saga/compensation would solve it; for this project it is accepted.
2. **Fines are not checked against the loan or the member.** `FineService.create` trusts `loanId` and `memberId`; only staff or loan-service (role SERVICE) can call it.
3. **Shared JWT secret.** All services use the same HS256 secret (default value in `application.yaml`, replaceable by `JWT_SECRET`). In production it should come from a secret store, and the database password should not be in the YAML file.
4. **`ddl-auto: update`** is convenient for a course project; a real system would use migrations (Flyway).
5. **Swagger responses** show status codes, but only the request bodies have examples. The Postman collection contains response examples for every endpoint.
6. The gateway does not validate tokens itself; every service does. This is allowed by the guidelines.

---

## 14. Team contribution
| # | Member | Part | What it covers |
|:-:|---|---|---|
| 1 | | API Gateway and Eureka | `api-gateway`, `eureka-service`, `docker-compose.yml`, Dockerfiles |
| 2 | | Members and security | `member-service`: register, login, JWT, roles |
| 3 | | Books | `book-service`: copies and book rules |
| 4 | | Loans | `loan-service`: borrow, return, OpenFeign |
| 5 | | Fines and AOP | `fines-service`, the two aspects |
| 6 | | Frontend and API testing | `index.html`, Postman collection, Swagger |
| 7 | | Requirements and design | SRS, diagrams, OCL, final report |
