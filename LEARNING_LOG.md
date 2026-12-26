# Learning Log: Loyalty Points

A short note for each step: what was built, and why.

## Step 01: Maven project skeleton

**What was built**

- `pom.xml`: describes the project and the libraries it needs. It is like `pyproject.toml` in Python.
- Maven Wrapper (`mvnw`, `mvnw.cmd`, `.mvn/wrapper/maven-wrapper.properties`): small scripts that download and run Maven 3.9.11.
- `.gitignore`: keeps build output, secrets, local databases and editor settings out of Git.
- `.gitattributes`: keeps line endings correct on Windows, Mac and Linux.

**Why**

- The Spring Boot parent (3.5.16) picks library versions that work together, so we do not choose each one by hand.
- The wrapper means nobody has to install Maven, and everyone builds with the same version.
- We add only what we need now. The Spring Boot plugin waits for Step 02, because it needs a main class.

**How it was checked**

- `.\mvnw.cmd --version` shows Maven 3.9.11 and Java 21.
- `.\mvnw.cmd clean verify` ends in BUILD SUCCESS. "No tests to run" and the empty JAR warning are normal, because there is no Java code yet.
- `.\mvnw.cmd dependency:tree` shows Spring Boot 3.5.16.

## Step 02: Runnable app with a health endpoint

**What was built**

- `LoyaltyPointsApplication`: the main class that starts the app and its built-in Tomcat web server.
- `HealthController` and `HealthResponse`: `GET /api/health` returns `{"status":"UP","application":"loyalty-points"}`.
- `application.properties`: the app's name and port (8080).
- `spring-boot-maven-plugin` in `pom.xml`: packs our code, the libraries and Tomcat into one runnable jar.
- Two tests: one checks that the whole app starts, the other checks the endpoint's response.

**Why**

- A tiny endpoint proves that everything works together before we add real features.
- The controller handles the web request and the record holds the data. Keeping them apart makes each one easy to change.
- Spring Boot Actuator has a ready-made health check. We wrote our own to learn how a controller works.

**How it was checked**

- `.\mvnw.cmd clean verify` ran 2 tests with no failures and ended in BUILD SUCCESS.
- The packaged jar was started with `java -jar`, and `curl.exe -i http://localhost:8080/api/health` returned 200 with the expected JSON.
- The app was then stopped, and port 8080 was free again.

## Step 03: Customer entity and repository with H2

**What was built**

- `Customer`: a class that matches one row in the `customers` table (id, name, email, created time).
- `CustomerRepository`: an interface for saving and finding customers. Spring writes the code behind it.
- H2: a small database that runs in memory inside the app.
- Three tests that use a real H2 database.

**Why**

- JPA lets us work with Java objects while Hibernate writes the SQL, like SQLAlchemy or the Django ORM.
- H2 needs no installation, so we can learn the basics first. Its data is lost when the app stops. MySQL comes later.
- The database itself enforces unique emails, because two requests could arrive at the same moment.
- The SQL is shown in the logs so we can learn from it.

**How it was checked**

- `.\mvnw.cmd clean verify` ran 5 tests with no failures and ended in BUILD SUCCESS.
- The packaged app started, and its log showed the `customers` table being created with the `uk_customers_email` constraint.
- `GET /api/health` still returned 200. The app was then stopped, and port 8080 was free again.

## Step 04: Create customer endpoint

**What was built**

- `POST /api/customers`: creates a customer and returns 201 with a `Location` header.
- `CreateCustomerRequest` and `CustomerResponse`: the JSON that comes in and goes out.
- `CustomerController` handles HTTP, `CustomerService` holds the rules, and `CustomerMapper` converts between the API records and the entity.
- `DuplicateEmailException`: returns 409 when the email is already in use.
- Six tests: two for the service and four for the controller.

**Why**

- Each class has one job, so it is easier to read, test and change.
- Bad input is stopped with a 400 before it reaches the service.
- Emails are stripped and lowercased, so `Asha@Example.com` and `asha@example.com` count as the same person.
- The service checks for duplicates to give a clear error. The unique constraint in the database is the real safety net when two requests arrive together.

**How it was checked**

- `.\mvnw.cmd clean verify` ran 11 tests with no failures and ended in BUILD SUCCESS.
- Real calls with `curl.exe` returned 201 for a new customer, 409 for the same email in capital letters, and 400 for a blank name with a bad email.
- The SQL log showed exactly one insert.

## Step 05: List and get customers

**What was built**

- `GET /api/customers`: returns all customers, sorted by id. With no customers it returns an empty list.
- `GET /api/customers/{id}`: returns one customer, or 404 if the id does not exist.
- `CustomerNotFoundException`: returns the 404.
- `createdAt` is now cut to microseconds before saving.
- Seven new tests: three for the service and four for the controller.

**Why**

- The `Location` header from Step 04 now points to an address that works.
- The list is sorted, because a database may return rows in any order.
- Reading methods use `@Transactional(readOnly = true)`, which does less work and protects against accidental changes.
- Java's clock can be more precise than the database column. Without the cut, a customer could show a slightly different time when read back.

**How it was checked**

- `.\mvnw.cmd clean verify` ran 18 tests with no failures and ended in BUILD SUCCESS.
- Seven real calls with `curl.exe` returned the expected answers: an empty list, two new customers, both in the list, one by id, 404 for id 999 and 400 for id "abc".
- `createdAt` was exactly the same when the customer was created and when it was read back.

## Step 06: Global exception handling

**What was built**

- `ApiError`: one JSON shape for every error (timestamp, status, error, message, path, fieldErrors).
- `GlobalExceptionHandler`: one class that turns every exception into an `ApiError`.
- The service now also reports a duplicate email when two requests arrive at the same moment.
- Nine new tests: eight for the handler and one for the service.

**Why**

- With one shape, the frontend needs only one piece of code to show any error.
- The handler extends a Spring class that already knows the right status for Spring's own errors. Without it, a 405 would wrongly become a 500.
- Unexpected errors are logged in full for us, but the client only sees a general message, because the details could help an attacker.
- Responses never repeat a rejected value, because it can be personal data.

**How it was checked**

- `.\mvnw.cmd clean verify` ran 27 tests with no failures and ended in BUILD SUCCESS.
- Eight real calls with `curl.exe` returned the expected statuses (400, 404, 405, 409 and one 201).
- All seven error bodies had the same six fields in the same order.
- The rejected value "not-an-email" did not appear in the app's log.

## Step 07: Points ledger and balance

**What was built**

- `PointTransaction` and `TransactionType`: the ledger. Each entry says how many points a customer earned or redeemed, and why.
- `pointsBalance` on `Customer`: how many points the customer has now. It starts at 0.
- `GET /api/customers/{customerId}/points/balance`: returns the balance, or 404 for an unknown customer.
- Two database rules: a balance can never be negative, and a ledger entry must have more than 0 points.
- Seven new tests.

**Why**

- The ledger is like a bank statement. Entries are only added, never changed, so the history can be trusted.
- We store the balance as well, because reading one number is fast and gives us one row to lock later.
- The database rules are the last safety net if our Java code ever has a bug.
- Hibernate's own log lines for database errors are turned off, because they contain real values such as emails.

**How it was checked**

- `.\mvnw.cmd clean verify` ran 34 tests with no failures and ended in BUILD SUCCESS.
- The startup log showed both tables, both check constraints and the foreign key.
- Real calls with `curl.exe` returned a balance of 0 for a new customer, 404 for id 999 and 400 for id "abc".

## Step 08: Earn points

**What was built**

- `POST /api/customers/{customerId}/points/earn`: adds points, writes one ledger entry and returns the new balance.
- `addPoints` on `Customer`: the only way to increase the balance. It refuses 0 and negative numbers.
- `findByIdForUpdate`: loads a customer and locks the row until the transaction ends.
- Nine new tests, two of them with the real service and a real H2 database.

**Why**

- The balance and the ledger entry are saved in one transaction, so they are saved together or not at all.
- The row lock makes requests for the same customer take turns. Without it, two requests at the same moment could both read 100, both save 150, and lose 50 points.
- A number such as 10.5 is now refused. Before, it would silently have become 10.

**How it was checked**

- `.\mvnw.cmd clean verify` ran 43 tests with no failures and ended in BUILD SUCCESS.
- Real calls with `curl.exe` earned 120 and then 30 points, and the balance was 150. Bad requests returned 400 or 404 and did not change it.
- The SQL log for one earn call showed a select with "for update", one insert and one update.
- Not tested yet: two requests at exactly the same moment.

## Step 09: Redeem points

**What was built**

- `POST /api/customers/{customerId}/points/redeem`: takes points away, writes one ledger entry and returns the new balance.
- `redeemPoints` on `Customer`: the only way to lower the balance. It refuses to spend more than there is.
- `InsufficientPointsException`: becomes a 409 with a message such as "Not enough points: 71 requested, 70 available".
- Eleven new tests.

**Why**

- The balance must never go below zero. Three layers protect it: the row lock, the check in `Customer`, and the check constraint in the database.
- The lock comes before the check. Otherwise two requests could both see 100 points and both spend them. This bug is called "check then act".
- 409 and not 400, because the request itself is fine. It only clashes with the current balance.

**How it was checked**

- `.\mvnw.cmd clean verify` ran 54 tests with no failures and ended in BUILD SUCCESS.
- Real calls with `curl.exe` earned 100 points, redeemed 30 and then 70, and ended at 0. Asking for 71 of 70 points, or 1 of 0, returned 409.
- The SQL log showed that a refused redeem only reads the customer and writes nothing.
- Not tested yet: two requests at exactly the same moment. That is Step 10.

## Step 10: Proof that points stay correct under concurrent requests

**What was built**

- `PointsConcurrencyTest`: 20 threads redeem or earn at the same moment, and one test keeps a row locked for too long.
- A lock timeout: a request waits at most 3 seconds for a locked customer.
- A 409 with "This customer is being updated by another request. Please try again." when that time is up.
- Four new tests.

**Why**

- Tests that make one call after another cannot find these bugs. They only appear when requests overlap.
- Without a time limit of our own, one stuck request could hold up others for longer than we want.
- Trying again after this 409 is safe, because the transaction was undone and nothing was saved.

**What went wrong when the lock was removed**

I temporarily replaced `findByIdForUpdate` with the normal `findById` and ran the test again. Two of the three tests failed:

| Test | What was checked | Expected | Without the lock |
| --- | --- | --- | --- |
| 20 redeems of 10, balance 100 | successful redeems | 10 | 20 |
| | refused redeems | 10 | 0 |
| | saved balance | 0 | 70 |
| | ledger total | 0 | -100 |
| 20 earns of 5, balance 0 | saved balance | 100 | 10 |

- The customer spent 200 points but only had 100, and the balance still showed 70.
- The check constraint did not help, because the saved balance itself never went below zero.
- The numbers depend on timing, so another run without the lock can give different ones.
- The lock timeout test still passed, because the UPDATE also has to wait for a locked row.

**How it was checked**

- With the lock back in place, `PointsConcurrencyTest` passed every time: once before the experiment and three more times after it.
- `.\mvnw.cmd clean verify` ran 58 tests with no failures and ended in BUILD SUCCESS.
- 20 real redeem requests sent at once with `curl.exe` gave exactly 10 times 201 and 10 times 409, and the balance was 0. 20 earn requests at once all returned 201, and the balance was 100.

## Step 11: Reward tiers

**What was built**

- `Tier`: SILVER from 0, GOLD from 1000 and PLATINUM from 5000 lifetime points.
- `lifetimePoints` on `Customer`: all points ever earned. Earning raises it, and redeeming leaves it alone.
- The customer JSON now also contains `balance`, `lifetimePoints` and `tier`. The answer to earn and redeem contains the `tier`.
- A new database rule: lifetime points can never be lower than the balance.
- Eleven new tests.

**Why**

- The tier depends on what was earned, not on what is left, so customers do not lose their tier by using their points.
- The tier is calculated and not stored. A stored tier could disagree with the points, and calculating it costs almost nothing. Upgrades therefore need no extra code.
- The limits are only in `Tier`, so there is one place to change them.

**How it was checked**

- `.\mvnw.cmd clean verify` ran 69 tests with no failures and ended in BUILD SUCCESS.
- The startup log showed the new column and both check constraints.
- Real calls with `curl.exe`: 999 points was SILVER, one more point made it GOLD, redeeming 800 kept it GOLD, and 5000 lifetime points made it PLATINUM.

## Step 12: Transaction history with pagination

**What was built**

- `GET /api/customers/{customerId}/points/transactions`: the ledger entries of one customer, newest first, one page at a time. `page` starts at 0, and `size` is 10 by default and 100 at most.
- `PageResponse<T>`: a generic record with the entries and the page numbers. It can be used for any other list later.
- A database index on `customer_id` and `id`.
- An invalid `page` or `size` now gives the same kind of 400 as an invalid request body.
- Eight new tests. One of them covers the overflow rule from Step 11.

**Why**

- A history only grows. Sending it in pages keeps every answer small and fast.
- The entries are sorted by id, because two entries can have the same time. Without a clear order, an entry could appear on two pages or on none.
- An unknown customer gives a 404. An empty list would wrongly suggest that the customer exists.
- The mapper never touches the lazily loaded customer, so there is no extra query per entry (the N+1 problem).

**How it was checked**

- `.\mvnw.cmd clean verify` ran 77 tests with no failures and ended in BUILD SUCCESS.
- The startup log showed the new index.
- Real calls with `curl.exe`: first, second and default page, a page after the end, invalid values, a second customer and an unknown customer.
- The SQL log showed three queries for a page of four entries: does the customer exist, the entries, and the total.

## Step 12 fix: Page limit and an unneeded join

**What was wrong**

- A huge page number, such as `page=2147483647`, gave a 500 instead of a 400.
- The history queries joined the `customers` table, although every ledger entry already has the `customer_id`.

**How it was found**

- The 500: an extra `curl.exe` call with the largest possible page number. No test covered that case.
- The join: reading the SQL log of a normal call.

**How it was fixed**

- `page` can now be 1000000 at most. The database skips `page` x `size` entries, and Spring cannot skip more than 2,147,483,647. One new test covers the limit.
- `findByCustomerId` now has its own `@Query`, which filters on the `customer_id` column directly.
- `.\mvnw.cmd clean verify` ran 78 tests with no failures. Real calls gave a 400 for the huge page, and the SQL log showed no join.

## Step 13: Swagger and OpenAPI docs

**What was built**

- A Swagger page at `/swagger-ui.html` and the OpenAPI JSON at `/v3/api-docs`, made by the springdoc library.
- A heading for each controller, a summary for each endpoint, and example values for "Try it out".
- `OpenApiConfig`: the title of the API, and our error format as the "default" response of every endpoint.
- Three new tests that compare the documentation with the endpoints we really have.

**Why**

- The page is created from the code, like `/docs` in FastAPI, so it cannot be forgotten when the code changes.
- All errors have the same shape, so they are described in one place and not on every method.
- `POST /api/customers` needed `@ApiResponse`. springdoc does not run our code, so it cannot see the 201 inside the method.

**What went wrong**

- The description of `ApiError` first lacked `"type": "object"`. The code used the converter for OpenAPI 3.0, but springdoc writes 3.1. All tests had passed, and reading the JSON showed it. A test now checks it too.

**How it was checked**

- `.\mvnw.cmd clean verify` ran 81 tests with no failures and ended in BUILD SUCCESS.
- Real calls with `curl.exe`: the Swagger page opened, the JSON listed all 8 endpoints with the right status, and an invalid customer still gave our normal 400.
- In a real browser, I tried the Swagger page: creating a customer and earning 120 points returned 201, and redeeming 500 was refused with a 409.

## Step 14: CORS for the frontend

**What was built**

- `CorsConfig`: pages from `http://localhost:5173` (the future React app) may call `/api/**` from a browser, with GET and POST only.
- The setting `app.cors.allowed-origins` in `application.properties`.
- Four new tests.

**Why**

- React and the API run on different ports, so for a browser they are different origins. Without CORS, the browser would not let React read the answers.
- We name the allowed origin instead of using `*`, so that other websites cannot use the API through a visitor's browser.
- The address is a setting, because the real website will have a different one.
- CORS is a rule that browsers follow, not a login. `curl` is not stopped by it.

**How it was checked**

- `.\mvnw.cmd clean verify` ran 85 tests with no failures and ended in BUILD SUCCESS.
- Real calls with `curl.exe`: the preflight, a valid POST and an invalid POST from the React origin all had the CORS header. An unknown origin got a 403. A call without an origin and the Swagger page still worked.

## Step 15: MySQL profile

**What was built**

- A Spring profile called `mysql`, in `application-mysql.properties`. H2 stays the default and is still used by all tests.
- A database user `loyalty_app` that may only work inside the database `loyalty_points`.
- `.env` holds the username and password and is ignored by Git. `.env.example` shows the names with fake values.

**Why**

- On H2, all data is lost when the app stops. On MySQL, it stays.
- A profile only changes settings. The entities, services and controllers did not change at all, because they talk to JPA and not to a certain database.
- The app does not use root, so a bug in the app cannot damage other databases.

**How to run the app on MySQL**

1. Start MySQL with `E:\dev2\mysql\start-mysql.cmd` and keep that window open.
2. In the project folder, build the app with `.\mvnw.cmd clean verify`.
3. In the same folder, run `java -jar target\loyalty-points-0.0.1-SNAPSHOT.jar --spring.profiles.active=mysql`.

**How it was checked**

- `.\mvnw.cmd clean verify` ran 85 tests with no failures and ended in BUILD SUCCESS.
- On MySQL: 20 redeems at the same moment gave exactly 10 successes and 10 refusals, and a locked customer gave a 409 after 3 seconds.
- MySQL itself refused a negative balance, and stored the time in UTC.
- After a restart, the customer was still there and Hibernate changed no table.
- Without the profile, the app still used H2.
- The password was in no log and in no file that Git would commit.

## Step 16: React frontend skeleton

**What was built**

- A React app in the folder `frontend`, with Vite as its development server and build tool.
- One page with the name of the app and a status: "Checking API...", "API connected" or "API not reachable".

**Why**

- The page proves that a browser can reach the backend, before we build anything larger on top of it.
- `src/api.js` is the only file that knows the address of the backend, so there is one place to change it.
- The port is always 5173, because the backend only allows `http://localhost:5173` (see step 14).

**What each part of package.json is for**

`package.json` describes a JavaScript project, like `pyproject.toml` in Python. It cannot contain comments, so they are here.

- `private`: npm refuses to publish the project by accident.
- `type: module`: our files use `import` and `export`, the modern way to share code between files.
- `engines`: the Node version that the project needs.
- `scripts`: short names for commands. `npm run dev` starts the development server, `npm run build` creates the files for a real web server in `dist/`, `npm run preview` shows that build, and `npm run lint` looks for mistakes, like ruff in Python.
- `dependencies`: what the page itself needs. `react` describes the page, and `react-dom` puts it into the browser.
- `devDependencies`: tools that we only need while we develop. `vite` is the server and build tool, `@vitejs/plugin-react` lets it understand JSX, and `oxlint` is the linter.
- The versions are exact, without `^`, so an update only happens when we decide it.

`package-lock.json` is written by npm. It records the exact version of every package, including the packages that our packages need. It belongs in Git, so that everyone gets the same ones. `node_modules/` holds the downloaded packages, like a virtual environment, and does not belong in Git.

**How to start the backend and the frontend together**

1. In the project folder, build the backend once with `.\mvnw.cmd clean verify`.
2. In the same window, run `java -jar target\loyalty-points-0.0.1-SNAPSHOT.jar`.
3. In a second window, go to the folder `frontend`. The first time, run `npm install`. Then run `npm run dev`.
4. Open `http://localhost:5173`. Stop each program with Ctrl+C in its window.

**How it was checked**

- `npm run lint` gave no warnings, `npm run build` succeeded and `npm audit` found 0 vulnerabilities.
- Microsoft Edge showed "API connected" while the backend was running. This also proves that CORS works in a real browser.
- After the backend was stopped, the page showed "API not reachable" and the hint.

## Step 17: Customer list

**What was built**

- A table of all customers with name, email, tier, balance and the date they joined.
- Clear messages while the list is loading, when it is empty and when something goes wrong, with a "Try again" button for errors.
- One shared helper in `api.js` that sends every request and turns every problem into the same kind of error.

**Why**

- The number of the current attempt lives in `App`, the parent of the header and the list. "Try again" changes it, so both ask the backend again and always agree. React calls this "lifting state up".
- Each table row has the customer id as its key, so React knows which row belongs to which customer.
- The backend sends times in UTC, and the browser shows them in the user's own time zone and format.
- React shows user data as plain text, so HTML in a name is never run.

**How it was checked**

- `npm run lint` gave no warnings and `npm run build` succeeded.
- In Microsoft Edge: the empty list, three customers with different tiers, and a name with `<b>` in it, which appeared as plain text. The browser console showed no errors.
- At 375 pixels wide, only the table area scrolled sideways, not the page.
- With the backend stopped, the page showed the error. After a restart, "Try again" updated the header and the list.

## Step 18: Customer detail page

**What was built**

- A page for one customer with the balance, tier, lifetime points, email and the date they joined.
- The names in the list are links to this page.
- Two custom hooks: `useHashRoute` reads the current page from the address, and `useApiData` holds the loading code that both pages share.

**Why**

- The page is part of the address, for example `#/customers/1`. So the Back button, reloading and sharing a link all work.
- Two pages do not need a router library. A few lines are enough.
- When somebody clicks quickly, an old answer can arrive last. `useApiData` cancels old requests, so the page never shows the wrong customer.
- "Try again" only appears when it can help. For a 400 or 404, the same question gives the same answer.
- After a move to another page, the keyboard focus goes to the new heading. Without this, a screen reader user would not notice the change.

**How it was checked**

- `npm run lint` gave no warnings and `npm run build` succeeded.
- In Microsoft Edge: opening a customer, Back, Forward, reload, an unknown id, an id that is not a number and an unknown address.
- A name of 100 letters did not make the page scroll sideways at 375 pixels wide.
- With a late answer for customer 1, the page showed customer 2 and stayed there.
- With the backend stopped, the page showed the error. After a restart, "Try again" updated the header and the page.

## Step 19: Forms and error messages

**What was built**

- A form on the detail page to earn or redeem points, and a form on the list page to add a customer.
- A custom hook, `useApiForm`, that holds what both forms share: sending, errors and the success message.
- `useApiData` can now load again while the old data stays on the page.

**Why**

- The rules, such as "greater than 0", are only in the backend. The forms show its messages next to the right field. Rules in two places would differ one day.
- A second click is ignored while the first request is running. Otherwise the points would be added or redeemed twice.
- A POST is never cancelled, because the backend may already have saved it.
- If no answer arrives, the form says that it is not clear whether the change was saved. Trying again without checking could add the points twice.
- After a success and after a 409, the page loads the customer again, because somebody else may have changed the points.

**How it was checked**

- `npm run lint` gave no warnings and `npm run build` succeeded.
- In Microsoft Edge, by typing and clicking: adding a customer, earning, redeeming, a new tier, and every error message next to its field.
- Two quick clicks sent exactly one request.
- After points were redeemed somewhere else, a refused request corrected the balance on the page.
- At 375 pixels wide, neither page scrolled sideways, even with error messages.
- With the backend stopped, the form explained the problem and kept the typed values.

## Step 20: Transaction history

**What was built**

- A table on the customer page with every change of the points: date, type, description and points with a sign.
- "Previous" and "Next" buttons that show 10 entries at a time, with the page number and the total.
- `useApiData` can now keep the old data on the page while different data loads.

**Why**

- A loyal customer can have thousands of entries, so the page only asks for 10 at a time.
- The page number on the screen comes from the answer of the backend, not from the click. So it always belongs to the rows above it, even after quick clicks.
- The wanted page is kept in `CustomerDetail`, the parent of the form and the history. After points change, the form can send the history back to the first page, where the new entry is.
- If only the history cannot be loaded, only the history shows an error. The balance and the form still work.
- The inactive buttons use `aria-disabled` and not `disabled`, because a disabled button loses the keyboard focus.

**How it was checked**

- `npm run lint` gave no warnings and `npm run build` succeeded.
- In Microsoft Edge: a customer without entries, 23 entries on three pages, and HTML in a description, which appeared as plain text.
- After earning points on page 3, the history showed page 1 with the new entry. After a 409, it showed an entry from another device.
- Five quick clicks on "Next" with slow answers stopped at the last page, and the rows matched the page number.
- With a failing history request, the balance and the form stayed, and "Try again" loaded the history.
- At 375 pixels wide, only the table area scrolled sideways.

## Step 21: Phone layout and API status

**What was built**

- The API status in the header now follows every request, not only the health check.
- On a phone, each row of the two tables becomes a small block with the most important values on its first line.
- On a phone, the box with the balance has the same padding as the form below it.

**Why**

- Before, the header could still say "API connected" after a form got no answer.
- A 404 or 409 still means "connected", because only a running backend can send it. A cancelled request says nothing, so it changes nothing.
- `api.js` keeps the status, because every request goes through it. No timer is needed.
- On a phone, people had to scroll a table sideways to see the balance or the points.
- Both layouts use the same HTML table, so there is no second copy to keep up to date. The `role` attributes make sure that screen readers still find a table with its headings.

**How it was checked**

- `npm run lint` gave no warnings and `npm run build` succeeded.
- In Microsoft Edge with all requests blocked, the header said "API not reachable" and the form kept its values. After that, a 409 alone brought back "API connected".
- Leaving five pages while they were loading never showed "API not reachable".
- At 375 and 320 pixels wide, nothing scrolled sideways and nothing was cut off, even with a very long name, email address and description.
- At 1100 pixels wide, the pages looked exactly the same with the styles of step 20.
- The accessibility tree of Edge still had both tables with their rows and headings. A real screen reader was not tested.

## Step 22: README

**What was built**

- `README.md` with the features, the design decisions, the setup for H2 and MySQL, the API list and the known limits.
- Two pictures of the app in `docs/images`, made with invented customers.

**Why**

- The README is the first thing that people see on GitHub. It should show in two minutes what the app does and how to start it.
- The known limits are listed openly, so nobody has to find them on their own.

**How it was checked**

- I cloned the project from GitHub into a new folder and ran exactly the commands for Windows PowerShell. The backend, the Swagger page and the frontend answered, and all 85 tests passed.
- The API list has the same 8 methods and addresses as `/v3/api-docs`. I also caused the status codes with real requests, except the 409 for earning, which needs a locked row.
- A script compared the versions, limits and links with the code.
- Not tested: the commands for macOS and Linux, and the MySQL part exactly as it is written in the README.
