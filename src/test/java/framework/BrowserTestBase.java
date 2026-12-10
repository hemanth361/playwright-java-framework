package framework;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.Tracing;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.TestInfo;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.extension.AfterTestExecutionCallback;
import org.junit.jupiter.api.extension.RegisterExtension;

import java.nio.file.Paths;

/**
 * One Playwright + browser per test class (classes run in parallel), a fresh isolated
 * BrowserContext per test, and a Playwright trace saved to target/traces only when a test fails.
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public abstract class BrowserTestBase {
    protected Playwright playwright;
    protected Browser browser;
    protected BrowserContext context;
    protected Page page;
    private boolean failed;

    @RegisterExtension
    final AfterTestExecutionCallback failureWatcher =
            ctx -> failed = ctx.getExecutionException().isPresent();

    @BeforeAll
    void launchBrowser() {
        playwright = Playwright.create();
        browser = BrowserFactory.launch(playwright);
    }

    @BeforeEach
    void newContext() {
        failed = false;
        context = browser.newContext(new Browser.NewContextOptions().setBaseURL(TestApp.baseUrl()));
        context.tracing().start(new Tracing.StartOptions().setScreenshots(true).setSnapshots(true));
        page = context.newPage();
    }

    @AfterEach
    void closeContext(TestInfo info) {
        if (failed) {
            String name = info.getTestClass().map(Class::getSimpleName).orElse("test") + "-"
                    + info.getDisplayName().replaceAll("[^A-Za-z0-9_-]", "_");
            context.tracing().stop(new Tracing.StopOptions()
                    .setPath(Paths.get("target", "traces", name + ".zip")));
        } else {
            context.tracing().stop();
        }
        context.close();
    }

    @AfterAll
    void closeBrowser() {
        browser.close();
        playwright.close();
    }
}
