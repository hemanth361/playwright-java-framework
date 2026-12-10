package pages;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

public class LoginPage {
    private final Page page;
    private final Locator username;
    private final Locator password;
    private final Locator submit;
    public final Locator error;

    public LoginPage(Page page) {
        this.page = page;
        this.username = page.getByLabel("Username");
        this.password = page.getByLabel("Password");
        this.submit = page.getByRole(com.microsoft.playwright.options.AriaRole.BUTTON,
                new Page.GetByRoleOptions().setName("Sign in"));
        this.error = page.getByRole(com.microsoft.playwright.options.AriaRole.ALERT);
    }

    public LoginPage open() {
        page.navigate("/");
        return this;
    }

    public void loginAs(String user, String pass) {
        username.fill(user);
        password.fill(pass);
        submit.click();
    }

    public ShopPage loginAsStandardUser() {
        username.fill("standard_user");
        password.fill("secret_pass");
        // Wait on the login API, then poll the URL: steadier on WebKit than waiting for a load event.
        com.microsoft.playwright.Response res =
                page.waitForResponse(r -> r.url().endsWith("/api/login"), submit::click);
        if (res.status() != 200) {
            throw new AssertionError("login API returned " + res.status());
        }
        com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat(page)
                .hasURL(java.util.regex.Pattern.compile(".*/shop\\.html$"));
        return new ShopPage(page);
    }
}
