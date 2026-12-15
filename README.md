# DevConnect API – Spring Boot Lab 01

Backend REST API for **DevConnect** (**Group B**), built with Spring Boot and Spring Data JPA. Implements the **Developer** and **Project** modules end-to-end with DTO boundaries, service-layer validation and mapping, JPA repositories, and relational persistence.

```md
## Group Information

- **Group:** Group B
- **Repository owner:** Aswin Babu ([@aswinofficial81](https://github.com/aswinofficial81))
```

## Technologies Used

- **Java:** 17 (configured in `pom.xml`)
- **Spring Boot:** 4.1.2
- **Spring Web MVC** (`spring-boot-starter-webmvc`)
- **Spring Data JPA / Hibernate** (`spring-boot-starter-data-jpa`)
- **Bean Validation** (`spring-boot-starter-validation`)
- **Database:** PostgreSQL (`postgresql` runtime driver), with H2 in-memory database (`MODE=PostgreSQL`) for automated tests
- **Build Tool:** Maven (`./mvnw` / `mvnw.cmd`)

---

## Database Setup & Application Startup

### 1. PostgreSQL Setup
`src/main/resources/application.properties` uses environment variables with local defaults so no credentials are committed:
```cmd
set "DB_URL=jdbc:postgresql://localhost:5432/devconnect"
set "DB_USERNAME=devconnect_b"
set "DB_PASSWORD=your_password"
call .\mvnw.cmd spring-boot:run
```

Example PostgreSQL initialization:
```sql
CREATE USER devconnect_b WITH PASSWORD 'your_password';
CREATE DATABASE "devconnectB" OWNER devconnect_b;
```

### 2. Run the Application
Set `DB_PASSWORD` (and optionally `DB_URL`, `DB_USERNAME`) in your shell, then start the server:
```powershell
$env:DB_PASSWORD="your_password"
.\mvnw.cmd spring-boot:run
```
The server starts on `http://localhost:8080`.
Health check:
- `GET http://localhost:8080/health`
- `GET http://localhost:8080/api/v1/status`

```md
The root URL `http://localhost:8080/` is not mapped; a 404 response at the root does not indicate that the API server is down.
```
---

## Developer API Endpoints (`/api/v1/developers`)

| Method | Endpoint | Description | Success Status | Error Statuses |
|---|---|---|---|---|
| `POST` | `/api/v1/developers` | Create a new developer | `201 Created` | `400 Bad Request`, `409 Conflict` |
| `GET` | `/api/v1/developers` | Get all developers | `200 OK` | — |
| `GET` | `/api/v1/developers/{id}` | Get developer by ID | `200 OK` | `404 Not Found` |
| `PUT` | `/api/v1/developers/{id}` | Full update of developer | `200 OK` | `404 Not Found`, `409 Conflict` |
| `PATCH` | `/api/v1/developers/{id}` | Partial update of developer | `200 OK` | `404 Not Found`, `409 Conflict` |
| `GET` | `/api/v1/developers/search?skill={skill}` | Search developers by skill (case-insensitive) | `200 OK` | — |

### Developer DTOs

- **`CreateDeveloperRequestDTO` / `UpdateDeveloperRequestDTO`**:
  - `name` (String, required, 2–100 chars)
  - `email` (String, required, valid email, unique)
  - `phoneNumber` (String, required, 7–20 chars, unique)
  - `bio` (String, required, max 2000 chars)
  - `city` (String, optional, max 100 chars)
  - `yearsOfExperience` (Double, required, 0–60)
  - `gitHubUrl` (String, optional, max 255 chars, unique)
  - `linkedInUrl` (String, optional, max 255 chars, unique)
  - `skills` (`List<String>`, optional skill names)
- **`PatchDeveloperRequestDTO`**:
  - Same mutable fields, all optional.
  - **PATCH null/omitted behavior:** Omitted or explicit `null` fields leave existing values unchanged. Non-null, non-blank values overwrite the field. Whitespace-only strings are ignored for required text fields; blank optional `gitHubUrl`/`linkedInUrl`/`city` normalize to `null`. When `skills` is non-null, it replaces the developer's skill list.
- **`DeveloperResponseDTO`**:
  - `id`, `name`, `email`, `phoneNumber`, `bio`, `city`, `yearsOfExperience`, `githubUrl`, `linkedinUrl`, `skills` (`List<String>`), `createdAt`, `updatedAt`.

#### Sample Developer Request (`POST /api/v1/developers`)
```json
{
  "name": "Alice",
  "email": "alice@example.com",
  "phoneNumber": "+919876543210",
  "bio": "Backend engineer",
  "city": "Bengaluru",
  "yearsOfExperience": 4.5,
  "gitHubUrl": "https://github.com/alice",
  "linkedInUrl": "https://linkedin.com/in/alice",
  "skills": ["Java", "Spring Boot"]
}
```

---

## Project API Endpoints (`/api/v1/projects`)

| Method | Endpoint | Description | Success Status | Error Statuses |
|---|---|---|---|---|
| `POST` | `/api/v1/projects` | Create a new project | `201 Created` | `404 Not Found` (owner/member), `409 Conflict` |
| `GET` | `/api/v1/projects` | Get all projects | `200 OK` | — |
| `GET` | `/api/v1/projects/{id}` | Get project by ID | `200 OK` | `404 Not Found` |
| `PUT` | `/api/v1/projects/{id}` | Full update of project | `200 OK` | `404 Not Found`, `409 Conflict` |
| `PATCH` | `/api/v1/projects/{id}` | Partial update of project | `200 OK` | `404 Not Found`, `409 Conflict` |
| `GET` | `/api/v1/projects/search?skill={skill}` | Search projects by owner or member skill | `200 OK` | — |
| `GET` | `/api/v1/projects/developer/{developerId}` | Get projects owned by or joined by developer | `200 OK` | `404 Not Found` |

### Project DTOs

- **`CreateProjectRequestDTO`**:
  - `title` (String, required, 2–150 chars)
  - `description` (String, required, max 4000 chars)
  - `status` (`ProjectStatus`: `OPEN`, `IN_PROGRESS`, `COMPLETED`, `CANCELLED`; defaults to `OPEN` if omitted)
  - `ownerId` (Long, required; resolved via `DeveloperRepository`)
  - `members` (`List<ProjectMemberRequestDTO>`, optional: `{ "developerId": Long, "role": "OWNER|ADMIN|MENTOR|CONTRIBUTOR" }`)
- **`UpdateProjectRequestDTO`**:
  - `title`, `description`, `status`, `ownerId` (all required), `members` (optional; if omitted/null, existing members are preserved).
- **`PatchProjectRequestDTO`**:
  - `title`, `description`, `status`, `ownerId`, `members` (all optional; omitted or explicit `null` fields leave existing values and relationships unchanged; whitespace-only `title`/`description` values are ignored).
- **`ProjectResponseDTO`**:
  - `id`, `title`, `description`, `status`, `owner` (`OwnerSummaryDTO`: `id`, `name`, `email`), `members` (`List<ProjectMemberSummaryDTO>`: `developerId`, `developerName`, `role`, `joinedAt`), `createdAt`, `updatedAt`.

#### Sample Project Request (`POST /api/v1/projects`)
```json
{
  "title": "DevConnect Core",
  "description": "A collaborative developer platform",
  "status": "OPEN",
  "ownerId": 1,
  "members": [
    {
      "developerId": 2,
      "role": "CONTRIBUTOR"
    }
  ]
}
```

---

## Testing & Verification

Run the automated test suite (uses H2 in-memory database in PostgreSQL mode via `src/test/resources/application.properties`):
```powershell
.\mvnw.cmd test
```

### Postman Collection Usage
Import [`DevConnect-API.postman_collection.json`](DevConnect-API.postman_collection.json) into Postman (or run it via Newman) while the Spring Boot server is running on `http://localhost:8080`:
```powershell
npx newman run DevConnect-API.postman_collection.json
```
The collection uses dynamic `runId` and collection variables (`dev1Id`, `dev2Id`, `project1Id`) with built-in `pm.test(...)` assertions covering creation, retrieval, listing, PUT, PATCH (verifying untouched fields), matching/non-matching skill searches, projects by developer ID, `404 Not Found`, `409 Conflict`, and DTO contract checks.

### Verification Checklist
- [x] Create, retrieve by ID, list all, PUT, PATCH, and skill search for Developers
- [x] Create, retrieve by ID, list all, PUT, PATCH, skill search, and projects-by-developer-ID for Projects
- [x] PATCH leaves omitted/explicit-null fields and unmodified relationships intact
- [x] DTOs hide persistence entities and prevent recursive JSON serialization
- [x] `404 Not Found` returned for missing developers/projects and `409 Conflict` for duplicate email/phone/URL/title/member conflicts
- [x] Postman collection included in [`DevConnect-API.postman_collection.json`](DevConnect-API.postman_collection.json) with automated test assertions

### Notes / Scope
- `DELETE` endpoints and authentication/authorization are out of scope for Lab 01 and not implemented in this milestone.

