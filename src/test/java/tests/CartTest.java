package tests;

import org.openqa.selenium.*;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.annotations.AfterTest;
import org.testng.annotations.BeforeTest;
import org.testng.annotations.Test;
import org.openqa.selenium.NoAlertPresentException;

import java.time.Duration;
import java.util.List;

public class CartTest {

    WebDriver driver;
    WebDriverWait wait;
    JavascriptExecutor js;

    // Fixed product URL — avoids carousel rotation flakiness

    private static final String PRODUCT_URL =
            "http://www.periplus.com/p/9781805336297/strange-buildings";
    private static final String CART_URL =
            "https://www.periplus.com/checkout/cart";

    @BeforeTest
    public void setUp() {
        System.setProperty("webdriver.chrome.driver",
                "C:\\webdriver\\chromedriver-win64\\chromedriver.exe");
        driver = new ChromeDriver();
        driver.manage().window().maximize();
        wait = new WebDriverWait(driver, Duration.ofSeconds(20));
        js = (JavascriptExecutor) driver;
    }

    private void login() throws InterruptedException {
        driver.get("https://www.periplus.com/account/Login");

        wait.until(ExpectedConditions.elementToBeClickable(By.name("email")))
                .sendKeys("euphoriaznz@gmail.com");

        wait.until(ExpectedConditions.elementToBeClickable(By.id("ps")))
                .sendKeys("!password123");

        wait.until(ExpectedConditions.elementToBeClickable(By.id("button-login")))
                .click();

        wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.xpath("//span[@class='nav-button-title' and contains(., 'Hi')]")
        ));
        System.out.println("✅ Login successful");
    }


    //add fixed product to cart
    private void addProductToCart() throws InterruptedException {
        driver.get(PRODUCT_URL);

        WebElement addToCartBtn = wait.until(
                ExpectedConditions.presenceOfElementLocated(
                        By.cssSelector("button.btn-add-to-cart")));

        js.executeScript("arguments[0].scrollIntoView({block: 'center'});", addToCartBtn);
        Thread.sleep(500);
        js.executeScript("arguments[0].click();", addToCartBtn);
        Thread.sleep(1500);
        System.out.println("✅ Product added to cart");
    }


    // TC-CART-001: Add first product to cart
    @Test
    public void TC_CART_001_addProductToCart() throws InterruptedException {
        login();
        addProductToCart();

        // Confirm added — navigate to cart and verify item exists
        driver.get(CART_URL);
        Thread.sleep(1500);

        List<WebElement> cartItems = driver.findElements(
                By.cssSelector("div.row-cart-product"));

        Assert.assertTrue(cartItems.size() > 0,
                "❌ TC-001 FAILED: Product was not added to cart!");

        System.out.println("✅ TC-001 PASSED: Product successfully added to cart!");
    }


    // TC-CART-002: Verify product appears in cart page
    @Test(dependsOnMethods = "TC_CART_001_addProductToCart")
    public void TC_CART_002_verifyProductInCart() throws InterruptedException {

        //already on cart page from TC-001
        driver.get(CART_URL);
        Thread.sleep(1500);

        wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.cssSelector("div.row-cart-product")));

        List<WebElement> cartItems = driver.findElements(
                By.cssSelector("div.row-cart-product"));

        Assert.assertTrue(cartItems.size() > 0,
                "❌ TC-002 FAILED: No products found in cart!");

        System.out.println("✅ TC-002 PASSED: Cart contains "
                + cartItems.size() + " product(s)");
    }


    // TC-CART-003: Increase product quantity with + button
    @Test(dependsOnMethods = "TC_CART_002_verifyProductInCart")
    public void TC_CART_003_increaseQuantity() throws InterruptedException {

        driver.get(CART_URL);
        Thread.sleep(1500);

        // Get quantity before to later check the final value
        WebElement qtyInput = wait.until(
                ExpectedConditions.visibilityOfElementLocated(
                        By.cssSelector("input.input-number")));

        int quantityBefore = Integer.parseInt(qtyInput.getAttribute("value"));
        System.out.println("🔢 TC-003: Quantity before: " + quantityBefore);

        // Extract product ID from name
        String nameAttr = qtyInput.getAttribute("name");
        String productId = nameAttr.replace("quantity[", "").replace("]", "");

        // Click + button
        WebElement plusBtn = wait.until(
                ExpectedConditions.elementToBeClickable(
                        By.cssSelector("button[name='plus[" + productId + "]']")));
        js.executeScript("arguments[0].click();", plusBtn);
        Thread.sleep(1500);

        // Re-fetch quantity after click
        int quantityAfter = Integer.parseInt(
                driver.findElement(By.cssSelector("input.input-number"))
                        .getAttribute("value"));
        System.out.println("🔢 TC-003: Quantity after: " + quantityAfter);

        Assert.assertEquals(quantityAfter, quantityBefore + 1,
                "❌ TC-003 FAILED: Quantity did not increase!");

        System.out.println("✅ TC-003 PASSED: Quantity increased from "
                + quantityBefore + " to " + quantityAfter);
    }


    // TC-CART-004: Remove product from cart
    @Test(dependsOnMethods = "TC_CART_003_increaseQuantity")
    public void TC_CART_004_removeProduct() throws InterruptedException {

        driver.get(CART_URL);
        Thread.sleep(1500);

        System.out.println("🗑️ TC-004: Removing all items from cart...");


        int maxAttempts = 10;
        int attempt = 0;

        while (attempt < maxAttempts) {
            List<WebElement> removeButtons = driver.findElements(
                    By.cssSelector("a.btn-cart-remove"));

            if (removeButtons.isEmpty()) break;

            System.out.println("🗑️ TC-004: Removing item " + (attempt + 1) + "...");

            // Get the href and navigate directly — more reliable than clicking
            String removeUrl = removeButtons.get(0).getAttribute("href");
            driver.get(removeUrl);

            // Wait for cart page to reload
            wait.until(ExpectedConditions.presenceOfElementLocated(
                    By.cssSelector("div.shopping-cart, div.container")));
            Thread.sleep(1500);

            attempt++;
        }

        // Verify cart is empty
        List<WebElement> remaining = driver.findElements(
                By.cssSelector("div.row-cart-product"));

        Assert.assertEquals(remaining.size(), 0,
                "❌ TC-004 FAILED: Products still in cart! Remaining: " + remaining.size());

        System.out.println("✅ TC-004 PASSED: All " + attempt + " product(s) removed from cart");
    }


    // TC-CART-005: Prevent quantity below minimum (1)
    @Test(dependsOnMethods = "TC_CART_004_removeProduct")
    public void TC_CART_005_preventBelowMinQuantity() throws InterruptedException {

        // TC-004 emptied the cart — add product again
        addProductToCart();

        // Go to cart
        driver.get(CART_URL);
        Thread.sleep(1500);

        // Get the quantity input
        WebElement qtyInput = wait.until(
                ExpectedConditions.visibilityOfElementLocated(
                        By.cssSelector("input.input-number")));

        // Set value to 0 via JS
        js.executeScript("arguments[0].value = '0';", qtyInput);

        // Trigger the onchange event directly
        js.executeScript("arguments[0].dispatchEvent(new Event('change'));", qtyInput);
        Thread.sleep(1000);

        // If no alert yet, also try triggering blur event
        try {
            Alert alert = driver.switchTo().alert();
            // Alert already present
            String alertText = alert.getText();
            System.out.println("⚠️ TC-005: Alert message: \"" + alertText + "\"");
            Assert.assertTrue(
                    alertText.toLowerCase().contains("minimum") ||
                            alertText.toLowerCase().contains("sorry"),
                    "❌ TC-005 FAILED: Unexpected alert: " + alertText
            );
            alert.accept();
            System.out.println("✅ TC-005 PASSED: Alert correctly appeared for qty = 0");

        } catch (NoAlertPresentException e1) {
            // Try blur event as fallback
            js.executeScript("arguments[0].dispatchEvent(new Event('blur'));", qtyInput);
            Thread.sleep(1000);

            try {
                Alert alert = wait.until(ExpectedConditions.alertIsPresent());
                String alertText = alert.getText();
                System.out.println("⚠️ TC-005: Alert message: \"" + alertText + "\"");
                Assert.assertTrue(
                        alertText.toLowerCase().contains("minimum") ||
                                alertText.toLowerCase().contains("sorry"),
                        "❌ TC-005 FAILED: Unexpected alert: " + alertText
                );
                alert.accept();
                System.out.println("✅ TC-005 PASSED: Alert correctly appeared for qty = 0");

            } catch (Exception e2) {
                Assert.fail("❌ TC-005 FAILED: No alert appeared! " + e2.getMessage());
            }
        }



    }


    @AfterTest
    public void tearDown() throws InterruptedException {
        System.out.println("\n══════════════════════════════════");
        System.out.println("All tests completed!");
        System.out.println("══════════════════════════════════");
        Thread.sleep(3000);
        if (driver != null) driver.quit();
    }
}