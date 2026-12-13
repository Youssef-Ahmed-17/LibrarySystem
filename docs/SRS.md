# Software Requirements Specification (SRS)
**Project:** Library System (Spring Boot microservices) | **Course:** Software Engineering-2 | **Template:** IEEE 830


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

## 1. Introduction

### 1.1 Purpose
This document describes what the Library System must do. It is written for the team, the instructor and anyone who tests the system.

### 1.2 Scope
The Library System manages the daily work of a library: registering members, keeping the catalogue of books and their copies, lending and returning books, and charging fines for late returns. The backend is built from four business microservices behind one API Gateway. A simple web page (`index.html`, served by the gateway) and Postman call the system through the gateway only.

### 1.3 Definitions
| Term | Meaning |
|---|---|
| Member | A person who borrows books (role `MEMBER`). |
| Librarian | A staff user who manages books, loans and fines (role `LIBRARIAN`). |
| Admin | A staff user with all rights, including deactivating members (role `ADMIN`). |
| Service | An internal caller: loan-service talking to other services (role `SERVICE`, not a person). |
| Loan | A record that one member borrowed one book. Due 14 days after the borrow date. |
| Fine | Money owed for a late return: 10 per late day. |
| JWT | JSON Web Token, sent as `Authorization: Bearer <token>`. |
| Eureka | The service registry. Services find each other by name. |
| Gateway | Spring Cloud Gateway, the single entry point (port 8085). |

---

## 2. Users and roles

| Role | Who | What the role can do |
|---|---|---|
| Guest (no token) | Visitor | Register, log in. |
| `MEMBER` | Library member | See and edit own profile, browse books, borrow a book for himself, see own loans and own fines. |
| `LIBRARIAN` | Staff | Browse books, borrow for any member, add/update/deactivate books, list/view/update members, return books, see all loans, create/see/pay fines. |
| `ADMIN` | Staff | Everything the librarian can do, plus deactivate members. |
| `SERVICE` | loan-service | Internal calls only: take/put back a copy of a book, read a member, read/create fines. Never given to a person. |

### Permission matrix (checked with `@PreAuthorize` in every service)
| Endpoint | Guest | MEMBER | LIBRARIAN | ADMIN |
|---|:-:|:-:|:-:|:-:|
| `POST /api/auth/register`, `POST /api/auth/login` | yes | yes | yes | yes |
| `GET /api/members` | - | - | yes | yes |
| `GET/PUT /api/members/me` | - | yes | - | - |
| `GET /api/members/{id}`, `PUT /api/members/{id}` | - | - | yes | yes |
| `DELETE /api/members/{id}` (deactivate) | - | - | - | yes |
| `GET /api/books`, `GET /api/books/{id}` | - | yes | yes | yes |
| `POST/PUT/DELETE /api/books...` | - | - | yes | yes |
| `POST /api/loans` (borrow) | - | own id only | any member | any member |
| `GET /api/loans/member/{id}` | - | own id only | yes | yes |
| `GET /api/loans`, `/api/loans/{id}`, `/api/loans/book/{id}` | - | - | yes | yes |
| `PATCH /api/loans/{id}/return` | - | - | yes | yes |
| `POST /api/fines` | - | - | yes | yes |
| `GET /api/fines`, `/api/fines/{id}` | - | - | yes | yes |
| `GET /api/fines/member/{id}` | - | own id only | yes | yes |
| `PATCH /api/fines/{id}/pay` | - | - | yes | yes |

---

## 3. Functional requirements

### 3.1 Member module (member-service)
- **FR-01** A guest can register with first name, last name, e-mail, 11-digit phone, optional address and a password of at least 8 characters. The new account gets the role `MEMBER`.
- **FR-02** The e-mail of a member must be unique. Registering with an existing e-mail is refused (409).
- **FR-03** A user can log in with e-mail and password and receives a JWT (valid for 2 hours) with the member id and role.
- **FR-04** An inactive member, or a wrong e-mail/password, cannot log in (401).
- **FR-05** A member can view and update his own profile.
- **FR-06** Admin and librarian can list members, view one member and update a member's profile.
- **FR-07** Only an admin can deactivate a member. A member that is already inactive cannot be deactivated again (409). Members are never physically deleted.
- **FR-08** On the first start the system creates one admin and one librarian account.

### 3.2 Book module (book-service)
- **FR-09** Admin and librarian can add a book (title, author, ISBN, category, total copies >= 1, published year >= 1000). All copies are available at first.
- **FR-10** The ISBN of a book must be unique (409).
- **FR-11** Every logged-in user can list the active books and view one book.
- **FR-12** Admin and librarian can update a book. The total number of copies cannot become lower than the number of copies that are currently borrowed (409).
- **FR-13** Admin and librarian can deactivate a book only when no copy is borrowed (409).
- **FR-14** Taking a copy is possible only if the book is active and has an available copy; putting a copy back is possible only if some copy is borrowed (409). These two operations are internal (role `SERVICE`).

### 3.3 Loan module (loan-service)
- **FR-15** A member can borrow a book for himself; admin and librarian can borrow for any member. The loan is due 14 days after the borrow date.
- **FR-16** *Business rule:* a member that is not active cannot borrow (409).
- **FR-17** *Business rule:* a member can have at most 3 active (not yet returned) loans (409).
- **FR-18** *Business rule:* a member with an unpaid fine cannot borrow (409).
- **FR-19** *Business rule:* borrowing takes one copy from the book. If the book is missing or has no copy, the loan is not created (404/409).
- **FR-20** Admin and librarian can return a book. A loan can be returned only once (409). Returning puts the copy back.
- **FR-21** *Business rule:* if the book is returned after its due date, a fine of 10 per late day is created automatically.
- **FR-22** The status of a loan is `BORROWED`, `OVERDUE` (not returned and past the due date) or `RETURNED`.
- **FR-23** Staff can list all loans, see one loan and see the loans of a book. A member can see only his own loans.

### 3.4 Fine module (fine-service)
- **FR-24** A fine belongs to one loan; a loan can have only one fine (409). The amount is 10 x number of late days, and is always greater than zero.
- **FR-25** Admin and librarian can create, list and view fines. A member can see only his own fines.
- **FR-26** Admin and librarian can mark a fine as paid. A fine that is already paid cannot be paid again (409).

### 3.5 Cross-cutting
- **FR-27** Every endpoint is reachable through the API Gateway and checks the role of the caller (401 without a valid token, 403 for the wrong role).
- **FR-28** Every service returns errors in the same JSON format: `{"status": 400, "message": "Validation failed", "errors": {...}}`.
- **FR-29** Every service registers in Eureka, and loan-service calls the other services by their Eureka name.
- **FR-30** The system records an audit line for every borrow/return (who, what, result) and the execution time of every loan-service method (see AOP aspects).

---

## 4. Non-functional requirements

| ID | Category | Requirement | How it is met / checked |
|---|---|---|---|
| NFR-01 | Security | Passwords are stored hashed with BCrypt. | `BCryptPasswordEncoder` in `MemberService` and `DataSeeder`. |
| NFR-02 | Security | A user token expires after 2 hours; a service-to-service token after 60 seconds. | `MemberService.login`, `FeignConfig`. |
| NFR-03 | Security | Tokens are signed (HS256) and verified in every service; the password is never returned in any response. | `SecurityConfig` in each service; DTOs do not contain the password. |
| NFR-04 | Performance | Login responds in less than 3 seconds. | Postman test in "1. Login admin". |
| NFR-05 | Consistency | All services return the same error format for 400, 401, 403, 404, 409. | `GlobalExceptionHandler` in each service. |
| NFR-06 | Data integrity | Rules are also enforced by the database (unique e-mail, unique ISBN, unique fine per loan, CHECK constraints). | Entities (`@Column(unique)`, `@Check`). |
| NFR-07 | Concurrency | Two users cannot take the last copy of a book at the same time. | `@Version` on `Book` (optimistic locking). |
| NFR-08 | Maintainability | Each service is a separate Spring Boot project with its own database; layers Controller -> Service -> Repository; DTOs are used instead of entities. | Project structure. |
| NFR-09 | Portability | The whole system starts with one command: `docker compose up --build`. | `docker-compose.yml`, one `Dockerfile` per service. |
| NFR-10 | Documentation | Swagger UI for every business service; a Postman collection for all endpoints. | springdoc-openapi, `docs/Library.postman_collection.json`. |
| NFR-11 | Availability | A temporary failure of another service gives a clear 503 message, not a crash. | `GlobalExceptionHandler` of loan-service (`FeignException`). |

---

## 5. Use cases

### Use case diagram
![Use case diagram](diagrams/01_use_case.png)

### UC-01 Register
- **Actor:** Guest.
- **Precondition:** The e-mail is not used by another member.
- **Main flow:** 1. The guest sends first name, last name, e-mail, phone, address, password. 2. The system validates the data. 3. The system checks the e-mail is new. 4. The system stores the member with a BCrypt hash and role MEMBER. 5. The system returns 201 with the member (no password).
- **Alternative flows:** 2a. Data not valid -> 400 with the list of fields. 3a. E-mail exists -> 409 "Email already exists".

### UC-02 Login
- **Actor:** Guest / any user.
- **Precondition:** The account exists and is active.
- **Main flow:** 1. The user sends e-mail and password. 2. The system finds the member and checks the BCrypt hash. 3. The system creates a JWT (subject = member id, claim `role`, 2 hours). 4. The system returns 200 `{token, memberId, role}`.
- **Alternative flows:** 2a. Wrong e-mail or password, or inactive member -> 401 "Wrong email or password". 1a. Invalid data -> 400.

### UC-05 Borrow a book
- **Actor:** Member (for himself) or Librarian/Admin (for any member).
- **Preconditions:** The user is logged in. The book exists and has an available copy.
- **Main flow:** 1. The actor sends `memberId` and `bookId`. 2. The system checks the role (a member only for his own id). 3. loan-service asks member-service: the member is active. 4. loan-service counts the member's active loans: fewer than 3. 5. loan-service asks fine-service: no unpaid fine. 6. The system saves the loan (due date = today + 14). 7. loan-service asks book-service to take one copy. 8. The system returns 201 with the loan (status BORROWED). 9. The audit aspect logs the action.
- **Alternative flows:** 2a. A member borrows for someone else -> 403. 3a. Member inactive -> 409. 4a. Three loans already -> 409. 5a. Unpaid fine -> 409. 7a. The book does not exist -> 404; no copy available -> 409; in both cases the loan is rolled back. 1a. Invalid data -> 400. Any step: another service is down -> 503.

### UC-10 Return a book
- **Actor:** Librarian / Admin.
- **Preconditions:** The loan exists and is not returned.
- **Main flow:** 1. The actor sends the loan id. 2. The system sets the return date to today. 3. If the return is after the due date, loan-service asks fine-service to create a fine (10 x late days). 4. loan-service asks book-service to put the copy back. 5. The system returns 200 with status RETURNED.
- **Alternative flows:** 1a. Loan not found -> 404. 1b. Already returned -> 409. 3a. The loan already has a fine -> the 409 is ignored and the return continues.

### UC-13 Pay a fine
- **Actor:** Librarian / Admin.
- **Precondition:** The fine exists and is unpaid.
- **Main flow:** 1. The actor sends the fine id. 2. The system marks it as paid. 3. The system returns 200 with `paid = true`.
- **Alternative flows:** 1a. Fine not found -> 404. 2a. Already paid -> 409 "Fine is already paid".

### UC-08 Add a book
- **Actor:** Librarian / Admin.
- **Main flow:** 1. The actor sends title, author, ISBN, category, total copies, year. 2. The system validates the data and checks the ISBN is new. 3. The system stores the book with all copies available. 4. The system returns 201.
- **Alternative flows:** 1a. Invalid data -> 400. 2a. ISBN exists -> 409. Wrong role -> 403.

---

## 6. Related documents
- Diagrams: `docs/diagrams/` (use case, ERD, class, sequence, activity, architecture).
- OCL constraints and where they are enforced: `docs/OCL.md` and section 9 of `docs/CODE_DOCUMENTATION.md`.
- API tests: `docs/Library.postman_collection.json` and `docs/POSTMAN_GUIDE.md`.
