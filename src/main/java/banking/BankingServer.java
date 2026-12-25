package banking;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Embedded HTTP/JSON REST server implementing {@code docs/api-contract.md}.
 *
 * <p>Serves both the {@code /api/*} JSON endpoints and static web assets from
 * {@code src/main/resources/web/} (classpath {@code /web/}) for Part 3 GUI &amp; Selenium tests.
 */
public class BankingServer {

    public static final int DEFAULT_PORT = 8080;

    private final AccountService accountService;
    private final CreditScoreService creditScoreService;
    private final ClientController clientController;
    private final AccountLifecycleManager lifecycleManager;
    private final Clock clock;

    private final Map<String, AccountProfile> profiles = new LinkedHashMap<>();
    private final List<AuditEntry> auditLog = new ArrayList<>();

    private HttpServer server;

    public record StatementEntry(String timestamp, String type, double amount, double balanceAfter, String details) {
    }

    public record AuditEntry(String timestamp, String accountNumber, String trigger, String oldStatus, String newStatus) {
    }

    private static final class AccountProfile {
        final String clientName;
        final int creditScore;
        final List<StatementEntry> statement = new ArrayList<>();

        AccountProfile(String clientName, int creditScore) {
            this.clientName = clientName;
            this.creditScore = creditScore;
        }
    }

    public BankingServer() {
        this(Clock.systemUTC());
    }

    public BankingServer(Clock clock) {
        this.clock = clock;
        this.accountService = new AccountService();
        this.creditScoreService = new CreditScoreService();
        this.clientController = new ClientController(accountService, creditScoreService, clock);
        this.lifecycleManager = new AccountLifecycleManager();
        seedDemoAccounts();
    }

    private void seedDemoAccounts() {
        registerAccount(new Account("ACC-1001", 1500.00, "Verified"), "Alice Morgan", 720);
        registerAccount(new Account("ACC-1002", 0.00, "Unverified"), "Bob Chen", 650);
        registerAccount(new Account("ACC-1003", 800.00, "Suspended"), "Carol Rivera", 680);
        registerAccount(new Account("ACC-1004", 250.00, "Closed"), "David Patel", 550);
    }

    public void registerAccount(Account account, String clientName, int creditScore) {
        accountService.addAccount(account);
        profiles.put(account.getAccountNumber(), new AccountProfile(clientName, creditScore));
    }

    public void start(int port) throws IOException {
        server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/api/login", this::handleLogin);
        server.createContext("/api/accounts", this::handleAccounts);
        server.createContext("/api/transactions/deposit", this::handleDeposit);
        server.createContext("/api/transactions/withdraw", this::handleWithdraw);
        server.createContext("/api/transactions/transfer", this::handleTransfer);
        server.createContext("/api/admin/transition", this::handleAdminTransition);
        server.createContext("/api/admin/audit-log", this::handleAuditLog);
        server.createContext("/", this::handleStatic);
        server.setExecutor(null);
        server.start();
    }

    public void stop() {
        if (server != null) {
            server.stop(0);
            server = null;
        }
    }

    public int getPort() {
        if (server == null) {
            throw new IllegalStateException("Server has not been started.");
        }
        return server.getAddress().getPort();
    }

    public AccountService getAccountService() {
        return accountService;
    }

    public ClientController getClientController() {
        return clientController;
    }

    public List<AuditEntry> getAuditLog() {
        return Collections.unmodifiableList(auditLog);
    }

    // =========================================================================
    // POST /api/login
    // =========================================================================
    private void handleLogin(HttpExchange exchange) throws IOException {
        if (handleCorsPreflight(exchange)) return;
        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendJson(exchange, 405, "{\"error\":\"Method not allowed\"}");
            return;
        }

        Map<String, String> body = JsonUtils.parseObject(readBody(exchange));
        String clientId = body.get("clientId");
        String password = body.get("password");
        String role = body.get("role");

        String validationError = validateLoginFields(clientId, password, role);
        if (validationError != null) {
            String json = "{\"success\":false,\"redirect\":null,\"error\":" + JsonUtils.quote(validationError) + "}";
            sendJson(exchange, 400, json);
            return;
        }

        String redirect = "Administrator".equals(role)
                ? "/admin.html"
                : "/dashboard.html?account=" + clientId;

        String json = "{\"success\":true,\"redirect\":" + JsonUtils.quote(redirect) + ",\"error\":null}";
        sendJson(exchange, 200, json);
    }

    public static String validateLoginFields(String clientId, String password, String role) {
        if (clientId == null || clientId.trim().isEmpty()) {
            return "Client ID cannot be blank.";
        }
        if (!clientId.matches("^ACC-\\d{4}$")) {
            return "Invalid format. Expected format: ACC-XXXX.";
        }
        if (password == null || password.length() < 4) {
            return "Password must be at least 4 characters long.";
        }
        if (password.length() > 8) {
            return "Password cannot exceed 8 characters.";
        }
        if (!password.matches("^[a-zA-Z0-9]+$")) {
            return "Password must contain alphanumeric characters only.";
        }
        if (role == null || (!role.equals("Client") && !role.equals("Administrator"))) {
            return "Please select a user role.";
        }
        return null;
    }

    // =========================================================================
    // GET /api/accounts and GET /api/accounts/{accNo}
    // =========================================================================
    private void handleAccounts(HttpExchange exchange) throws IOException {
        if (handleCorsPreflight(exchange)) return;
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendJson(exchange, 405, "{\"error\":\"Method not allowed\"}");
            return;
        }

        String path = exchange.getRequestURI().getPath();
        if ("/api/accounts".equals(path) || "/api/accounts/".equals(path)) {
            StringBuilder sb = new StringBuilder("[");
            List<Account> all = accountService.getAllAccounts();
            for (int i = 0; i < all.size(); i++) {
                if (i > 0) sb.append(',');
                sb.append(serializeAccount(all.get(i), false));
            }
            sb.append(']');
            sendJson(exchange, 200, sb.toString());
            return;
        }

        String accNo = path.substring("/api/accounts/".length());
        Account account = accountService.findAccount(accNo);
        if (account == null) {
            sendJson(exchange, 404, "{\"error\":\"Account not found\"}");
            return;
        }
        sendJson(exchange, 200, serializeAccount(account, true));
    }

    // =========================================================================
    // POST /api/transactions/deposit
    // =========================================================================
    private void handleDeposit(HttpExchange exchange) throws IOException {
        if (handleCorsPreflight(exchange)) return;
        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendJson(exchange, 405, "{\"error\":\"Method not allowed\"}");
            return;
        }

        Map<String, String> body = JsonUtils.parseObject(readBody(exchange));
        String accNo = body.get("accountNumber");
        Double amount = parseDouble(body.get("amount"));
        if (accNo == null || amount == null) {
            sendJson(exchange, 400, "{\"success\":false,\"message\":\"Invalid request payload\",\"balance\":0.0}");
            return;
        }

        Account account = accountService.findAccount(accNo);
        if (account != null && AccountLifecycleManager.STATE_UNVERIFIED.equals(account.getStatus())) {
            sendTransactionResponse(exchange, false,
                    "Deposit failed: Account is Unverified", account.getBalance());
            return;
        }

        String message = clientController.handleDeposit(accNo, amount);
        boolean success = "Deposit successful".equals(message);
        double balance = account != null ? account.getBalance() : 0.0;

        if (success && account != null) {
            addStatement(accNo, "DEPOSIT", amount, balance, message);
        }

        sendTransactionResponse(exchange, success, message, balance);
    }

    // =========================================================================
    // POST /api/transactions/withdraw
    // =========================================================================
    private void handleWithdraw(HttpExchange exchange) throws IOException {
        if (handleCorsPreflight(exchange)) return;
        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendJson(exchange, 405, "{\"error\":\"Method not allowed\"}");
            return;
        }

        Map<String, String> body = JsonUtils.parseObject(readBody(exchange));
        String accNo = body.get("accountNumber");
        Double amount = parseDouble(body.get("amount"));
        if (accNo == null || amount == null) {
            sendJson(exchange, 400, "{\"success\":false,\"message\":\"Invalid request payload\",\"balance\":0.0}");
            return;
        }

        Account account = accountService.findAccount(accNo);
        if (account != null && AccountLifecycleManager.STATE_UNVERIFIED.equals(account.getStatus())) {
            sendTransactionResponse(exchange, false,
                    "Withdrawal failed: Account is Unverified", account.getBalance());
            return;
        }
        double currentBalance = account != null ? account.getBalance() : 0.0;
        Integer overrideScore = parseInt(body.get("creditScore"));
        int creditScore = overrideScore != null ? overrideScore : getCreditScore(accNo);

        try {
            String message = clientController.handleWithdrawal(accNo, amount, creditScore);
            boolean success = "Withdrawal successful".equals(message);
            double newBalance = account != null ? account.getBalance() : 0.0;
            if (success && account != null) {
                addStatement(accNo, "WITHDRAWAL", amount, newBalance, message);
            }
            sendTransactionResponse(exchange, success, message, newBalance);
        } catch (IllegalArgumentException ex) {
            sendTransactionResponse(exchange, false, ex.getMessage(), currentBalance);
        }
    }

    // =========================================================================
    // POST /api/transactions/transfer
    // =========================================================================
    private void handleTransfer(HttpExchange exchange) throws IOException {
        if (handleCorsPreflight(exchange)) return;
        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendJson(exchange, 405, "{\"error\":\"Method not allowed\"}");
            return;
        }

        Map<String, String> body = JsonUtils.parseObject(readBody(exchange));
        String sourceAccNo = body.get("sourceAccount");
        String targetAccNo = body.get("targetAccount");
        Double amount = parseDouble(body.get("amount"));
        if (sourceAccNo == null || targetAccNo == null || amount == null) {
            sendJson(exchange, 400, "{\"success\":false,\"message\":\"Invalid request payload\",\"balance\":0.0}");
            return;
        }

        Account source = accountService.findAccount(sourceAccNo);
        if (source != null && AccountLifecycleManager.STATE_UNVERIFIED.equals(source.getStatus())) {
            sendTransactionResponse(exchange, false,
                    "Transfer failed: Account is Unverified", source.getBalance());
            return;
        }
        double currentBalance = source != null ? source.getBalance() : 0.0;
        Integer overrideScore = parseInt(body.get("creditScore"));
        int creditScore = overrideScore != null ? overrideScore : getCreditScore(sourceAccNo);

        try {
            String message = clientController.handleTransfer(sourceAccNo, targetAccNo, amount, creditScore);
            boolean success = "Transfer successful".equals(message);
            double newSourceBalance = source != null ? source.getBalance() : 0.0;
            if (success && source != null) {
                addStatement(sourceAccNo, "TRANSFER_OUT", amount, newSourceBalance, "Transfer to " + targetAccNo);
                Account target = accountService.findAccount(targetAccNo);
                if (target != null) {
                    addStatement(targetAccNo, "TRANSFER_IN", amount, target.getBalance(), "Transfer from " + sourceAccNo);
                }
            }
            sendTransactionResponse(exchange, success, message, newSourceBalance);
        } catch (IllegalArgumentException ex) {
            sendTransactionResponse(exchange, false, ex.getMessage(), currentBalance);
        }
    }

    // =========================================================================
    // POST /api/admin/transition & GET /api/admin/audit-log
    // =========================================================================
    private void handleAdminTransition(HttpExchange exchange) throws IOException {
        if (handleCorsPreflight(exchange)) return;
        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendJson(exchange, 405, "{\"error\":\"Method not allowed\"}");
            return;
        }

        Map<String, String> body = JsonUtils.parseObject(readBody(exchange));
        String accNo = body.get("accountNumber");
        String trigger = body.get("trigger");
        if (accNo == null || trigger == null) {
            sendJson(exchange, 400, "{\"success\":false,\"oldStatus\":null,\"newStatus\":null,\"message\":\"Missing accountNumber or trigger\"}");
            return;
        }

        Account account = accountService.findAccount(accNo);
        if (account == null) {
            sendJson(exchange, 404, "{\"success\":false,\"oldStatus\":null,\"newStatus\":null,\"message\":\"Account not found\"}");
            return;
        }

        String oldStatus = account.getStatus();
        String newStatus = applyStateTransition(account, trigger);
        boolean changed = !oldStatus.equals(newStatus);

        if (changed) {
            auditLog.add(new AuditEntry(Instant.now(clock).toString(), accNo, trigger, oldStatus, newStatus));
            String msg = "Status transitioned from " + oldStatus + " to " + newStatus;
            String json = "{\"success\":true,\"oldStatus\":" + JsonUtils.quote(oldStatus)
                    + ",\"newStatus\":" + JsonUtils.quote(newStatus)
                    + ",\"message\":" + JsonUtils.quote(msg) + "}";
            sendJson(exchange, 200, json);
        } else {
            String msg = "Transition '" + trigger + "' is not permitted from status " + oldStatus;
            String json = "{\"success\":false,\"oldStatus\":" + JsonUtils.quote(oldStatus)
                    + ",\"newStatus\":" + JsonUtils.quote(oldStatus)
                    + ",\"message\":" + JsonUtils.quote(msg) + "}";
            sendJson(exchange, 400, json);
        }
    }

    private String applyStateTransition(Account account, String trigger) {
        String normalized = switch (trigger) {
            case "Verify" -> AccountLifecycleManager.TRIGGER_ADMIN_VERIFY;
            case "AdminAction" -> AccountLifecycleManager.TRIGGER_ADMIN_CLOSE;
            default -> trigger;
        };
        lifecycleManager.transition(account, normalized);
        return account.getStatus();
    }

    private void handleAuditLog(HttpExchange exchange) throws IOException {
        if (handleCorsPreflight(exchange)) return;
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendJson(exchange, 405, "{\"error\":\"Method not allowed\"}");
            return;
        }

        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < auditLog.size(); i++) {
            if (i > 0) sb.append(',');
            AuditEntry entry = auditLog.get(i);
            sb.append("{\"timestamp\":").append(JsonUtils.quote(entry.timestamp()))
              .append(",\"accountNumber\":").append(JsonUtils.quote(entry.accountNumber()))
              .append(",\"trigger\":").append(JsonUtils.quote(entry.trigger()))
              .append(",\"oldStatus\":").append(JsonUtils.quote(entry.oldStatus()))
              .append(",\"newStatus\":").append(JsonUtils.quote(entry.newStatus()))
              .append('}');
        }
        sb.append(']');
        sendJson(exchange, 200, sb.toString());
    }

    // =========================================================================
    // Static Web Asset Serving (src/main/resources/web/)
    // =========================================================================
    private void handleStatic(HttpExchange exchange) throws IOException {
        if (handleCorsPreflight(exchange)) return;
        String rawPath = exchange.getRequestURI().getPath();
        if ("/".equals(rawPath)) {
            rawPath = "/login.html";
        }
        if (rawPath.contains("..")) {
            sendBytes(exchange, 403, "text/plain; charset=UTF-8", "Forbidden".getBytes(StandardCharsets.UTF_8));
            return;
        }

        byte[] content = loadStaticResource(rawPath);
        if (content == null) {
            sendBytes(exchange, 404, "text/plain; charset=UTF-8", "Not Found".getBytes(StandardCharsets.UTF_8));
            return;
        }
        sendBytes(exchange, 200, contentTypeFor(rawPath), content);
    }

    private byte[] loadStaticResource(String requestPath) throws IOException {
        String resourcePath = "/web" + requestPath;
        try (InputStream is = BankingServer.class.getResourceAsStream(resourcePath)) {
            if (is != null) {
                return is.readAllBytes();
            }
        }
        Path fsPath = Path.of("src", "main", "resources", "web", requestPath.substring(1));
        if (Files.isRegularFile(fsPath)) {
            return Files.readAllBytes(fsPath);
        }
        return null;
    }

    private String contentTypeFor(String path) {
        if (path.endsWith(".html")) return "text/html; charset=UTF-8";
        if (path.endsWith(".css")) return "text/css; charset=UTF-8";
        if (path.endsWith(".js")) return "application/javascript; charset=UTF-8";
        if (path.endsWith(".json")) return "application/json; charset=UTF-8";
        if (path.endsWith(".svg")) return "image/svg+xml";
        if (path.endsWith(".png")) return "image/png";
        return "application/octet-stream";
    }

    // =========================================================================
    // Serialization & HTTP Helpers
    // =========================================================================
    private String serializeAccount(Account acc, boolean includeStatement) {
        AccountProfile profile = profiles.getOrDefault(acc.getAccountNumber(), new AccountProfile("Client", 700));
        StringBuilder sb = new StringBuilder();
        sb.append("{\"accountNumber\":").append(JsonUtils.quote(acc.getAccountNumber()))
          .append(",\"clientName\":").append(JsonUtils.quote(profile.clientName))
          .append(",\"balance\":").append(formatNumber(acc.getBalance()))
          .append(",\"status\":").append(JsonUtils.quote(acc.getStatus()))
          .append(",\"creditScore\":").append(profile.creditScore);
        if (includeStatement) {
            sb.append(",\"statement\":[");
            for (int i = 0; i < profile.statement.size(); i++) {
                if (i > 0) sb.append(',');
                StatementEntry e = profile.statement.get(i);
                sb.append("{\"timestamp\":").append(JsonUtils.quote(e.timestamp()))
                  .append(",\"type\":").append(JsonUtils.quote(e.type()))
                  .append(",\"amount\":").append(formatNumber(e.amount()))
                  .append(",\"balanceAfter\":").append(formatNumber(e.balanceAfter()))
                  .append(",\"details\":").append(JsonUtils.quote(e.details()))
                  .append('}');
            }
            sb.append(']');
        }
        sb.append('}');
        return sb.toString();
    }

    private void addStatement(String accNo, String type, double amount, double balanceAfter, String details) {
        AccountProfile profile = profiles.get(accNo);
        if (profile != null) {
            profile.statement.add(new StatementEntry(Instant.now(clock).toString(), type, amount, balanceAfter, details));
        }
    }

    private int getCreditScore(String accNo) {
        AccountProfile profile = profiles.get(accNo);
        return profile != null ? profile.creditScore : 700;
    }

    private void sendTransactionResponse(HttpExchange exchange, boolean success, String message, double balance) throws IOException {
        String json = "{\"success\":" + success
                + ",\"message\":" + JsonUtils.quote(message)
                + ",\"balance\":" + formatNumber(balance) + "}";
        sendJson(exchange, success ? 200 : 400, json);
    }

    private boolean handleCorsPreflight(HttpExchange exchange) throws IOException {
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
        exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");
        if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(204, -1);
            exchange.close();
            return true;
        }
        return false;
    }

    private String readBody(HttpExchange exchange) throws IOException {
        try (InputStream is = exchange.getRequestBody()) {
            return new String(is.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private void sendJson(HttpExchange exchange, int status, String json) throws IOException {
        sendBytes(exchange, status, "application/json; charset=UTF-8", json.getBytes(StandardCharsets.UTF_8));
    }

    private void sendBytes(HttpExchange exchange, int status, String contentType, byte[] bytes) throws IOException {
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private Double parseDouble(String raw) {
        if (raw == null || raw.isBlank()) return null;
        try {
            return Double.parseDouble(raw);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private Integer parseInt(String raw) {
        if (raw == null || raw.isBlank()) return null;
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private String formatNumber(double value) {
        return String.format(Locale.US, "%.2f", value);
    }

    public static void main(String[] args) throws IOException {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : DEFAULT_PORT;
        BankingServer bankingServer = new BankingServer();
        bankingServer.start(port);
        System.out.println("BankingServer listening on http://localhost:" + bankingServer.getPort());
    }
}
