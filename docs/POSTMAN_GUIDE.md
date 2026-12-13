# Postman guide

## 1. Start the system
```
cd LibrarySystem
docker compose up --build
```
Open http://localhost:8761 and wait until **MEMBER-SERVICE, BOOK-SERVICE, LOAN-SERVICE, FINE-SERVICE and API-GATEWAY** are listed, then wait about 30 more seconds. Open http://localhost:8085/index.html to check that the gateway answers.

## 2. Import the collection
You saw the message *"Upgrade files - Postman no longer supports JSON for collections in Local Mode"* because the JSON file was opened as a file inside the workspace. Use one of these two ways:

**A. Import (recommended)**
1. In Postman press **Import** (or `Ctrl+O`).
2. Choose `docs/Library.postman_collection.json`.
3. The collection **Library System** appears in the *Collections* list.

**B. Upgrade in place**
Click **Upgrade to v3** in the banner. Postman converts the file to its new YAML format. Keep a copy of the original JSON first, because the project needs the exported **JSON** in `docs/`.

> For the submission, keep `docs/Library.postman_collection.json` as it is. If you change the collection in Postman, export it again: collection `...` menu -> **Export** -> **Collection v2.1**.

## 3. Check the variables
Open the collection -> **Variables**. Only `baseUrl` must have a value: `http://localhost:8085` (the gateway). The other variables are filled by the tests while you run it.

## 4. Run everything
1. Click the collection **Library System** -> **Run** (Collection Runner).
2. Keep all requests selected, keep the order, click **Run Library System**.
3. All tests should be green. The order matters: 1. member-service (logins first), 2. book-service, 3. loan-service, 4. fine-service, 5. business-rules (end-to-end).

You can run it again and again: e-mails and ISBNs are generated on each run.

## 5. Run one request by hand
1. Send `member-service` -> **1. Login admin**. The *Test Results* tab shows the token was saved.
2. Send **2. Login librarian**, then **6. Login member** (after **3. Register member**).
3. Every other request already has its token in the *Authorization* tab (`{{adminToken}}`, `{{librarianToken}}` or `{{memberToken}}`).

## 6. What each kind of request proves (for the discussion)
| Request name contains | Expected | Proves |
|---|---|---|
| (valid) | 200 / 201 / 204 | the feature works |
| invalid data | 400 + `errors` | `@Valid` and the common error format |
| no token / invalid token | 401 | Spring Security + JWT |
| forbidden | 403 | the right role on the endpoint |
| not found | 404 | error handling |
| conflict | 409 | business rule / OCL constraint |

## 7. Late return and fine (manual demo)
The late fine needs an old loan. Borrow a book (loan-service -> "1. Borrow a book"), then:
```
docker compose exec postgres psql -U library -d loan_db -c "update loans set borrow_date = current_date - 20, due_date = current_date - 6 where id = 1"
```
(use the real loan id), then send "14. Return a book". Check `fine-service` -> "5. List fines": a fine of 60 exists. Then "E12" shows that the member cannot borrow until the fine is paid.

## 8. Problems
| Symptom | Reason / fix |
|---|---|
| *Could not get any response* | The gateway is not running. Check `docker compose ps` and port 8085. Use `http://`, not `https://`. |
| 503 / 404 with a gateway error page right after start | A service is not registered in Eureka yet. Wait and retry. |
| 401 on many requests | The login requests did not run first (tokens are empty), or the token expired (2 hours). Run the logins again. |
| 409 on "Register" | Not possible with the collection (new e-mail each run), but possible if you type a fixed e-mail yourself. |
| Collection Runner shows a failed test in "Login" about time | The first login after start can be slow; run again. |
