package banking;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.openqa.selenium.By;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Section C — Automated UI Testing with Selenium WebDriver (Headless Chrome).
 *
 * Exercises the 3-page Banking Web GUI ({@code login.html}, {@code dashboard.html},
 * {@code admin.html}) end-to-end against a live embedded {@link BankingServer} and
 * captures UI evidence screenshots into {@code docs/screenshots/}.
 */
@Tag("ui")
@DisplayName("Section C: Selenium WebDriver Automated UI Suite")
class SeleniumUITest {

    private static final Path SCREENSHOT_DIR = Path.of("docs", "screenshots");
    private static WebDriver driver;
    private static WebDriverWait wait;

    private BankingServer server;
    private String baseUrl;

    @BeforeAll
    static void initBrowser() throws IOException {
        Files.createDirectories(SCREENSHOT_DIR);
        ChromeOptions options = new ChromeOptions();
        options.addArguments("--headless=new");
        options.addArguments("--window-size=1280,1150");
        options.addArguments("--disable-gpu");
        options.addArguments("--no-sandbox");
        options.addArguments("--disable-dev-shm-usage");
        driver = new ChromeDriver(options);
        wait = new WebDriverWait(driver, Duration.ofSeconds(10));
    }

    @AfterAll
    static void quitBrowser() {
        if (driver != null) {
            driver.quit();
        }
    }

    @BeforeEach
    void startServer() throws IOException {
        server = new BankingServer();
        server.start(0);
        baseUrl = "http://localhost:" + server.getPort();
    }

    @AfterEach
    void stopServer() {
        if (server != null) {
            server.stop();
        }
    }

    private void saveScreenshot(String fileName) throws IOException {
        byte[] png = ((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES);
        Files.write(SCREENSHOT_DIR.resolve(fileName), png);
    }

    // =========================================================================
    // 1. Login Page UI Tests (UI-01..UI-08)
    // =========================================================================
    @Nested
    @DisplayName("Login Page (login.html) Validation & Routing")
    class LoginPageTests {

        @ParameterizedTest(name = "{0}: clientId=''{1}'', pass=''{2}'', role=''{3}'' -> ''{4}''")
        @CsvSource(nullValues = "NULL", value = {
            "UI-01, '',        pass1234,  Client,        Client ID cannot be blank.",
            "UI-02, ACC-100,   pass1234,  Client,        Invalid format. Expected format: ACC-XXXX.",
            "UI-03, ACC-1001,  ab1,       Client,        Password must be at least 4 characters long.",
            "UI-04, ACC-1001,  abcd12345, Client,        Password cannot exceed 8 characters.",
            "UI-05, ACC-1001,  ab12@,     Client,        Password must contain alphanumeric characters only.",
            "UI-06, ACC-1001,  pass1234,  NULL,          Please select a user role."
        })
        void loginValidationErrorsRenderExactMessageAndBlockNavigation(
                String tcId, String clientId, String password, String role, String expectedError) throws IOException {
            driver.get(baseUrl + "/login.html");

            WebElement idInput = wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("clientId")));
            idInput.clear();
            if (clientId != null && !clientId.isEmpty()) {
                idInput.sendKeys(clientId);
            }

            WebElement passInput = driver.findElement(By.id("password"));
            passInput.clear();
            passInput.sendKeys(password);

            if ("Client".equals(role)) {
                driver.findElement(By.id("roleClient")).click();
            } else if ("Administrator".equals(role)) {
                driver.findElement(By.id("roleAdmin")).click();
            }

            driver.findElement(By.id("loginBtn")).click();

            WebElement errorBox = wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("errorMsg")));
            assertEquals(expectedError, errorBox.getText().trim(), tcId + " error message mismatch");
            assertTrue(driver.getCurrentUrl().contains("login.html"), tcId + " must stay on login.html");

            if ("UI-02".equals(tcId)) {
                saveScreenshot("01-login-validation-error.png");
            }
        }

        @Test
        @DisplayName("UI-07: Valid Client login routes to dashboard.html?account=ACC-1001")
        void validClientLoginRoutesToDashboard() {
            driver.get(baseUrl + "/login.html");
            wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("clientId"))).sendKeys("ACC-1001");
            driver.findElement(By.id("password")).sendKeys("pass1234");
            driver.findElement(By.id("roleClient")).click();
            driver.findElement(By.id("loginBtn")).click();

            wait.until(ExpectedConditions.urlContains("/dashboard.html?account=ACC-1001"));
            assertTrue(driver.getCurrentUrl().contains("/dashboard.html?account=ACC-1001"));
        }

        @Test
        @DisplayName("UI-08: Valid Administrator login routes to admin.html")
        void validAdminLoginRoutesToAdminConsole() {
            driver.get(baseUrl + "/login.html");
            wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("clientId"))).sendKeys("ACC-1001");
            driver.findElement(By.id("password")).sendKeys("adm1");
            driver.findElement(By.id("roleAdmin")).click();
            driver.findElement(By.id("loginBtn")).click();

            wait.until(ExpectedConditions.urlContains("/admin.html"));
            assertTrue(driver.getCurrentUrl().contains("/admin.html"));
        }
    }

    // =========================================================================
    // 2. Client Dashboard UI Tests (UI-09..UI-14)
    // =========================================================================
    @Nested
    @DisplayName("Client Dashboard (dashboard.html) State Styling, Disabling & Transactions")
    class DashboardPageTests {

        @Test
        @DisplayName("UI-09: Verified account displays green badge, all buttons enabled, and live deposit update")
        void verifiedDashboardStateAndDepositFlow() throws IOException {
            driver.get(baseUrl + "/dashboard.html?account=ACC-1001");

            WebElement badge = wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("statusBadge")));
            wait.until(ExpectedConditions.textToBe(By.id("statusBadge"), "Verified"));

            assertTrue(badge.getAttribute("class").contains("status-verified"));
            assertEquals("rgba(220, 252, 231, 1)", badge.getCssValue("background-color"));

            assertTrue(driver.findElement(By.id("depositBtn")).isEnabled());
            assertTrue(driver.findElement(By.id("withdrawBtn")).isEnabled());
            assertTrue(driver.findElement(By.id("transferBtn")).isEnabled());
            assertTrue(driver.findElement(By.id("viewStatementBtn")).isEnabled());

            assertEquals("$1,500.00", driver.findElement(By.id("accountBalance")).getText());

            driver.findElement(By.id("amountInput")).sendKeys("250");
            driver.findElement(By.id("depositBtn")).click();

            wait.until(ExpectedConditions.textToBe(By.id("accountBalance"), "$1,750.00"));
            WebElement toast = wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("notificationBox")));
            assertEquals("Deposit successful", toast.getText().trim());

            saveScreenshot("02-dashboard-verified.png");
        }

        @Test
        @DisplayName("UI-10: Suspended account displays orange badge and disables Withdraw & Transfer")
        void suspendedDashboardDisablesWithdrawAndTransfer() throws IOException {
            driver.get(baseUrl + "/dashboard.html?account=ACC-1003");

            WebElement badge = wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("statusBadge")));
            wait.until(ExpectedConditions.textToBe(By.id("statusBadge"), "Suspended"));

            assertTrue(badge.getAttribute("class").contains("status-suspended"));
            assertEquals("rgba(255, 237, 213, 1)", badge.getCssValue("background-color"));

            assertFalse(driver.findElement(By.id("withdrawBtn")).isEnabled(), "Withdraw must be disabled on Suspended");
            assertFalse(driver.findElement(By.id("transferBtn")).isEnabled(), "Transfer must be disabled on Suspended");
            assertTrue(driver.findElement(By.id("viewStatementBtn")).isEnabled(), "View Statement remains enabled");

            saveScreenshot("03-dashboard-suspended.png");
        }

        @Test
        @DisplayName("UI-11: Closed account displays red badge and disables all transaction buttons")
        void closedDashboardDisablesAllTransactionButtons() throws IOException {
            driver.get(baseUrl + "/dashboard.html?account=ACC-1004");

            WebElement badge = wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("statusBadge")));
            wait.until(ExpectedConditions.textToBe(By.id("statusBadge"), "Closed"));

            assertTrue(badge.getAttribute("class").contains("status-closed"));
            assertEquals("rgba(254, 226, 226, 1)", badge.getCssValue("background-color"));

            assertFalse(driver.findElement(By.id("depositBtn")).isEnabled(), "Deposit must be disabled on Closed");
            assertFalse(driver.findElement(By.id("withdrawBtn")).isEnabled(), "Withdraw must be disabled on Closed");
            assertFalse(driver.findElement(By.id("transferBtn")).isEnabled(), "Transfer must be disabled on Closed");

            saveScreenshot("04-dashboard-closed.png");
        }

        @Test
        @DisplayName("UI-12: Unverified account disables all transaction buttons")
        void unverifiedDashboardDisablesAllButtons() {
            driver.get(baseUrl + "/dashboard.html?account=ACC-1002");
            wait.until(ExpectedConditions.textToBe(By.id("statusBadge"), "Unverified"));

            assertFalse(driver.findElement(By.id("depositBtn")).isEnabled());
            assertFalse(driver.findElement(By.id("withdrawBtn")).isEnabled());
            assertFalse(driver.findElement(By.id("transferBtn")).isEnabled());
            assertFalse(driver.findElement(By.id("viewStatementBtn")).isEnabled());
        }

        @ParameterizedTest(name = "{0}: amount=''{1}'' -> inline error ''{2}''")
        @CsvSource({
            "UI-13a, -50,  Amount must be greater than zero.",
            "UI-13b, 0,    Amount must be greater than zero.",
            "UI-13c, abc,  Amount must be a valid numeric value."
        })
        void inlineValidationRejectsInvalidAmounts(String tcId, String input, String expectedError) throws IOException {
            driver.get(baseUrl + "/dashboard.html?account=ACC-1001");
            wait.until(ExpectedConditions.textToBe(By.id("statusBadge"), "Verified"));

            WebElement amountInput = driver.findElement(By.id("amountInput"));
            amountInput.clear();
            amountInput.sendKeys(input);
            driver.findElement(By.id("depositBtn")).click();

            WebElement inlineError = wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("inlineError")));
            assertEquals(expectedError, inlineError.getText().trim(), tcId + " inline error mismatch");
            assertEquals("$1,500.00", driver.findElement(By.id("accountBalance")).getText());

            if ("UI-13c".equals(tcId)) {
                saveScreenshot("05-dashboard-inline-validation.png");
            }
        }
    }

    // =========================================================================
    // 3. Admin Console UI Tests (UI-15..UI-16)
    // =========================================================================
    @Nested
    @DisplayName("Admin Console (admin.html) Transitions, Audit Log & Cross-Page Sync")
    class AdminPageTests {

        @Test
        @DisplayName("UI-15: Clicking Suspend updates row badge, appends Audit Log, and locks Client Dashboard")
        void adminSuspendUpdatesRowAuditLogAndLocksClientDashboard() throws IOException {
            driver.get(baseUrl + "/admin.html");

            By acc1BadgeLocator = By.cssSelector("[data-status-badge='ACC-1001']");
            wait.until(ExpectedConditions.textToBe(acc1BadgeLocator, "Verified"));

            WebElement suspendBtn = driver.findElement(
                    By.cssSelector("button[data-account='ACC-1001'][data-trigger='Violation']"));
            assertTrue(suspendBtn.isEnabled());
            suspendBtn.click();

            wait.until(ExpectedConditions.textToBe(acc1BadgeLocator, "Suspended"));

            WebElement auditBody = driver.findElement(By.id("auditLogBody"));
            assertTrue(auditBody.getText().contains("ACC-1001"));
            assertTrue(auditBody.getText().contains("Violation"));
            assertTrue(auditBody.getText().contains("Verified"));
            assertTrue(auditBody.getText().contains("Suspended"));

            saveScreenshot("06-admin-console-audit-log.png");

            // Navigate to ACC-1001 client dashboard and verify immediate lockout
            driver.get(baseUrl + "/dashboard.html?account=ACC-1001");
            wait.until(ExpectedConditions.textToBe(By.id("statusBadge"), "Suspended"));
            assertFalse(driver.findElement(By.id("withdrawBtn")).isEnabled());
            assertFalse(driver.findElement(By.id("transferBtn")).isEnabled());
        }

        @Test
        @DisplayName("UI-16: Illegal transition buttons (e.g., Appeal on Closed ACC-1004) are disabled")
        void illegalTransitionButtonsAreDisabledInAdminTable() {
            driver.get(baseUrl + "/admin.html");
            wait.until(ExpectedConditions.textToBe(By.cssSelector("[data-status-badge='ACC-1004']"), "Closed"));

            // Closed account ACC-1004 must have ALL 5 action buttons disabled
            for (String trigger : AccountLifecycleManager.ALL_ADMIN_TRIGGERS) {
                WebElement btn = driver.findElement(
                        By.cssSelector("button[data-account='ACC-1004'][data-trigger='" + trigger + "']"));
                assertFalse(btn.isEnabled(), "Closed account must disable " + trigger);
            }

            // Verified account ACC-1001 must disable Verify, Reject, Appeal; enable Suspend, Close
            assertFalse(driver.findElement(By.cssSelector("button[data-account='ACC-1001'][data-trigger='AdminVerify']")).isEnabled());
            assertFalse(driver.findElement(By.cssSelector("button[data-account='ACC-1001'][data-trigger='AdminReject']")).isEnabled());
            assertFalse(driver.findElement(By.cssSelector("button[data-account='ACC-1001'][data-trigger='Appeal']")).isEnabled());
            assertTrue(driver.findElement(By.cssSelector("button[data-account='ACC-1001'][data-trigger='Violation']")).isEnabled());
            assertTrue(driver.findElement(By.cssSelector("button[data-account='ACC-1001'][data-trigger='AdminClose']")).isEnabled());
        }
    }
}
