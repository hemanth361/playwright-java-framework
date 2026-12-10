package framework;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Playwright;

/** Picks the engine from -Dbrowser=chromium|firefox|webkit and -Dheadless=true|false. */
public final class BrowserFactory {
    private BrowserFactory() {}

    public static Browser launch(Playwright pw) {
        String name = System.getProperty("browser", "chromium").toLowerCase();
        boolean headless = Boolean.parseBoolean(System.getProperty("headless", "true"));
        BrowserType type = switch (name) {
            case "firefox" -> pw.firefox();
            case "webkit" -> pw.webkit();
            case "chromium" -> pw.chromium();
            default -> throw new IllegalArgumentException("Unknown browser: " + name);
        };
        return type.launch(new BrowserType.LaunchOptions().setHeadless(headless));
    }
}
