# Home Repair Service Hub

Spring Boot REST API for Lab 02. It manages customer profiles and repair requests (called "listings" in the API routes). Each repair request belongs to an existing customer profile.

## Project Overview

The application has two modules with a JPA relationship between them:

- **CustomerProfile** (`/api/profiles`): customer name, unique contact email, description, and area tags.
- **RepairRequest** (`/api/listings`): request title, problem description, repair category tags, and a mandatory `@ManyToOne` owner link to a `CustomerProfile`.

All writes and reads use DTOs. JPA entities are never returned from controllers.

## Technology Stack

- Java 17
- Spring Boot 4.2.0 (`spring-boot-starter-webmvc`, `spring-boot-starter-data-jpa`, `spring-boot-starter-validation`)
- Hibernate ORM / Spring Data JPA
- H2 relational database (file-based)
- Jakarta Bean Validation
- JUnit 5, Spring Boot Test, MockMvc
- Maven (`mvnw` wrapper included)

## Package Structure

```
edu.sst.homerepairservicehub
├── HomeRepairServiceHubApplication
├── entity        (CustomerProfile, RepairRequest)
├── repository    (CustomerProfileRepository, RepairRequestRepository)
├── service       (CustomerProfileService, RepairRequestService, TagNormalizer)
├── controller    (CustomerProfileController, RepairRequestController)
└── dto           (8 request/response records)
```

## Prerequisites

- JDK 17 or newer
- No separate Maven install is needed; use `./mvnw` (Windows: `mvnw.cmd`)
- No database server is needed; H2 is embedded

## Setup and Run

```bash
# Run the tests
./mvnw test

# Start the application (default port 8080)
./mvnw spring-boot:run

# Or build and run the jar
./mvnw -DskipTests package
java -jar target/homerepairservicehub-0.0.1-SNAPSHOT.jar
```

To run on another port: `java -jar target/homerepairservicehub-0.0.1-SNAPSHOT.jar --server.port=8081`

## Database Configuration and Persistence

`src/main/resources/application.properties` configures a file-based H2 database:

```properties
spring.datasource.url=jdbc:h2:file:./data/homerepairservicehub;AUTO_SERVER=TRUE
spring.jpa.hibernate.ddl-auto=update
spring.h2.console.enabled=true
```

- Data is stored in `./data/homerepairservicehub.mv.db`, so records survive an application restart.
- `ddl-auto=update` keeps existing tables and data between runs.
- The H2 web console is available at `http://localhost:8080/h2-console` (JDBC URL: `jdbc:h2:file:./data/homerepairservicehub`, user `sa`, empty password).
- A commented PostgreSQL configuration is kept in the same file if a different relational database is needed later.
- Tests use a separate file-based H2 database under `./target/test-data` with `create-drop`, so tests never touch the main data file.

## Tag and Email Normalization

Tag handling is shared in `service/TagNormalizer.java` and used by both services:

- Trim leading and trailing whitespace.
- Remove blank tags.
- Convert tags to lowercase (`Locale.ROOT`).
- Remove duplicates without regard to case, keeping first-seen order.
- Example: `["Plumbing", "plumbing ", "ELECTRICAL"]` becomes `["plumbing", "electrical"]`.
- Tag search trims and lowercases the query, matches complete tags only (`plumb` does not match `plumbing`), and returns distinct results.

Contact emails are trimmed and lowercased on create, replace, and patch. Uniqueness is checked with `findByEmailIgnoreCase`. A profile may keep its own email in a different case when it is updated. Another profile using the same email in any case causes `409 Conflict`.

## Endpoint Reference

### Customer profiles — base route `/api/profiles`

| Method | Path | Java method | Success status | Notes |
|---|---|---|---|---|
| POST | `/api/profiles` | `create` | 201 Created | Body: `CustomerProfileCreateRequest` |
| GET | `/api/profiles` | `findAll` | 200 OK | Returns array (empty array if none) |
| GET | `/api/profiles/{id}` | `findById` | 200 OK | 404 if missing |
| PUT | `/api/profiles/{id}` | `replace` | 200 OK | Body: `CustomerProfileReplaceRequest` |
| PATCH | `/api/profiles/{id}` | `patch` | 200 OK | Body: `CustomerProfilePatchRequest` |
| GET | `/api/profiles/search?tag={tag}` | `searchByTag` | 200 OK | Case-insensitive exact tag match |

### Repair requests — base route `/api/listings`

| Method | Path | Java method | Success status | Notes |
|---|---|---|---|---|
| POST | `/api/listings` | `create` | 201 Created | Body: `RepairRequestCreateRequest` |
| GET | `/api/listings` | `findAll` | 200 OK | Returns array (empty array if none) |
| GET | `/api/listings/{id}` | `findById` | 200 OK | 404 if missing |
| PUT | `/api/listings/{id}` | `replace` | 200 OK | Body: `RepairRequestReplaceRequest` |
| PATCH | `/api/listings/{id}` | `patch` | 200 OK | Body: `RepairRequestPatchRequest` |
| GET | `/api/listings/search?tag={tag}` | `searchByTag` | 200 OK | Case-insensitive exact tag match |
| GET | `/api/listings/by-owner/{ownerId}` | `findByOwnerId` | 200 OK | 404 if owner missing; empty array if owner has no listings |

## Example Requests and Responses

### Create a customer profile

Request: `POST /api/profiles`

```json
{
  "name": "Sam Patel",
  "email": "sam@example.test",
  "description": "Customer in North District",
  "tags": ["north-district"]
}
```

Response: `201 Created`

```json
{
  "id": 1,
  "name": "Sam Patel",
  "email": "sam@example.test",
  "description": "Customer in North District",
  "tags": ["north-district"]
}
```

### Replace a customer profile

Request: `PUT /api/profiles/1`

```json
{
  "name": "Samir Patel",
  "email": "samir@example.test",
  "description": "Customer in West District",
  "tags": ["west-district", "urgent"]
}
```

Response: `200 OK` with the same `id` and the new values.

### Patch a customer profile

Request: `PATCH /api/profiles/1`

```json
{ "name": "Samir Patel" }
```

Response: `200 OK`; only `name` changes. `email`, `description`, and `tags` stay unchanged.

### Create a repair request

Request: `POST /api/listings`

```json
{
  "title": "Leaking kitchen tap",
  "description": "Kitchen tap leaks at the base",
  "tags": ["plumbing"],
  "customerId": 1
}
```

Response: `201 Created`

```json
{
  "id": 1,
  "title": "Leaking kitchen tap",
  "description": "Kitchen tap leaks at the base",
  "tags": ["plumbing"],
  "customerId": 1
}
```

### Patch a repair request

Request: `PATCH /api/listings/1`

```json
{ "title": "Leaking kitchen sink tap", "description": null }
```

Response: `200 OK`; only `title` changes. The explicit `null` for `description` is ignored.

### Search by tag

Request: `GET /api/listings/search?tag=PLUMBING`

Response: `200 OK`

```json
[
  {
    "id": 1,
    "title": "Leaking kitchen tap",
    "description": "Kitchen tap leaks at the base",
    "tags": ["plumbing"],
    "customerId": 1
  }
]
```

## DTO Design Decisions

- Entities are never exposed. Controllers accept request DTOs and return response DTOs.
- Request DTOs are Java records with Jakarta Bean Validation:
  - Create and replace DTOs require all editable fields: `@NotBlank`, `@Email`, `@NotEmpty`, `@NotNull`, `@Positive`, `@Size`.
  - Patch DTOs allow omitted fields and validate only supplied values. Blank strings and empty tag lists are rejected when supplied.
  - The `tags` lists validate each element with `@NotBlank` and `@Size(max = 100)`.
- Response DTOs contain only scalar data:
  - `CustomerProfileResponse`: `id`, `name`, `email`, `description`, `tags` (list of strings).
  - `RepairRequestResponse`: `id`, `title`, `description`, `tags`, `customerId` (the owner ID, not the JPA entity).
- Repair request write DTOs accept `customerId`. The service resolves it to an existing `CustomerProfile` through `CustomerProfileRepository.findById`.

## PUT and PATCH Semantics

### PUT (replace)

- Replaces the complete editable state of the record.
- All required editable fields must be supplied.
- The generated `id` is preserved; a new record is never created.
- For repair requests, `customerId` is resolved and validated; an unknown owner returns `404 Not Found` and the existing record stays unchanged.
- Email uniqueness is checked, allowing the updated profile to keep its own email.

### PATCH (partial update)

- Updates only the fields supplied in the request body.
- Omitted fields stay unchanged.
- The generated `id` is preserved.
- Supplied values are validated.
- Updating `email` applies the case-insensitive uniqueness check.
- If `customerId` is supplied, the owner must exist (`404` otherwise); if omitted, the owner stays unchanged.

### Explicit JSON null

**Explicit JSON `null` is treated the same as an omitted field. It does not clear or overwrite the existing value.**

For example, `{"name": "Samir Patel", "description": null}` updates only `name`. It does not clear `description`.

Fields are never silently converted into empty strings, empty tag lists, or zero IDs.

## Error Status Codes

| Scenario | HTTP status |
|---|---|
| Successful creation | 201 Created |
| Successful read | 200 OK |
| Successful PUT/PATCH | 200 OK |
| Invalid request or validation failure | 400 Bad Request |
| Missing profile or repair request | 404 Not Found |
| Missing owner on create, replace, patch, or owner lookup | 404 Not Found |
| Duplicate contact email (any case) | 409 Conflict |
| Search with no matches | 200 OK with `[]` |
| List with no records | 200 OK with `[]` |

Services throw Spring `ResponseStatusException` for missing records and duplicate emails. Spring validation handles `400` responses. There is no global exception handler, authentication, or pagination, as those are outside the assignment scope.

## Demo Workflow

Run this checklist with the application started on `http://localhost:8080`.

1. Create the Sam Patel profile:
   ```bash
   curl -i -X POST http://localhost:8080/api/profiles \
     -H "Content-Type: application/json" \
     -d '{"name":"Sam Patel","email":"sam@example.test","description":"Customer in North District","tags":["north-district"]}'
   ```
   Expected: `201 Created`. Note the returned `id` (for example `1`).
2. Create the repair request for that profile ID:
   ```bash
   curl -i -X POST http://localhost:8080/api/listings \
     -H "Content-Type: application/json" \
     -d '{"title":"Leaking kitchen tap","description":"Kitchen tap leaks at the base","tags":["plumbing"],"customerId":1}'
   ```
   Expected: `201 Created`. Note the listing `id`.
3. `GET /api/profiles` — list contains Sam Patel.
4. `GET /api/profiles/1` — returns Sam Patel.
5. `GET /api/profiles/search?tag=north-district` — returns Sam Patel.
6. `GET /api/profiles/search?tag=NORTH-DISTRICT` — returns the same result.
7. `GET /api/listings` — list contains the leaking kitchen tap.
8. `GET /api/listings/1` — returns the leaking kitchen tap.
9. `GET /api/listings/search?tag=plumbing` — returns the leaking kitchen tap.
10. `GET /api/listings/search?tag=PLUMBING` — returns the same result.
11. `GET /api/listings/by-owner/1` — returns the listing, and `customerId` is `1` (Sam Patel's customer ID).

### API Request Checklist (Postman equivalent)

| # | Method | URL | Body / Query | Expected |
|---|---|---|---|---|
| 1 | POST | `/api/profiles` | Sam Patel JSON above | 201, returns `id` |
| 2 | POST | `/api/profiles` | same email as `SAM@EXAMPLE.TEST` | 409 |
| 3 | POST | `/api/profiles` | empty name, invalid email, empty tags | 400 |
| 4 | GET | `/api/profiles` | — | 200, array with Sam Patel |
| 5 | GET | `/api/profiles/1` | — | 200, Sam Patel |
| 6 | GET | `/api/profiles/9999` | — | 404 |
| 7 | PUT | `/api/profiles/1` | full profile JSON | 200, same `id`, all fields replaced |
| 8 | PATCH | `/api/profiles/1` | `{"name":"Samir Patel"}` | 200, other fields unchanged |
| 9 | PATCH | `/api/profiles/1` | `{"email":null,"description":null}` | 200, nothing cleared |
| 10 | GET | `/api/profiles/search?tag=NORTH-DISTRICT` | tag | 200, case-insensitive exact match |
| 11 | GET | `/api/profiles/search?tag=unknown` | tag | 200, `[]` |
| 12 | POST | `/api/listings` | leaking kitchen tap JSON | 201, returns `id` and `customerId` |
| 13 | POST | `/api/listings` | `customerId: 9999` | 404 |
| 14 | POST | `/api/listings` | empty title, no tags, null customerId | 400 |
| 15 | GET | `/api/listings` | — | 200, array with the listing |
| 16 | GET | `/api/listings/1` | — | 200, leaking kitchen tap |
| 17 | GET | `/api/listings/9999` | — | 404 |
| 18 | PUT | `/api/listings/1` | full listing JSON | 200, same `id`, all fields replaced |
| 19 | PUT | `/api/listings/1` | `customerId: 9999` | 404, existing listing unchanged |
| 20 | PATCH | `/api/listings/1` | `{"title":"Leaking kitchen sink tap"}` | 200, other fields unchanged |
| 21 | PATCH | `/api/listings/1` | `{"description":null,"tags":null,"customerId":null}` | 200, nothing cleared |
| 22 | GET | `/api/listings/search?tag=PLUMBING` | tag | 200, case-insensitive exact match |
| 23 | GET | `/api/listings/search?tag=unknown` | tag | 200, `[]` |
| 24 | GET | `/api/listings/by-owner/1` | — | 200, listing with `customerId: 1` |
| 25 | GET | `/api/listings/by-owner/{ownerWithNoListings}` | — | 200, `[]` |
| 26 | GET | `/api/listings/by-owner/9999` | — | 404 |
| 27 | Restart app, then GET `/api/profiles/1` and `/api/listings/1` | — | 200, records still exist |

## Verification Results

Verified on 2026-12-21 with JDK 17 and Spring Boot 4.2.0:

- `./mvnw test` — **20 tests run, 0 failures, 0 errors**:
  - `CustomerProfileApiTests`: 9 tests (create, list, get, replace, patch with null handling, mixed-case tag search, duplicate email in any case returns 409, 404 for missing IDs, 400 for invalid input, empty search).
  - `RepairRequestApiTests`: 10 tests (create for existing owner, missing owner returns 404, list, get, replace, replace with missing owner returns 404, patch with null handling, mixed-case tag search, listings by owner and empty-array case, 404 for missing listing or owner, 400 for invalid input).
  - `HomeRepairServiceHubApplicationTests`: 1 context load test.
- `./mvnw -DskipTests package` — build succeeded.
- Live run with the packaged jar (`java -jar target/homerepairservicehub-0.0.1-SNAPSHOT.jar --server.port=8081`):
  - The complete demo workflow above returned the expected results for all 11 steps. Profile `id=1` (Sam Patel) and listing `id=1` (Leaking kitchen tap, `customerId=1`) were created and retrieved. The case-insensitive searches returned the same records.
  - Status checks returned: mixed-case duplicate email `409`, invalid profile body `400`, missing profile `404`, missing listing `404`, listing with missing owner `404`, listings by missing owner `404`, empty search `[]` with `200`.
  - Restart persistence: the app was stopped and started again. `GET /api/profiles/1` and `GET /api/listings/by-owner/1` still returned the stored profile and listing with `200 OK`.

## Scope Notes

Out of scope and not implemented: authentication, authorization, pagination, global exception handler, provider accounts, quotes, booking, job tracking, frontend, Docker, and deployment setup.
