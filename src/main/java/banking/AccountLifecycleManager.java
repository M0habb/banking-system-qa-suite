package banking;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class AccountLifecycleManager {

    public static final String STATE_UNVERIFIED = "Unverified";
    public static final String STATE_VERIFIED = "Verified";
    public static final String STATE_SUSPENDED = "Suspended";
    public static final String STATE_CLOSED = "Closed";

    public static final String TRIGGER_REGISTER = "Register";
    public static final String TRIGGER_ADMIN_VERIFY = "AdminVerify";
    public static final String TRIGGER_ADMIN_REJECT = "AdminReject";
    public static final String TRIGGER_VIOLATION = "Violation";
    public static final String TRIGGER_APPEAL = "Appeal";
    public static final String TRIGGER_ADMIN_CLOSE = "AdminClose";

    public static final List<String> ALL_STATES = List.of(
            STATE_UNVERIFIED, STATE_VERIFIED, STATE_SUSPENDED, STATE_CLOSED
    );

    public static final List<String> ALL_ADMIN_TRIGGERS = List.of(
            TRIGGER_ADMIN_VERIFY, TRIGGER_ADMIN_REJECT, TRIGGER_VIOLATION, TRIGGER_APPEAL, TRIGGER_ADMIN_CLOSE
    );

    private static final Map<String, Set<String>> ALLOWED_TRIGGERS = Map.of(
            STATE_UNVERIFIED, Set.of(TRIGGER_ADMIN_VERIFY, TRIGGER_ADMIN_REJECT),
            STATE_VERIFIED, Set.of(TRIGGER_VIOLATION, TRIGGER_ADMIN_CLOSE),
            STATE_SUSPENDED, Set.of(TRIGGER_APPEAL, TRIGGER_ADMIN_CLOSE),
            STATE_CLOSED, Collections.emptySet()
    );

    public Account register(String accountNumber, double initialBalance, boolean validOnboardingData) {
        if (!validOnboardingData) {
            throw new IllegalArgumentException("Registration rejected: Invalid or incomplete onboarding data.");
        }
        if (accountNumber == null || !accountNumber.matches("^ACC-\\d{4}$")) {
            throw new IllegalArgumentException("Registration rejected: Account number must match ACC-XXXX.");
        }
        if (initialBalance < 0) {
            throw new IllegalArgumentException("Registration rejected: Initial balance cannot be negative.");
        }
        return new Account(accountNumber, initialBalance, STATE_UNVERIFIED);
    }

    public boolean transition(Account account, String trigger) {
        if (account == null || trigger == null) {
            return false;
        }
        String current = account.getStatus();
        if (current == null || STATE_CLOSED.equals(current)) {
            return false;
        }

        String nextState = resolveNextState(current, trigger);
        if (nextState == null) {
            return false;
        }
        account.setStatus(nextState);
        return true;
    }

    public boolean isTransitionAllowed(String currentState, String trigger) {
        if (currentState == null || trigger == null) {
            return false;
        }
        return ALLOWED_TRIGGERS.getOrDefault(currentState, Collections.emptySet()).contains(trigger);
    }

    public Set<String> getAllowedTriggers(String currentState) {
        if (currentState == null) {
            return Collections.emptySet();
        }
        return ALLOWED_TRIGGERS.getOrDefault(currentState, Collections.emptySet());
    }

    private String resolveNextState(String currentState, String trigger) {
        return switch (currentState) {
            case STATE_UNVERIFIED -> switch (trigger) {
                case TRIGGER_ADMIN_VERIFY -> STATE_VERIFIED;
                case TRIGGER_ADMIN_REJECT -> STATE_CLOSED;
                default -> null;
            };
            case STATE_VERIFIED -> switch (trigger) {
                case TRIGGER_VIOLATION -> STATE_SUSPENDED;
                case TRIGGER_ADMIN_CLOSE -> STATE_CLOSED;
                default -> null;
            };
            case STATE_SUSPENDED -> switch (trigger) {
                case TRIGGER_APPEAL -> STATE_VERIFIED;
                case TRIGGER_ADMIN_CLOSE -> STATE_CLOSED;
                default -> null;
            };
            default -> null;
        };
    }

    public boolean canDeposit(Account account) {
        return account != null && STATE_VERIFIED.equals(account.getStatus());
    }

    public boolean canWithdraw(Account account) {
        return account != null && STATE_VERIFIED.equals(account.getStatus());
    }

    public boolean canTransfer(Account account) {
        return account != null && STATE_VERIFIED.equals(account.getStatus());
    }

    public boolean canViewStatement(Account account) {
        if (account == null || account.getStatus() == null) {
            return false;
        }
        return switch (account.getStatus()) {
            case STATE_VERIFIED, STATE_SUSPENDED, STATE_CLOSED -> true;
            default -> false;
        };
    }

    public boolean deposit(Account account, double amount) {
        if (!canDeposit(account)) {
            return false;
        }
        return account.deposit(amount);
    }

    public boolean withdraw(Account account, double amount) {
        if (!canWithdraw(account)) {
            return false;
        }
        return account.withdraw(amount);
    }

    public boolean transfer(Account source, Account target, double amount, double transferLimit) {
        if (!canTransfer(source) || target == null) {
            return false;
        }
        if (STATE_CLOSED.equals(target.getStatus()) || STATE_UNVERIFIED.equals(target.getStatus())) {
            return false;
        }
        return source.transfer(target, amount, transferLimit);
    }
}
