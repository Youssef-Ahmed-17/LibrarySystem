# Library System

Spring Boot 3.5 / Spring Cloud 2025.0 / Java 17 / PostgreSQL

## Run
1. Start Docker Desktop.
2. In this folder: `docker compose up --build` (the first time takes several minutes).
3. Wait until the 5 services appear in http://localhost:8761, then about 30 seconds more.

Stop: `docker compose down` (add `-v` to also delete the data).

## Ports and links
| Service | Port | Swagger |
|---|---|---|
| Eureka | 8761 | dashboard: http://localhost:8761 |
| API Gateway | 8085 | simple frontend: http://localhost:8085/index.html |
| member-service | 8090 (container 8080) | http://localhost:8090/swagger-ui.html |
| loan-service | 8081 | http://localhost:8081/swagger-ui.html |
| book-service | 8082 | http://localhost:8082/swagger-ui.html |
| fine-service | 8084 | http://localhost:8084/swagger-ui.html |
| PostgreSQL | 5433 | user `library`, password `library123` |

## Users
- admin@library.com / admin12345
- librarian@library.com / librarian123
- members register themselves

## Test (Postman)
Import `docs/Library.postman_collection.json` (Import button, not by opening the file) and run the whole collection with the Collection Runner.
Tokens and ids are saved automatically by the tests. Steps: `docs/POSTMAN_GUIDE.md`.

## Demo a late return (fine)
Borrow a book, then move its dates to the past (change the id), then return it:

    docker compose exec postgres psql -U library -d loan_db -c "update loans set borrow_date = current_date - 20, due_date = current_date - 6 where id = 1"

## Business rules
Max 3 active loans, no borrowing with unpaid fines, only available copies, 14 days per loan,
10 per late day, no double return or double payment.

## AOP (loan-service)
- `ExecutionTimeAspect` (@Around): `execution(* com.library.loan.service.*.*(..))` = all service methods.
- `AuditAspect` (@AfterReturning, @AfterThrowing): only `borrow` and `returnBook`.

See the output with `docker compose logs -f loan-service`.

## Documentation (`docs/`)
- `SRS.md` - requirements, roles, use cases
- `diagrams/` - use case, ERD, class, sequence, activity, architecture (PNG + PlantUML source)
- `OCL.md` - OCL constraints; `CODE_DOCUMENTATION.md` section 9 says where each one is enforced
- `CODE_DOCUMENTATION.md` - architecture, endpoints, security, AOP, Docker
- `Library.postman_collection.json` + `POSTMAN_GUIDE.md`
