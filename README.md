# Expense Tracker

A production-quality REST API for tracking personal expenses, built with Spring Boot 3.
This is Project 5 in a series of portfolio projects (see `../CONTEXT.md`) — the third
and final "intermediate" one, focused on filtering/aggregation logic (date-range
queries, a monthly spending report, and a hand-rolled CSV export) rather than new
infrastructure.

## What it does

- **Categories** — create, list, fetch, update, and delete spending categories
  (`name` unique case-insensitively, optional `description`). Deleting a category that
  still has expenses assigned to it is rejected with `409` — expenses are never
  silently cascade-deleted along with their category (same guard pattern as
  `blog-cms-backend`'s category delete).
- **Expenses** — full CRUD. Each expense has an `amount` (`BigDecimal`, must be > 0), an
  optional `description`, a required `category`, and the `date` the expense actually
  occurred (which need not be today — e.g. logging last week's dinner). `createdAt` is
  stamped automatically.
- **Filtered, paginated listing** (`GET /api/expenses`) — standard Spring
  `page`/`size`/`sort` params, plus optional `categoryId` and an inclusive `from`/`to`
  date-range filter. All filters compose via a small `Specification` layer, so any
  combination (or none) works without a combinatorial explosion of repository methods.
- **CSV export** (`GET /api/expenses/export`) — the same optional `categoryId`/`from`/`to`
  filters as the list endpoint, streamed back as `text/csv` with a
  `Content-Disposition: attachment` header. The CSV is built by hand (no CSV library
  dependency) with correct RFC 4180 escaping: any field containing a comma, a double
  quote, or a line break is quoted, with embedded quotes doubled.
- **Monthly report** (`GET /api/reports/monthly?year=YYYY&month=M`) — aggregates every
  expense in the given calendar month into a total amount, a total count, and a
  per-category breakdown (name, subtotal, count) sorted by subtotal descending. Returns
  zeroes and an empty breakdown for a month with no expenses.

Request validation (`jakarta.validation`) on all write endpoints, with a consistent
structured JSON error body for every failure case (validation errors, not-found,
conflicts, malformed JSON, an out-of-range/missing `year`/`month` on the report
endpoint, and a generic 500 fallback — no stack traces ever leak to the client).

Full OpenAPI/Swagger documentation for every endpoint. Runs against H2 (in-memory, no
setup) locally, or PostgreSQL via Docker Compose.

## Tech stack

- Java 21, Spring Boot 3.5.16
- Spring Web, Spring Data JPA (incl. `Specification` for composable filters), Bean
  Validation
- H2 (default/local profile) / PostgreSQL 16 (`docker` profile)
- springdoc-openapi 2.8.17 (Swagger UI / OpenAPI 3)
- JUnit 5 + Mockito (unit tests), Spring Boot Test + MockMvc (integration tests), AssertJ
- Docker multi-stage build + Docker Compose (app + Postgres, healthcheck-gated startup)

No Lombok: getters/setters/constructors/builders are hand-written, following the same
approach as the sibling `todo-task-manager`, `blog-cms-backend`, `url-shortener`, and
`library-management-system` projects (see their READMEs for the annotation-processor
incompatibility that motivated this, which reproduces identically on this project's
toolchain).

## Project structure

```
expense-tracker/
├── Dockerfile                     multi-stage build (Maven -> JRE runtime)
├── docker-compose.yml             app + postgres, healthcheck-gated startup
├── LICENSE                        MIT
├── pom.xml
├── src/main/java/com/expensetracker/
│   ├── ExpenseTrackerApplication.java          @SpringBootApplication
│   ├── config/
│   │   └── OpenApiConfig.java                  Swagger/OpenAPI metadata
│   ├── controller/
│   │   ├── CategoryController.java             /api/categories
│   │   ├── ExpenseController.java              /api/expenses (incl. /export)
│   │   └── ReportController.java               /api/reports/monthly
│   ├── service/                                 business logic interfaces
│   ├── service/impl/                            business logic implementations
│   │                                             (filter-spec composition, CSV building,
│   │                                              and the monthly aggregation all live here)
│   ├── repository/
│   │   ├── CategoryRepository.java / ExpenseRepository.java
│   │   └── spec/
│   │       └── ExpenseSpecifications.java        composable categoryId/from/to predicates
│   ├── entity/                                   JPA entities (never exposed over the wire)
│   │   ├── Category.java
│   │   └── Expense.java
│   ├── dto/request/                              validated request DTOs
│   ├── dto/response/                             response DTOs (incl. ErrorResponse,
│   │                                              MonthlyReportResponse)
│   ├── mapper/                                   explicit entity <-> DTO mapping
│   ├── util/
│   │   └── CsvUtil.java                          hand-rolled RFC 4180 CSV writer/escaper
│   └── exception/                                NotFoundException/ConflictException/
│                                                  BadRequestException hierarchy +
│                                                  @RestControllerAdvice
├── src/main/resources/
│   ├── application.yml                           default profile: H2 in-memory
│   └── application-docker.yml                    docker profile: PostgreSQL
└── src/test/
    ├── java/.../util/CsvUtilTest.java             unit tests for CSV escaping/formatting
    ├── java/.../service/*Test.java                 unit tests (Mockito) per service, incl.
    │                                               ReportServiceImplTest (aggregation
    │                                               arithmetic, sort order, the zero-expense
    │                                               month edge case, invalid year/month)
    └── java/.../controller/*IntegrationTest.java   MockMvc integration tests per controller,
                                                     incl. export headers/body and the
                                                     category-delete-conflict 409 case
```

## Code flow diagram

Startup, from the entry point, then the request flow for
`GET /api/reports/monthly?year=&month=` — the most novel piece of business logic in
this project, since it's the one endpoint that does in-memory aggregation over a
repository result set rather than a straightforward CRUD passthrough:

```mermaid
sequenceDiagram
    participant Main as ExpenseTrackerApplication.main()
    participant Spring as Spring Boot (ApplicationContext)
    participant DS as DispatcherServlet
    participant RCtrl as ReportController
    participant RSvc as ReportServiceImpl
    participant ERepo as ExpenseRepository
    participant DB as Database (H2 / PostgreSQL)

    Main->>Spring: SpringApplication.run(...)
    Spring->>Spring: Component scan com.expensetracker.*<br/>wire Controller -> Service -> Repositories<br/>register springdoc OpenAPI beans
    Spring-->>Main: application context ready, embedded Tomcat listening on :8080

    DS->>RCtrl: monthlyReport(year, month)
    alt year or month query param missing
        RCtrl-->>DS: MissingServletRequestParameterException
        DS-->>DS: GlobalExceptionHandler -> 400 + ErrorResponse
    else both params present
        RCtrl->>RSvc: monthlyReport(year, month)
        RSvc->>RSvc: validate 1 <= month <= 12, year > 0
        alt month/year out of range
            RSvc-->>RCtrl: throws InvalidReportPeriodException
            RCtrl-->>DS: propagates to GlobalExceptionHandler -> 400 + ErrorResponse
        else valid period
            RSvc->>RSvc: compute [start, end] = YearMonth.of(year, month) day range
            RSvc->>ERepo: findByDateBetween(start, end)
            ERepo->>DB: SELECT e.*, c.* FROM expenses e<br/>JOIN categories c WHERE e.date BETWEEN ? AND ?
            DB-->>ERepo: matching expense rows (category eagerly fetched)
            ERepo-->>RSvc: List&lt;Expense&gt;
            RSvc->>RSvc: sum totalAmount, count = size()<br/>group by category.id -> subtotal/count<br/>sort breakdown by subtotal descending
            RSvc-->>RCtrl: MonthlyReportResponse
            RCtrl-->>DS: 200 OK + MonthlyReportResponse
        end
    end
```

The CSV export flow (`GET /api/expenses/export`) follows the same
Controller -> Service -> Repository shape as the report, but instead of aggregating it
delegates to `CsvUtil.toCsv(List<Expense>)`: `ExpenseServiceImpl` builds the same
`categoryId`/`from`/`to` `Specification` used by the paginated list endpoint, fetches the
matching expenses sorted by date ascending, and hands them to `CsvUtil`, which writes the
header row and then one row per expense, quoting any field that contains a comma, a
double quote, or a line break per RFC 4180. The controller wraps the resulting `String`
in a `200 OK` with `Content-Type: text/csv` and a `Content-Disposition: attachment;
filename="expenses.csv"` header.

## Running locally (no Docker, H2 in-memory)

From inside `expense-tracker/`:

```bash
mvn spring-boot:run
```

The app starts on `http://localhost:8080` with an in-memory H2 database (data is wiped
on restart). The H2 console is available at `http://localhost:8080/h2-console`
(JDBC URL: `jdbc:h2:mem:expensedb`, user `sa`, empty password).

## Running via Docker Compose (PostgreSQL)

From inside `expense-tracker/`:

```bash
docker compose up --build -d
```

This builds the app image and starts two containers: `expense-db` (Postgres 16) and
`expense-app`, which waits for the database to report healthy before starting. The API
is then available at `http://localhost:8080`.

```bash
docker compose logs -f app     # tail app logs
docker compose down            # stop and remove containers (add -v to also drop volumes)
```

## Swagger / OpenAPI

- Swagger UI: `http://localhost:8080/swagger-ui.html`
- Raw OpenAPI JSON: `http://localhost:8080/v3/api-docs`

## Example requests

### Create categories

```bash
curl -s -X POST http://localhost:8080/api/categories \
  -H "Content-Type: application/json" \
  -d '{"name": "Groceries", "description": "Supermarket purchases"}'

curl -s -X POST http://localhost:8080/api/categories \
  -H "Content-Type: application/json" \
  -d '{"name": "Transport", "description": "Commute and travel"}'
```

```json
{ "id": 1, "name": "Groceries", "description": "Supermarket purchases" }
{ "id": 2, "name": "Transport", "description": "Commute and travel" }
```

### Create expenses across categories and dates

```bash
curl -s -X POST http://localhost:8080/api/expenses \
  -H "Content-Type: application/json" \
  -d '{"amount": 50.25, "description": "Weekly groceries, incl. snacks", "categoryId": 1, "date": "2026-07-03"}'

curl -s -X POST http://localhost:8080/api/expenses \
  -H "Content-Type: application/json" \
  -d '{"amount": 120.00, "description": "Monthly bus pass", "categoryId": 2, "date": "2026-07-01"}'

curl -s -X POST http://localhost:8080/api/expenses \
  -H "Content-Type: application/json" \
  -d '{"amount": 25.50, "description": "August groceries", "categoryId": 1, "date": "2026-08-10"}'
```

```json
{
  "id": 1,
  "amount": 50.25,
  "description": "Weekly groceries, incl. snacks",
  "category": { "id": 1, "name": "Groceries" },
  "date": "2026-07-03",
  "createdAt": "2026-07-21T09:39:11.79"
}
```

### List, filtered by category and date range

```bash
curl -s "http://localhost:8080/api/expenses?categoryId=1&from=2026-07-01&to=2026-07-31"
```

Returns only the Groceries expenses dated in July — the August entry is excluded by
the `to` bound.

### Monthly report for a populated month

```bash
curl -s "http://localhost:8080/api/reports/monthly?year=2026&month=7"
```

```json
{
  "year": 2026,
  "month": 7,
  "totalAmount": 329.35,
  "totalCount": 5,
  "breakdown": [
    { "categoryId": 2, "categoryName": "Transport", "subtotal": 165.00, "count": 2 },
    { "categoryId": 1, "categoryName": "Groceries", "subtotal": 164.35, "count": 3 }
  ]
}
```

### Export as CSV

```bash
curl -s "http://localhost:8080/api/expenses/export" -o expenses.csv
```

Sample output (note the RFC 4180 escaping on the comma- and quote-containing fields):

```csv
id,date,category,description,amount
4,2026-07-01,Transport,Monthly bus pass,120.00
1,2026-07-03,Groceries,"Weekly groceries, incl. snacks",50.25
2,2026-07-15,Groceries,Second grocery run,34.10
3,2026-07-20,Groceries,"Milk, eggs, and ""organic"" bread",80.00
5,2026-07-25,Transport,Taxi to airport,45.00
6,2026-08-02,Entertainment,Movie night,60.00
7,2026-08-10,Groceries,August groceries,25.50
```

The `categoryId`/`from`/`to` filters work exactly as on the list endpoint, e.g.
`GET /api/expenses/export?categoryId=1&from=2026-07-01&to=2026-07-31` exports only the
three July Groceries rows above.

### Delete a category that still has expenses -> 409

```bash
curl -s -o /dev/null -w "%{http_code}\n" -X DELETE http://localhost:8080/api/categories/1
# 409 -- reassign or delete its expenses first
```

### Validation failure

```bash
curl -s -X POST http://localhost:8080/api/expenses \
  -H "Content-Type: application/json" \
  -d '{"amount": -5, "categoryId": 1, "date": "2026-07-01"}'
```

```json
{
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed for one or more fields",
  "fieldErrors": [{ "field": "amount", "message": "Amount must be greater than 0" }]
}
```

## Testing

```bash
mvn clean test
```

Runs 68 tests: Mockito unit tests for `CategoryServiceImpl`, `ExpenseServiceImpl`
(create/read/update/delete, category and date-range filter composition, CSV export
delegation) and `ReportServiceImpl` (aggregation arithmetic, category-breakdown sort
order, the zero-expense month edge case, and invalid year/month validation), a dedicated
`CsvUtilTest` covering header/row shape and RFC 4180 escaping of commas/quotes/newlines,
plus MockMvc integration tests (`@SpringBootTest`, in-memory H2) per controller covering
CRUD, pagination/filtering, the export endpoint's headers and body, the monthly report
(incl. the missing/invalid `year`/`month` case), validation failures, 404s, and the
category-delete-conflict 409.

## License

MIT — see [LICENSE](LICENSE).
