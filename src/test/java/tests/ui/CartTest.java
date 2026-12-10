package tests.ui;

import framework.ApiClient;
import framework.BrowserTestBase;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import pages.LoginPage;
import pages.ShopPage;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

class CartTest extends BrowserTestBase {

    @Test
    @DisplayName("adding products updates badge, lines and total")
    void addProducts() {
        ShopPage shop = new LoginPage(page).open().loginAsStandardUser();
        shop.add(1).add(2).add(1);
        assertThat(shop.cartCount).hasText("3");
        assertThat(shop.cartItem(1).locator(".qty")).hasText("2");
        assertThat(shop.cartItem(1).locator(".line")).hasText("$99.98");
        assertThat(shop.cartTotal).hasText("$125.97");
    }

    @Test
    @DisplayName("removing a line recalculates the total")
    void removeProduct() {
        ShopPage shop = new LoginPage(page).open().loginAsStandardUser();
        shop.add(3).add(4);
        assertThat(shop.cartTotal).hasText("$169.98");
        shop.remove(3);
        assertThat(shop.cartItem(3)).hasCount(0);
        assertThat(shop.cartTotal).hasText("$39.99");
        assertThat(shop.cartCount).hasText("1");
    }

    @Test
    @DisplayName("quantity limit of 10 per product is enforced in the UI")
    void quantityLimit() {
        ShopPage shop = new LoginPage(page).open().loginAsStandardUser();
        for (int i = 0; i < 10; i++) {
            shop.add(2);
            assertThat(shop.cartCount).hasText(String.valueOf(i + 1));
        }
        shop.add(2);
        assertThat(shop.cartError).hasText("qty must be 1..10 per product");
        assertThat(shop.cartCount).hasText("10");
    }

    @Test
    @DisplayName("cart seeded through the API is rendered in the UI (API setup, UI assert)")
    void apiSeededCart() {
        String token = ApiClient.loginStandardUser();
        ApiClient.addToCart(token, 1, 2);
        ApiClient.addToCart(token, 4, 1);
        context.addInitScript("localStorage.setItem('token', '" + token + "')");

        ShopPage shop = new ShopPage(page).open();
        assertThat(shop.cartCount).hasText("3");
        assertThat(shop.cartTotal).hasText("$139.97");
    }
}
