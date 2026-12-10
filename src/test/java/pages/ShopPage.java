package pages;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

public class ShopPage {
    private final Page page;
    public final Locator cartCount;
    public final Locator cartTotal;
    public final Locator cartError;

    public ShopPage(Page page) {
        this.page = page;
        this.cartCount = page.getByTestId("cart-count");
        this.cartTotal = page.getByTestId("cart-total");
        this.cartError = page.locator("#cart-error");
    }

    public ShopPage open() {
        page.navigate("/shop.html");
        return this;
    }

    public Locator product(int id) {
        return page.getByTestId("product-" + id);
    }

    public Locator cartItem(int id) {
        return page.getByTestId("cart-item-" + id);
    }

    /** Clicks "Add to cart" and waits for the cart API call, so rapid adds can't race. */
    public ShopPage add(int productId) {
        page.waitForResponse(r -> r.url().endsWith("/api/cart") && r.request().method().equals("POST"),
                () -> product(productId)
                        .getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Add to cart"))
                        .click());
        return this;
    }

    /** Removes a line and waits for the cart to be re-fetched. */
    public ShopPage remove(int productId) {
        page.waitForResponse(r -> r.url().endsWith("/api/cart") && r.request().method().equals("GET"),
                () -> cartItem(productId)
                        .getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Remove"))
                        .click());
        return this;
    }

    public void signOut() {
        page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Sign out")).click();
    }
}
