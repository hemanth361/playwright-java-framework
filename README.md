# playwright-java-framework

UI + API test automation framework in **Java 21**: Playwright for Java, JUnit 5, REST Assured, AssertJ, JSON Schema contract checks. It tests a small demo shop (static UI + JSON API) that the suite starts in-process on a random port, so it runs anywhere with no external site.

![Tests](https://github.com/hemanth361/playwright-java-framework/actions/workflows/ci.yml/badge.svg)

## Highlights

- **Page Object Model** with role/label/test-id locators and web-first assertions (no sleeps).
- **API tests with REST Assured**: auth (200/401/403/400/405), cart rules (accumulation, 1..10 quantity limit, 404 for unknown product, delete, session isolation), and **JSON Schema** contracts for `/api/products` and `/api/cart`.
- **Hybrid tests**: seed state through the API, then assert in the browser (fast, stable setup).
- **Parallel**: JUnit 5 runs test classes concurrently; each class owns one browser, each test gets a fresh isolated context.
- **Traces on failure**: a Playwright trace is saved to `target/traces/` only for failing tests and uploaded as a CI artifact.
- **Cross-browser CI**: GitHub Actions matrix over Chromium, Firefox and WebKit, with a pass/fail summary per browser.
- **Flake fixes, not retries**: UI actions wait on the API response they trigger, so rapid clicks and WebKit navigation timing can't race.

## Bugs the suite caught

- **Stale cart render (app bug).** On a cold page, clicking "Add to cart" before the initial `GET /api/cart` returned let that older, empty response overwrite the new count. Seen once in 12 cross-browser CI jobs. Fixed in the app with a request sequence number so out-of-order responses are dropped; `CartTest.quantityLimit` covers it.
- **WebKit login timing (test bug).** Waiting for a navigation event after sign-in occasionally timed out on WebKit. The page object now waits on the `/api/login` response and polls the URL.

## Layout

```
src/main/java/demo/ShopServer.java     app under test (JDK HttpServer + Jackson)
src/main/resources/static/             its UI
src/test/java/framework/               TestApp, BrowserFactory, BrowserTestBase, ApiClient
src/test/java/pages/                   LoginPage, ShopPage
src/test/java/tests/ui/                LoginTest, CartTest
src/test/java/tests/api/               AuthApiTest, ProductsApiTest, CartApiTest
src/test/resources/schemas/            JSON Schemas
```

## Run

```bash
mvn -q exec:java -Dexec.mainClass=com.microsoft.playwright.CLI -Dexec.args="install chromium"
mvn test                                # chromium, headless
mvn test -Dbrowser=firefox -Dheadless=false
mvn test -DbaseUrl=http://localhost:8080   # point at an already-running instance
```
