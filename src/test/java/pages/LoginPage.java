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
        loginAs("standard_user", "secret_pass");
        page.waitForURL("**/shop.html");
        return new ShopPage(page);
    }
}
