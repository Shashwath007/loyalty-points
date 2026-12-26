# Loyalty Points

A small web app in which a shop gives its customers points for their orders and lets them spend these points later. It has a Spring Boot REST API, a React page and a history of every change.

![Customer list with name, email, tier and balance of four customers](docs/images/customer-list.png)

![Customer page with the balance, the form to earn or redeem points, and the points history](docs/images/customer-page.png)

## Features

- **Customers:** add a customer, see all customers, and open the page of one customer. Each email address can be used only once.
- **Earn and redeem points:** 1 to 1,000,000 points at a time, each time with a description.
- **No negative balance:** a customer cannot spend more points than they have, even if many requests arrive at the same moment.
- **Tiers:** Silver from 0, Gold from 1,000 and Platinum from 5,000 lifetime points. Lifetime points are all points ever earned, so redeeming never lowers the tier.
- **Paged history:** newest entry first, 10 entries per page.
- **Clear error messages:** the form shows which field is wrong and why, or how many points are available.

## Tech stack

| Part | Technology |
| --- | --- |
| Backend | Java 21, Spring Boot 3.5.16 (Web, Validation, Data JPA), Hibernate 6.6.53 |
| Database | H2 2.3.232 in memory by default, MySQL 8.4 with a Spring profile |
| API documentation | springdoc-openapi 2.10.3 with Swagger UI |
| Backend tests | JUnit 5.12.2, Mockito 5.17.0, AssertJ 3.27.7 |
| Frontend | React 19.3.1, Vite 8.4.6, plain JavaScript and CSS, Oxlint 1.99.0 |
| Build | Maven 3.9.11 through Maven Wrapper 3.3.4, Node 24 with npm |

## How it works

```text
React page (localhost:5173)
        |
        |  JSON over HTTP
        v
Controller    checks the input and chooses the status code
        |
        v
Service       holds the business rules, one transaction per change
        |
        v
Repository    reads, writes and locks rows with Spring Data JPA
        |
        v
Database      H2 or MySQL
```

- **Ledger plus stored balance:** every change adds a row to a ledger, and the app never updates or deletes these rows. The current balance is also stored with the customer, in the same transaction, so reading it does not need a sum over the whole history.
- **Row lock:** earning and redeeming first lock the row of the customer (`SELECT ... FOR UPDATE`). Two requests for the same customer run one after the other, and a request that waits longer than 3 seconds gets a 409.
- **Calculated tier:** the tier is not stored. It is calculated from the lifetime points, so the two can never disagree.
- **One error format:** one class turns every error into the same JSON, with a message and a list of wrong fields. The React page can show any error in the same way.

## Proof under concurrent requests

The test [`PointsConcurrencyTest`](src/test/java/com/shashwath/loyalty/service/PointsConcurrencyTest.java) lets 20 threads redeem or earn at the same moment. To show that the lock matters, I removed it for one run:

| Test | What was checked | With the lock | Without the lock |
| --- | --- | --- | --- |
| 20 redeems of 10, balance 100 | successful redeems | 10 | 20 |
| | refused redeems | 10 | 0 |
| | saved balance | 0 | 70 |
| | ledger total | 0 | -100 |
| 20 earns of 5, balance 0 | saved balance | 100 | 10 |

The numbers without the lock depend on timing, so another run can give different ones.

## Run it on H2

You need Git, a JDK 21 and Node 24. Maven does not have to be installed, because the Maven Wrapper downloads it. The ports 8080 and 5173 must be free.

H2 keeps everything in memory, so **all data is lost when the app stops**.

### Windows PowerShell

Start the backend:

```powershell
git clone https://github.com/Shashwath007/loyalty-points.git
cd loyalty-points
.\mvnw.cmd spring-boot:run
```

Start the frontend in a second window, from the folder `loyalty-points`:

```powershell
cd frontend
npm.cmd ci
npm.cmd run dev
```

`npm.cmd` also works if PowerShell does not allow scripts.

### macOS and Linux

Start the backend:

```bash
git clone https://github.com/Shashwath007/loyalty-points.git
cd loyalty-points
./mvnw spring-boot:run
```

Start the frontend in a second window, from the folder `loyalty-points`:

```bash
cd frontend
npm ci
npm run dev
```

### Addresses

- App: <http://localhost:5173>
- Swagger page: <http://localhost:8080/swagger-ui.html>

Press Ctrl+C in each window to stop.

## Run it on MySQL

On MySQL, the data stays after a restart. You need a MySQL 8.4 server on your computer, on port 3306.

1. Connect as an administrator, for example with `mysql -u root -p`, and run this SQL. Choose your own password.

   ```sql
   CREATE DATABASE loyalty_points CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_as_cs;

   CREATE USER 'loyalty_app'@'localhost' IDENTIFIED BY 'replace-this-with-your-own-password';

   GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, INDEX, REFERENCES
     ON `loyalty\_points`.* TO 'loyalty_app'@'localhost';
   ```

   The user has no rights outside this database. The app creates the tables itself, so it also needs `CREATE`, `ALTER`, `INDEX` and `REFERENCES`.

2. In the folder `loyalty-points`, copy `.env.example` to `.env` and write the same password into `.env`. Git ignores `.env`, so the password stays on your computer.

   Windows PowerShell:

   ```powershell
   Copy-Item .env.example .env
   ```

   macOS and Linux:

   ```bash
   cp .env.example .env
   ```

3. Build the app and start it with the profile `mysql`.

   Windows PowerShell:

   ```powershell
   .\mvnw.cmd package
   java -jar target\loyalty-points-0.0.1-SNAPSHOT.jar --spring.profiles.active=mysql
   ```

   macOS and Linux:

   ```bash
   ./mvnw package
   java -jar target/loyalty-points-0.0.1-SNAPSHOT.jar --spring.profiles.active=mysql
   ```

The frontend starts in the same way as with H2.

## Run the tests

There are 85 backend tests. They use H2, so no database has to be installed. Run this in the folder `loyalty-points`.

Windows PowerShell:

```powershell
.\mvnw.cmd test
```

macOS and Linux:

```bash
./mvnw test
```

## API

| Method | Address | Purpose | Status codes |
| --- | --- | --- | --- |
| GET | `/api/health` | Check that the app is running | 200 |
| POST | `/api/customers` | Add a customer | 201, 400, 409 |
| GET | `/api/customers` | List all customers | 200 |
| GET | `/api/customers/{id}` | Get one customer | 200, 400, 404 |
| GET | `/api/customers/{customerId}/points/balance` | Get the balance | 200, 400, 404 |
| GET | `/api/customers/{customerId}/points/transactions` | Get one page of the history, with `page` and `size` | 200, 400, 404 |
| POST | `/api/customers/{customerId}/points/earn` | Add points | 201, 400, 404, 409 |
| POST | `/api/customers/{customerId}/points/redeem` | Spend points | 201, 400, 404, 409 |

400 means that the input is not valid, and 404 that the customer does not exist. 409 means that the email address is already used, that there are not enough points, or that another request holds the lock for too long. An unexpected problem gives a 500 in the same error format.

Example: `POST /api/customers/1/points/redeem`

```json
{
  "points": 50,
  "description": "Tea voucher"
}
```

Answer with status 201:

```json
{
  "transaction": {
    "id": 20,
    "type": "REDEEM",
    "points": 50,
    "description": "Tea voucher",
    "createdAt": "2026-12-26T17:44:39.073930Z"
  },
  "balance": 1300,
  "tier": "GOLD"
}
```

Answer with status 409, when the same customer tries to spend 5000 points:

```json
{
  "timestamp": "2026-12-26T17:44:39.158159700Z",
  "status": 409,
  "error": "Conflict",
  "message": "Not enough points: 5000 requested, 1300 available",
  "path": "/api/customers/1/points/redeem",
  "fieldErrors": []
}
```

To try the requests in the browser, start the backend and open the [Swagger page](http://localhost:8080/swagger-ui.html).

## Project structure

The Java packages are in `src/main/java/com/shashwath/loyalty`.

| Folder | Content |
| --- | --- |
| `controller` | The REST endpoints |
| `service` | The business rules and transactions |
| `repository` | The database access, including the row lock |
| `entity` | The customer, the ledger entry and the tiers |
| `dto`, `mapper` | The JSON of requests and answers, and the conversion from and to entities |
| `exception` | The error classes and the one place that turns them into JSON |
| `config` | CORS and the API documentation |
| `src/main/resources` | The settings for H2 and MySQL |
| `src/test/java` | The backend tests |
| `frontend/src` | The React page and its styles |
| `docs/images` | The pictures in this file |

## Known limits and next steps

- **No login:** everybody who can reach the API can change points.
- **No idempotency key:** if an answer gets lost and the client sends the request again, the points are booked twice.
- **No migration tool:** Hibernate creates and extends the tables. A production app should use a tool such as Flyway.
- **Automatic tests only on H2:** MySQL was only tested by hand.
- **No automatic frontend tests:** the page was checked in a browser with temporary scripts, which are not part of this repository.
- **Customer list without paging:** it always loads all customers.

## How it was built

I built this project step by step with Claude Code, an AI coding assistant. Each step has a Git tag, from `step-01` on, and a note in [LEARNING_LOG.md](LEARNING_LOG.md) about what was built, why, and how it was checked.
