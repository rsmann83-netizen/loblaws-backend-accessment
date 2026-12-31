# Author History

Implements `getAuthorHistory(author)`. The function calls the HackerRank jsonmock API and returns:

1. the author's `about` text, if it is not empty, then
2. the title of each of their articles, using `story_title` when `title` is empty and skipping articles that have neither.

It fetches every page reported by `total_pages`.

The full specification (functional requirements FR-x, business rules BR-x, pagination rules P-x, edge cases and assumptions) is in [`requirement.md`](requirement.md).

---

## 1. Setup

**Prerequisites**

| Tool | Version | Check |
|------|---------|-------|
| JDK  | 21 or newer (the build targets Java 21; verified on Temurin 25.0.5.1) | `java -version` |
| Maven | 3.9+ (verified on 3.9.16) | `mvn -version` |
| Network access | only for running the app and the live tests | |
| Postman (optional) | any recent version, or Newman | |

**Get the code and build it**

```bash
git clone <repository-url>
cd loblaws-backend-accessment
mvn clean verify
```

No credentials, API keys or environment variables are needed, because the API is public.

---

## 2. Execution commands

| Purpose | Command |
|---------|---------|
| Build, run the unit tests, enforce 100% line and branch coverage | `mvn clean verify` |
| Unit tests only | `mvn test` |
| One test class | `mvn test -Dtest=AuthorHistoryServiceTest` |
| Live API smoke tests (needs network) | `mvn test -Plive` |
| Run the app for an author | `mvn -q compile exec:java -Dexec.args="epaga"` |
| Open the coverage report | `open target/site/jacoco/index.html` (macOS) |

**Example run**

```text
$ mvn -q compile exec:java -Dexec.args="epaga"
Java developer / team leader at inetsoftware.de by day<p>iOS developer by night<p>http://www.mindscopeapp.com...
A Message to Our Customers
“Was isolated from 1999 to 2006 with a 486. Built my own late 80s OS”
Apple’s declining software quality
```

The output is one history entry per line. An unknown author prints nothing. A blank author fails with `IllegalArgumentException: author must not be blank`.

**Using the code as a library**

```java
var service = new AuthorHistoryService(new HackerRankArticleClient(HackerRankArticleClient.DEFAULT_BASE_URI));
List<String> history = service.getAuthorHistory("epaga");
```

---

## 3. Build, test and coverage results

These are the results of `mvn clean verify` (JDK 25.0.5.1, Maven 3.9.16):

| Test class | Tests | Result |
|------------|-------|--------|
| `AuthorHistoryServiceTest` | 32 | pass |
| `HackerRankArticleClientTest` | 17 | pass |
| **Total (default build)** | **49** | **0 failures, 0 errors, 0 skipped** |
| `LiveApiTest` (`-Plive`, real API) | 5 | pass |

JaCoCo, with `Main` excluded:

| Class | Lines | Branches |
|-------|-------|----------|
| `AuthorHistoryService` | 100% | 100% |
| `Paginator` | 100% | 100% |
| `HackerRankArticleClient` | 100% | 100% |
| `Page` | 100% | 100% |
| `ApiException`, `User`, `Article` | 100% | n/a |
| **Total** | **100%** | **100%** |

The build fails if either value drops below 100% (`jacoco:check`).

---

## 4. Project structure and design

```text
src/main/java/com/loblaws/authorhistory/
  AuthorHistoryService.java     business rules (about, title -> story_title -> skip, validation)
  Paginator.java                fetches page 1, then pages 2..total_pages (shared by both endpoints)
  ArticleSource.java            interface the service depends on (dependency inversion)
  HackerRankArticleClient.java  ArticleSource using java.net.http.HttpClient + Jackson
  Page.java, User.java, Article.java   records mapping only the JSON fields that are needed
  ApiException.java             single unchecked exception for upstream failures
  Main.java                     CLI wiring only (excluded from coverage)
src/test/java/com/loblaws/authorhistory/
  AuthorHistoryServiceTest.java     service rules, using FakeArticleSource (in-memory)
  HackerRankArticleClientTest.java  HTTP/JSON/errors, using StubServer (local JDK HttpServer)
  LiveApiTest.java                  @Tag("live"), real API, excluded by default
postman/
  author-history.postman_collection.json
```

- **Runtime dependency:** Jackson databind only. HTTP uses the JDK's own `HttpClient`.
- **Test dependency:** JUnit 5 only. The stub server uses the JDK's built-in `com.sun.net.httpserver`.
- **No unit test calls the real API.**
- **Error handling:** every upstream failure becomes an `ApiException` that carries the URL. That covers non-2xx statuses, I/O errors, timeouts and malformed JSON. An interrupted request restores the thread's interrupt flag.
- **Timeouts:** 10 s for connecting and 10 s per request.

---

## 5. API validation

### 5.1 Postman collection

To use it:

1. In Postman, import `postman/author-history.postman_collection.json`. The `baseUrl` variable defaults to `https://jsonmock.hackerrank.com/api`.
2. Run the collection.

With Newman installed instead:

```bash
newman run postman/author-history.postman_collection.json
```

| Folder | Request | What it checks |
|--------|---------|----------------|
| article_users | epaga | `about` present (FR-2/FR-3) |
| article_users | saintamh | `about` is `""`, so it is skipped (FR-3) |
| article_users | unknown author | `total=0`, `total_pages=0`, `data=[]` |
| articles | epaga | 3 titled articles on 1 page (FR-4/FR-5) |
| articles | coloneltcb page 1 | `total=14`, `total_pages=2` (FR-8) |
| articles | coloneltcb page 2 | 4 records. The first has `title=null` and a `story_title` (FR-6) |
| articles | coloneltcb page 3 | beyond `total_pages`, so `data=[]` |
| articles | WisNorCan | one record falls back to `story_title`, and one has `title=""` with `story_title=null` (FR-7) |
| articles | unknown author | `total=0`, `total_pages=0` |
| articles | URL-encoded author | an encoded `&` stays inside the value (FR-10) |
| errors | unknown endpoint | returns a non-2xx status (the client throws `ApiException`) |

Every request except "unknown endpoint" also checks that the status is 200 and that the paging envelope (`page`, `per_page`, `total`, `total_pages`, `data`) is present.

### 5.2 Live results (verified against the real API)

| Author | API data | `getAuthorHistory` result |
|--------|----------|---------------------------|
| `epaga` | 1 user, 3 articles, 1 page | 4 entries: `about` + 3 titles |
| `coloneltcb` | 14 articles, 2 pages, 1 with `title=null` | 15 entries: `about` + 10 from page 1 + 4 from page 2, including the `story_title` fallback |
| `WisNorCan` | 2 articles: (`null`, "Switch from Chrome to Firefox") and (`""`, `null`) | `["bayesian optimist", "Switch from Chrome to Firefox"]` |
| `saintamh` | `about=""`, 2 articles | the 2 titles only |
| `nobody_xyz_123` | empty envelopes | `[]` |

These cases are automated in `LiveApiTest` (`mvn test -Plive`).

**API behaviour observed during validation**

- Author and username matching is exact but case-insensitive. `EPAGA` matches `epaga`, and `epag` matches nothing.
- `+` and `%20` are both decoded as a space.
- A page beyond `total_pages` returns `200` with `data: []`.
- `page=0` returns `null` paging fields. The client never requests page 0.
- An unknown path returns `400`.

---

## 6. AI tools used

- **Kiro IDE** (AI coding assistant), running the **Claude Opus 5.5** model. I used it to:
  - extract the take-home document and draft `requirement.md`
  - drive the incremental TDD. For each requirement or edge case it wrote a failing test and ran it to show the expected failure (RED). It then wrote the minimum code and ran the tests (GREEN), then refactored and re-ran every test. I reviewed each RED and GREEN step for the main functional requirements before the next step started. The later edge cases ran as one batch at my request, with every step's output still shown.
  - probe the live API, write `LiveApiTest` and the Postman collection, and draft this README
- **No other AI tools were used.**
- **Choices I reviewed:** dependency versions, the build configuration, and the assumptions below.

---

## 7. Assumptions

These are taken from `requirement.md`, section "Assumptions".

1. "Create an HTTP GET method" means a Java method that makes HTTP GET calls. It does not mean a REST endpoint exposed by this project. `Main` is a thin CLI around it.
2. "Empty" includes whitespace-only strings, which are skipped. Values that are kept are returned unchanged: no trimming and no HTML stripping (`<p>` stays).
3. Pagination is applied to both endpoints by one shared helper. `article_users` normally has a single page.
4. If `article_users` returns several records, each non-empty `about` is added in order.
5. Pages are 1-based. Only `total_pages` from page 1 decides how many pages to fetch.
6. The order is `about` first, then titles in API order, page by page. Duplicates are kept.
7. Any upstream failure fails the whole call with `ApiException`. No partial history is returned.
8. A null or blank author throws `IllegalArgumentException` before any HTTP call. Other author values are sent URL-encoded.
9. The returned list is unmodifiable.

---

## 8. Known limitations

- Pages are fetched one at a time, so latency grows with `total_pages`.
- There are no retries, backoff or rate-limit handling. A temporary upstream failure fails the call.
- There is no caching. Each call queries the API again.
- The 10 s timeout is not tested directly. A timeout surfaces as an `IOException`, which takes the same `ApiException` path that the network-failure test covers.
- If upstream data changes between page requests, the results may be inconsistent.
- The whole history is held in memory.
- `data` arrays that contain JSON `null` entries are not handled. The API was not seen to return them.
- `LiveApiTest` and the Postman collection depend on the current contents of the mock dataset.
- The Postman collection was validated by replaying each request and checking its expected values with a script. It was not run in Postman or Newman, because neither was installed on the development machine.
- The git history does not show the individual red, green and refactor commits.
