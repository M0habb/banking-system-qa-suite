package banking;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Part 2 — Full HTTP/JSON End-to-End Integration Tests for {@link BankingServer}.
 *
 * Exercises all 8 REST API endpoints defined in {@code docs/api-contract.md} over localhost
 * using Java 17's {@link HttpClient}.
 */
@DisplayName("Part 2 E2E Integration: BankingServer REST API")
class BankingServerIntegrationTest {

    private BankingServer server;
    private HttpClient http;
    private String baseUrl;

    @BeforeEach
    void setUp() throws IOException {
        Clock fixedClock = Clock.fixed(Instant.parse("2026-12-25T12:00:00Z"), ZoneOffset.UTC);
        server = new BankingServer(fixedClock);
        server.start(0); // Bind to ephemeral port
        baseUrl = "http://localhost:" + server.getPort();
        http = HttpClient.newHttpClient();
    }

    @AfterEach
    void tearDown() {
        server.stop();
    }

    private HttpResponse<String> get(String path) throws IOException, InterruptedException {
        HttpRequest req = HttpRequest.newBuilder(URI.create(baseUrl + path)).GET().build();
        return http.send(req, HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> post(String path, String jsonBody) throws IOException, InterruptedException {
        HttpRequest req = HttpRequest.newBuilder(URI.create(baseUrl + path))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                .build();
        return http.send(req, HttpResponse.BodyHandlers.ofString());
    }

    @Nested
    @DisplayName("POST /api/login — Authentication & Validation Contract")
    class LoginEndpointTests {

        @Test
        @DisplayName("E2E-01: Valid Client login returns redirect to dashboard")
        void validClientLogin() throws Exception {
            HttpResponse<String> res = post("/api/login",
                    "{\"clientId\":\"ACC-1001\",\"password\":\"pass1234\",\"role\":\"Client\"}");
            assertEquals(200, res.statusCode());
            assertTrue(res.body().contains("\"success\":true"));
            assertTrue(res.body().contains("\"/dashboard.html?account=ACC-1001\""));
        }

        @Test
        @DisplayName("E2E-02: Valid Administrator login returns redirect to admin console")
        void validAdminLogin() throws Exception {
            HttpResponse<String> res = post("/api/login",
                    "{\"clientId\":\"ACC-1001\",\"password\":\"adm1\",\"role\":\"Administrator\"}");
            assertEquals(200, res.statusCode());
            assertTrue(res.body().contains("\"success\":true"));
            assertTrue(res.body().contains("\"/admin.html\""));
        }

        @ParameterizedTest(name = "{0}: invalid login -> ''{4}''")
        @CsvSource(nullValues = "NULL", value = {
            "E2E-03, '',        pass1234,  Client, Client ID cannot be blank.",
            "E2E-04, ACC-100,   pass1234,  Client, Invalid format. Expected format: ACC-XXXX.",
            "E2E-05, ACC-1001,  abc,       Client, Password must be at least 4 characters long.",
            "E2E-06, ACC-1001,  abcdef123, Client, Password cannot exceed 8 characters.",
            "E2E-07, ACC-1001,  ab12@,     Client, Password must contain alphanumeric characters only.",
            "E2E-08, ACC-1001,  pass1234,  NULL,   Please select a user role."
        })
        void invalidLoginReturnsExactContractError(String tcId, String clientId, String password,
                                                   String role, String expectedError) throws Exception {
            String roleJson = role == null ? "null" : "\"" + role + "\"";
            String payload = "{\"clientId\":\"" + clientId + "\",\"password\":\"" + password + "\",\"role\":" + roleJson + "}";

            HttpResponse<String> res = post("/api/login", payload);
            assertEquals(400, res.statusCode(), tcId + " status mismatch");
            assertTrue(res.body().contains("\"success\":false"), tcId);
            assertTrue(res.body().contains(expectedError), tcId + " error mismatch: " + res.body());
        }
    }

    @Nested
    @DisplayName("GET /api/accounts & /api/accounts/{accNo}")
    class AccountsEndpointTests {

        @Test
        @DisplayName("E2E-09: GET /api/accounts returns all 4 seeded demo accounts")
        void listsSeededDemoAccounts() throws Exception {
            HttpResponse<String> res = get("/api/accounts");
            assertEquals(200, res.statusCode());
            String body = res.body();
            assertTrue(body.contains("\"ACC-1001\""));
            assertTrue(body.contains("\"ACC-1002\""));
            assertTrue(body.contains("\"ACC-1003\""));
            assertTrue(body.contains("\"ACC-1004\""));
            assertTrue(body.contains("\"creditScore\":720"));
        }

        @Test
        @DisplayName("E2E-10: GET /api/accounts/{accNo} returns profile with statement or 404")
        void getsSingleAccountOrNotFound() throws Exception {
            HttpResponse<String> ok = get("/api/accounts/ACC-1001");
            assertEquals(200, ok.statusCode());
            assertTrue(ok.body().contains("\"balance\":1500.00"));
            assertTrue(ok.body().contains("\"statement\":[]"));

            HttpResponse<String> notFound = get("/api/accounts/ACC-9999");
            assertEquals(404, notFound.statusCode());
        }
    }

    @Nested
    @DisplayName("POST /api/transactions/{deposit,withdraw,transfer}")
    class TransactionEndpointTests {

        @Test
        @DisplayName("E2E-11: Deposit, withdrawal, and transfer update balances and statements")
        void fullTransactionFlowOverHttp() throws Exception {
            HttpResponse<String> dep = post("/api/transactions/deposit",
                    "{\"accountNumber\":\"ACC-1001\",\"amount\":200.0}");
            assertEquals(200, dep.statusCode());
            assertTrue(dep.body().contains("\"success\":true"));
            assertTrue(dep.body().contains("\"balance\":1700.00"));

            HttpResponse<String> wd = post("/api/transactions/withdraw",
                    "{\"accountNumber\":\"ACC-1001\",\"amount\":100.0}");
            assertEquals(200, wd.statusCode());
            assertTrue(wd.body().contains("\"balance\":1600.00"));

            HttpResponse<String> tr = post("/api/transactions/transfer",
                    "{\"sourceAccount\":\"ACC-1001\",\"targetAccount\":\"ACC-1002\",\"amount\":250.0}");
            assertEquals(200, tr.statusCode());
            assertTrue(tr.body().contains("\"balance\":1350.00"));

            HttpResponse<String> acc1 = get("/api/accounts/ACC-1001");
            assertTrue(acc1.body().contains("\"DEPOSIT\""));
            assertTrue(acc1.body().contains("\"WITHDRAWAL\""));
            assertTrue(acc1.body().contains("\"TRANSFER_OUT\""));

            HttpResponse<String> acc2 = get("/api/accounts/ACC-1002");
            assertTrue(acc2.body().contains("\"balance\":250.00"));
            assertTrue(acc2.body().contains("\"TRANSFER_IN\""));
        }

        @Test
        @DisplayName("E2E-12: High-value transaction denied when credit score < 600")
        void highValueDeniedByCreditScoreOverHttp() throws Exception {
            HttpResponse<String> res = post("/api/transactions/withdraw",
                    "{\"accountNumber\":\"ACC-1001\",\"amount\":600.0,\"creditScore\":550}");
            assertEquals(400, res.statusCode());
            assertTrue(res.body().contains("\"success\":false"));
            assertTrue(res.body().contains("Transaction denied: Credit score below 600 threshold for high-value requests."));
            assertTrue(res.body().contains("\"balance\":1500.00"));
        }

        @Test
        @DisplayName("E2E-13: Out-of-range credit score returns 400 with exact error message")
        void invalidCreditScoreOverHttp() throws Exception {
            HttpResponse<String> res = post("/api/transactions/transfer",
                    "{\"sourceAccount\":\"ACC-1001\",\"targetAccount\":\"ACC-1002\",\"amount\":100.0,\"creditScore\":250}");
            assertEquals(400, res.statusCode());
            assertTrue(res.body().contains("Invalid credit score. Score must be between 300 and 850."));
        }

        @Test
        @DisplayName("E2E-14: Cumulative daily transfer limit enforced over HTTP (DEF-03 & DEF-04)")
        void dailyLimitEnforcedOverHttp() throws Exception {
            HttpResponse<String> first = post("/api/transactions/transfer",
                    "{\"sourceAccount\":\"ACC-1001\",\"targetAccount\":\"ACC-1002\",\"amount\":600.0}");
            assertEquals(200, first.statusCode());

            HttpResponse<String> second = post("/api/transactions/transfer",
                    "{\"sourceAccount\":\"ACC-1001\",\"targetAccount\":\"ACC-1002\",\"amount\":500.0}");
            assertEquals(400, second.statusCode());
            assertTrue(second.body().contains("Transfer failed: Check status, balance, or transfer limit ($1,000.00)"));
        }
    }

    @Nested
    @DisplayName("POST /api/admin/transition & GET /api/admin/audit-log")
    class AdminEndpointTests {

        @Test
        @DisplayName("E2E-15: State transitions update account status and append to audit log")
        void adminTransitionsAndAuditLog() throws Exception {
            HttpResponse<String> suspend = post("/api/admin/transition",
                    "{\"accountNumber\":\"ACC-1001\",\"trigger\":\"Violation\"}");
            assertEquals(200, suspend.statusCode());
            assertTrue(suspend.body().contains("\"oldStatus\":\"Verified\""));
            assertTrue(suspend.body().contains("\"newStatus\":\"Suspended\""));

            HttpResponse<String> appeal = post("/api/admin/transition",
                    "{\"accountNumber\":\"ACC-1001\",\"trigger\":\"Appeal\"}");
            assertEquals(200, appeal.statusCode());
            assertTrue(appeal.body().contains("\"newStatus\":\"Verified\""));

            HttpResponse<String> verify = post("/api/admin/transition",
                    "{\"accountNumber\":\"ACC-1002\",\"trigger\":\"AdminVerify\"}");
            assertEquals(200, verify.statusCode());
            assertTrue(verify.body().contains("\"newStatus\":\"Verified\""));

            HttpResponse<String> log = get("/api/admin/audit-log");
            assertEquals(200, log.statusCode());
            assertTrue(log.body().contains("\"trigger\":\"Violation\""));
            assertTrue(log.body().contains("\"trigger\":\"Appeal\""));
            assertTrue(log.body().contains("\"trigger\":\"AdminVerify\""));
            assertEquals(3, server.getAuditLog().size());
        }

        @Test
        @DisplayName("E2E-16: Terminal Closed account rejects all transitions")
        void closedAccountRejectsTransitions() throws Exception {
            HttpResponse<String> res = post("/api/admin/transition",
                    "{\"accountNumber\":\"ACC-1004\",\"trigger\":\"Appeal\"}");
            assertEquals(400, res.statusCode());
            assertTrue(res.body().contains("\"success\":false"));
            assertTrue(res.body().contains("\"newStatus\":\"Closed\""));
            assertTrue(server.getAuditLog().isEmpty());
        }

        @Test
        @DisplayName("E2E-17: Unknown HTTP method returns 405 and missing static file returns 404")
        void methodNotAllowedAndStaticNotFound() throws Exception {
            HttpResponse<String> badMethod = get("/api/login");
            assertEquals(405, badMethod.statusCode());

            HttpResponse<String> missingStatic = get("/nonexistent.html");
            assertEquals(404, missingStatic.statusCode());
        }
    }
}
