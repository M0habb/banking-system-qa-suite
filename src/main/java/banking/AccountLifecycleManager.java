package banking;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Part 3 — Strict State Machine &amp; Lifecycle Manager for {@link Account}.
 *
 * <p>Resolves DEF-01, DEF-02, and DEF-06 from {@code docs/defect-log.md} without mutating
 * the Part 1 starter baseline in {@link Account}, so mutation testing and baseline defect
 * documentation remain intact while enforcing the complete specification state matrix:
 *
 * <ul>
 *   <li><b>States:</b> {@code Unverified}, {@code Verified}, {@code Suspended}, {@code Closed} (terminal)</li>
 *   <li><b>Valid Transitions (7):</b>
 *     <ol>
 *       <li>{@code [Initial]} + {@code Register} (valid onboarding data) &rarr; {@code Unverified}</li>
 *       <li>{@code Unverified} + {@code AdminVerify} (KYC verified) &rarr; {@code Verified}</li>
 *       <li>{@code Unverified} + {@code AdminReject} (invalid docs/timeout) &rarr; {@code Closed}</li>
 *       <li>{@code Verified} + {@code Violation} (suspicious activity/fraud) &rarr; {@code Suspended}</li>
 *       <li>{@code Verified} + {@code AdminClose} (client request/compliance) &rarr; {@code Closed}</li>
 *       <li>{@code Suspended} + {@code Appeal} (appeal submitted &amp; fee paid) &rarr; {@code Verified}</li>
 *       <li>{@code Suspended} + {@code AdminClose} (unresolved violation/ban) &rarr; {@code Closed}</li>
 *     </ol>
 *   </li>
 * </ul>
 */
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

    /**
     * Transition 1: {@code [Initial] + Register -> Unverified}.
     *
     * @param accountNumber       account identifier matching {@code ACC-XXXX}
     * @param initialBalance      non-negative opening balance
     * @param validOnboardingData whether KYC onboarding form data is complete and valid
     * @return newly created {@code Unverified} account
     * @throws IllegalArgumentException if onboarding data or fields are invalid
     */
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

    /**
     * Evaluates and applies a state transition if permitted by the specification matrix.
     *
     * @param account target account
     * @param trigger lifecycle trigger name
     * @return {@code true} if the account transitioned to a new state; {@code false} if blocked
     */
    public boolean transition(Account account, String trigger) {
        if (account == null || trigger == null) {
            return false;
        }
        String current = account.getStatus();
        if (current == null || STATE_CLOSED.equals(current)) {
            return false; // Terminal state rejects all transitions
        }

        String nextState = resolveNextState(current, trigger);
        if (nextState == null) {
            return false;
        }
        account.setStatus(nextState);
        return true;
    }

    /**
     * Checks whether a given trigger is valid from the supplied state without mutating anything.
     */
    public boolean isTransitionAllowed(String currentState, String trigger) {
        if (currentState == null || trigger == null) {
            return false;
        }
        return ALLOWED_TRIGGERS.getOrDefault(currentState, Collections.emptySet()).contains(trigger);
    }

    /**
     * Returns the immutable set of allowed triggers for a given state.
     */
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

    // =========================================================================
    // State-Dependent Feature Access Matrix (16 State x Operation Combinations)
    // =========================================================================

    /**
     * Deposit is permitted on {@code Verified} accounts only.
     * {@code Unverified}, {@code Suspended} (view-only / restricted), and {@code Closed} are blocked.
     */
    public boolean canDeposit(Account account) {
        return account != null && STATE_VERIFIED.equals(account.getStatus());
    }

    /**
     * Withdrawal is permitted on {@code Verified} accounts only.
     */
    public boolean canWithdraw(Account account) {
        return account != null && STATE_VERIFIED.equals(account.getStatus());
    }

    /**
     * Outgoing transfer is permitted on {@code Verified} accounts only.
     */
    public boolean canTransfer(Account account) {
        return account != null && STATE_VERIFIED.equals(account.getStatus());
    }

    /**
     * Viewing statements is permitted in {@code Verified}, {@code Suspended}, and {@code Closed}
     * states (read-only audit access), but blocked in {@code Unverified} before activation.
     */
    public boolean canViewStatement(Account account) {
        if (account == null || account.getStatus() == null) {
            return false;
        }
        return switch (account.getStatus()) {
            case STATE_VERIFIED, STATE_SUSPENDED, STATE_CLOSED -> true;
            default -> false;
        };
    }

    /**
     * State-guarded deposit operation enforcing {@link #canDeposit(Account)}.
     */
    public boolean deposit(Account account, double amount) {
        if (!canDeposit(account)) {
            return false;
        }
        return account.deposit(amount);
    }

    /**
     * State-guarded withdrawal operation enforcing {@link #canWithdraw(Account)}.
     */
    public boolean withdraw(Account account, double amount) {
        if (!canWithdraw(account)) {
            return false;
        }
        return account.withdraw(amount);
    }

    /**
     * State-guarded transfer operation enforcing {@link #canTransfer(Account)} on the source
     * and rejecting {@code Closed} or {@code Unverified} target accounts.
     */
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
