package tests.ui;

import framework.BrowserTestBase;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import pages.LoginPage;
import pages.ShopPage;

import java.util.regex.Pattern;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

class LoginTest extends BrowserTestBase {

    @Test
    @DisplayName("valid user lands on the product page")
    void validLogin() {
        ShopPage shop = new LoginPage(page).open().loginAsStandardUser();
        assertThat(page).hasURL(Pattern.compile(".*/shop\\.html$"));
        assertThat(shop.product(1)).containsText("Mechanical Keyboard");
        assertThat(shop.cartCount).hasText("0");
    }

    @ParameterizedTest(name = "[{index}] user=''{0}'' -> {2}")
    @CsvSource(delimiter = '|', value = {
            "standard_user | wrong_pass  | Invalid username or password",
            "nobody        | secret_pass | Invalid username or password",
            "locked_user   | secret_pass | This account is locked",
            "''            | ''          | Invalid username or password",
    })
    void invalidLoginShowsError(String user, String pass, String message) {
        LoginPage login = new LoginPage(page).open();
        login.loginAs(user, pass);
        assertThat(login.error).isVisible();
        assertThat(login.error).hasText(message);
        assertThat(page).hasURL(Pattern.compile(".*/$"));
    }

    @Test
    @DisplayName("shop page redirects to sign-in without a session")
    void authGuard() {
        page.navigate("/shop.html");
        assertThat(page).hasURL(Pattern.compile(".*/$"));
    }

    @Test
    @DisplayName("sign out clears the session")
    void signOut() {
        new LoginPage(page).open().loginAsStandardUser().signOut();
        assertThat(page).hasURL(Pattern.compile(".*/$"));
        page.navigate("/shop.html");
        assertThat(page).hasURL(Pattern.compile(".*/$"));
    }
}
