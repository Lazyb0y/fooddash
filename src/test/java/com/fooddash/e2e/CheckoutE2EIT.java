package com.fooddash.e2e;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

import com.fooddash.TestcontainersConfiguration;
import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.Tracing;
import com.microsoft.playwright.options.AriaRole;
import java.nio.file.Paths;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInfo;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;

/**
 * End to end: FoodDash runs on a random port with MySQL in Testcontainers, and a real Chromium,
 * driven by Playwright, orders through the pages as a customer would. Run with ./mvnw verify -Pe2e.
 * Each test saves a trace in target/playwright-traces/: open it at trace.playwright.dev.
 */
@Tag("e2e")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class CheckoutE2EIT {

  static Playwright playwright;
  static Browser browser;

  @LocalServerPort int port;
  BrowserContext context;
  Page page;

  @BeforeAll
  static void launchBrowser() {
    playwright = Playwright.create();
    browser = playwright.chromium().launch();
  }

  @AfterAll
  static void closeBrowser() {
    playwright.close();
  }

  @BeforeEach
  void openPage() {
    context = browser.newContext();
    context.tracing().start(new Tracing.StartOptions().setScreenshots(true).setSnapshots(true));
    page = context.newPage();
  }

  @AfterEach
  void savePage(TestInfo test) {
    String name = test.getTestMethod().orElseThrow().getName();
    context
        .tracing()
        .stop(
            new Tracing.StopOptions()
                .setPath(Paths.get("target/playwright-traces", name + ".zip")));
    context.close();
  }

  @Test
  void customer_ordersFromTheMenuAndSeesTheTotal() {
    page.navigate("http://localhost:" + port + "/");
    page.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Dhanmondi Kacchi House"))
        .click();

    page.getByLabel("Kacchi Biryani").fill("1");
    page.getByLabel("Address").fill("House 12, Road 5");
    page.getByLabel("Area").fill("Dhanmondi");
    page.getByLabel("Phone").fill("+8801712345678");
    page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Place order")).click();

    assertThat(
            page.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions().setName("Order placed")))
        .isVisible();
    assertThat(page.locator(".total")).hasText("৳380.00");
  }

  @Test
  void customer_seesWhyAnOrderCannotBeDelivered() {
    page.navigate("http://localhost:" + port + "/");
    page.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Dhanmondi Kacchi House"))
        .click();

    page.getByLabel("Kacchi Biryani").fill("1");
    page.getByLabel("Address").fill("Sector 7");
    page.getByLabel("Area").fill("Uttara");
    page.getByLabel("Phone").fill("+8801712345678");
    page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Place order")).click();

    assertThat(page.getByRole(AriaRole.ALERT)).containsText("this address is 17.5 km away");
    assertThat(page.getByLabel("Area")).hasValue("Uttara");
  }
}
