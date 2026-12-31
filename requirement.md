# Author History: Requirements and Engineering Guardrails

Source: *Backend Dev Take home Test* (docx).

---

## A) Requirement

### 1. Problem Statement

Build a function, `getAuthorHistory(String author)`, that uses HTTP GET requests to collect an author's history from two public mock APIs:

- `article_users`: profile information for the author. The `about` field is used.
- `articles`: the author's articles. The `title` field is used, or `story_title` as a fallback.

Both APIs paginate their results. The data can span multiple pages, reached by appending `&page=<num>`. The function must fetch every page listed in `total_pages` and return one list of strings: the author's `about` text (if present), followed by the titles of all their articles.

### 2. Inputs and Expected Outputs

**Input**

| Name     | Type     | Description                                                                 |
|----------|----------|-----------------------------------------------------------------------------|
| `author` | `String` | Author username. Used as `username` for `article_users` and `author` for `articles`. |

**Output**

| Type           | Description                                                                                      |
|----------------|--------------------------------------------------------------------------------------------------|
| `List<String>` | The history. The `about` value comes first (if non-empty), then article titles in API order across pages 1..N. |

**Upstream response shape (both endpoints)**

```json
{
  "page": 1,
  "per_page": 10,
  "total": 3,
  "total_pages": 1,
  "data": [ { ... } ]
}
```

| Field         | Meaning                                                 |
|---------------|---------------------------------------------------------|
| `page`        | Current page                                            |
| `per_page`    | Maximum number of results per page                      |
| `total`       | Total number of records in the search result            |
| `total_pages` | Total number of pages that must be queried to get all results |
| `data`        | Array of JSON records (users or articles)               |

Relevant record fields:

- `article_users.data[]`: `username`, `about` (other fields are ignored)
- `articles.data[]`: `title`, `story_title` (other fields are ignored)

**Example** (verified against the live API for `epaga`)

Input: `"epaga"`

Output:
```text
[
  "Java developer / team leader at inetsoftware.de by day<p>iOS developer by night<p>...",
  "A Message to Our Customers",
  "“Was isolated from 1999 to 2006 with a 486. Built my own late 80s OS”",
  "Apple’s declining software quality"
]
```

Unknown author (`total: 0`, `total_pages: 0`, `data: []` from both endpoints): output `[]`.

### 3. Functional Requirements

| ID    | Requirement |
|-------|-------------|
| FR-1  | Initialize an empty `history` list of strings. |
| FR-2  | Query `article_users?username=<author>` and read the records in `data`. |
| FR-3  | Add the `about` value of each user record to `history`. Skip it if it is null or empty. |
| FR-4  | Query `articles?author=<author>` and read the records in `data`. |
| FR-5  | For each article record, add `title` to `history`. |
| FR-6  | If `title` is null or empty, add `story_title` instead. |
| FR-7  | If both `title` and `story_title` are null or empty, skip the record. |
| FR-8  | Use `total_pages` to fetch every page (`&page=1..total_pages`) and repeat FR-4 to FR-7 for each page. |
| FR-9  | Return `history`. |
| FR-10 | URL-encode the author value when building query strings. |

### 4. API Endpoints

The service is a consumer of these endpoints. It does not expose its own.

| Purpose      | Method | URL |
|--------------|--------|-----|
| Author info  | GET    | `https://jsonmock.hackerrank.com/api/article_users?username=<authorName>&page=<num>` |
| Articles     | GET    | `https://jsonmock.hackerrank.com/api/articles?author=<authorName>&page=<num>` |

- Responses are `application/json` with the envelope described in section 2.
- The base URL must be configurable (constructor argument), so tests can point the client at a stub server.

### 5. Business Rules and Pagination

**Business rules**

- BR-1: The `about` value is added before any article titles.
- BR-2: The title is chosen in this order: `title`, then `story_title`, then skip the record.
- BR-3: "Empty" means null, `""`, or whitespace-only (see Assumptions).
- BR-4: Records keep the order the API returns them in, page by page in ascending order.
- BR-5: Duplicate titles are kept. The spec does not ask for de-duplication.
- BR-6: Values are added exactly as received, with no trimming or HTML stripping. For example, `<p>` stays in `about`.

**Pagination**

- P-1: Request page 1 first and read `total_pages` from its response.
- P-2: Request pages `2..total_pages` one after another, in order.
- P-3: If `total_pages` is `0` or `1`, make no further requests.
- P-4: The same pagination logic is used for both endpoints, written once (DRY).
- P-5: Use `total_pages` from the first response only. This keeps the loop bounded even if later pages report a different value.

### 6. Edge Cases

| #  | Case | Expected Behaviour |
|----|------|--------------------|
| 1  | Author has no user record (`data: []`) | No `about` entry. Articles are still processed. |
| 2  | `about` is null / `""` / whitespace | Not added. |
| 3  | Author has no articles (`total_pages: 0`) | Only `about` (if any) is returned. |
| 4  | Unknown author (both endpoints empty) | Returns an empty list. |
| 5  | `title` null/empty, `story_title` present | `story_title` is added. |
| 6  | `title` and `story_title` both null/empty | Record is skipped. |
| 7  | `title` and `story_title` both present | `title` is added. |
| 8  | Multiple pages of articles | All pages are fetched. Order is preserved. |
| 9  | A page whose `data` is empty | Nothing is added from that page. Fetching continues. |
| 10 | `title` / `story_title` / `about` field missing from JSON | Treated the same as null. |
| 11 | Unknown extra JSON fields | Ignored (Jackson `FAIL_ON_UNKNOWN_PROPERTIES = false`). |
| 12 | Author contains spaces or special characters | URL-encoded. |
| 13 | Author is null or blank | `IllegalArgumentException` is thrown. No HTTP call is made. |
| 14 | Non-2xx HTTP status | A custom unchecked exception (e.g. `ApiException`) is thrown, with the status and URL. |
| 15 | Malformed / unparseable JSON | `ApiException` is thrown, wrapping the cause. |
| 16 | Network I/O failure or timeout | `ApiException` is thrown, wrapping the cause. |
| 17 | Thread interrupted during a request | The interrupt flag is restored, then `ApiException` is thrown. |
| 18 | `data` is null in a response | Treated as an empty list. |

### 7. Submission Requirements

- **Video recording**: an accessible link to the complete, unedited development session, including audio.
- **Git repository**: an accessible link to the source code, including a `README.md` that covers:
  - local setup instructions (prerequisites, build, test, run)
  - AI tools used
  - known limitations
- Both links must be accessible to the interview panel.
- The submission must not expose credentials or sensitive information.

---

## B) Engineering Guardrails

1. **Modern Java, Maven, native HttpClient, Jackson**
   - Java 21 (LTS). Use records for DTOs, `var` where it helps readability, and `java.util.List.copyOf` / immutable collections.
   - Build with Maven (`pom.xml`).
   - Use `java.net.http.HttpClient` for HTTP, with connect and request timeouts set.
   - Use Jackson `databind` for JSON, with unknown properties ignored.
2. **Strict TDD (Red → Green → Refactor)**
   - Write a failing test first, write the minimum code to pass it, then refactor with all tests green.
   - Commit history should show the cycle (e.g. `test: ...` → `feat: ...` → `refactor: ...`).
3. **JUnit 5 with parameterized tests**
   - Use `@ParameterizedTest` with `@NullAndEmptySource`, `@ValueSource`, `@CsvSource`, or `@MethodSource` for title/story_title/about variations and invalid inputs.
   - Use `@DisplayName` for readable test intent.
4. **100% meaningful line and branch coverage (JaCoCo)**
   - Configure `jacoco-maven-plugin` with a `check` goal that fails the build below 100% line and branch coverage.
   - Every test asserts behaviour. No tests that exist only to raise coverage.
   - Exclude only code with no logic (e.g. a `main` entry point), and document each exclusion.
5. **SOLID, DRY, KISS, YAGNI**
   - Single responsibility: an HTTP/JSON client (`ArticleApiClient`), a pagination helper, and the history logic (`AuthorHistoryService`) are separate.
   - Dependency inversion: the service depends on a small interface (e.g. `ArticleSource`) rather than on `HttpClient` directly.
   - Pagination is written once and reused for both endpoints.
   - No features beyond the spec.
6. **Simple, readable, maintainable code**
   - Small methods, intention-revealing names, no clever tricks.
   - Comments explain *why*, not *what*.
7. **Proper exception handling**
   - Validate input at the public boundary.
   - Wrap `IOException`, JSON errors, and non-2xx responses in one unchecked `ApiException` with context (URL, status).
   - On `InterruptedException`, restore the interrupt flag.
   - Never swallow exceptions silently.
8. **Avoid over-engineering**
   - No caching, retries, async/parallel fetching, or configuration frameworks unless a requirement demands them.
9. **Avoid unnecessary frameworks**
   - No Spring, Lombok, Guava, or HTTP client libraries.
   - Production dependency: Jackson only.
   - Test dependencies: JUnit 5, plus Mockito and/or the JDK's built-in `com.sun.net.httpserver.HttpServer` for stub HTTP tests.
10. **Unit tests independent of the external API**
    - Service tests use a fake/stub `ArticleSource`.
    - Client tests run against a local in-process stub HTTP server on a random port, with the base URL injected.
    - No unit test calls `jsonmock.hackerrank.com`. An optional live smoke test, if added, must be tagged and excluded from the default build.

---

## Assumptions

- A1: "Create an HTTP GET method" means a Java method that performs HTTP GET calls. It does not mean exposing a REST endpoint. A small `main` may be provided to run it from the command line.
- A2: "Empty" includes whitespace-only strings, and those values are skipped. Values that are kept are added unchanged.
- A3: Pagination applies to both endpoints, using the same helper. `article_users` normally returns a single page for an exact username match.
- A4: If `article_users` returns more than one record, each non-empty `about` is added in order.
- A5: Pages are 1-based. `total_pages` from the first response decides how many pages to fetch.
- A6: Order matters: `about` first, then titles in API order. Duplicates are kept.
- A7: Any upstream failure fails the whole call (no partial results), because partial history would be silently wrong.
- A8: The API is public and needs no authentication, so no secrets are involved.

## Limitations

- L1: Pages are fetched one at a time. Authors with many pages incur latency proportional to `total_pages`.
- L2: There are no retries, backoff, or rate-limit handling. A temporary upstream failure surfaces as an `ApiException`.
- L3: There is no caching. Each call queries the API again.
- L4: If the upstream data changes between page requests, results may be inconsistent. The mock API is effectively static.
- L5: The whole history is held in memory. This is fine for the dataset size, but the approach does not stream.
- L6: HTML or entities in `about`/titles are returned as-is.
