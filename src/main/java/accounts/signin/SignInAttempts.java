package accounts.signin;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Slows down the guessing of passwords: after five failed attempts on one name from one origin, no other is
 * admitted for fifteen minutes. Someone guessing from elsewhere does not lock the owner of the name out.
 *
 * <p>Kept in memory, as the sessions are (ADR 0047): a restart forgets it.
 */
public class SignInAttempts {
    private static final int ALLOWED_FAILURES = 5;
    private static final Duration PAUSE = Duration.ofMinutes(15);

    private final Map<Attempted, Failures> failures = new ConcurrentHashMap<>();
    private final Clock clock;

    public SignInAttempts(Clock clock) {
        this.clock = clock;
    }

    /**
     * Whether this attempt may be made. It counts as failed until {@link #succeeded} says otherwise, so that
     * attempts made at the same time cannot all slip under the limit.
     */
    public boolean admit(String username, String origin) {
        Instant now = clock.instant();
        failures.values().removeIf(past -> !now.isBefore(past.last().plus(PAUSE)));
        boolean[] admitted = {false};
        failures.compute(Attempted.of(username, origin), (attempted, past) -> {
            int count = past == null ? 0 : past.count();
            if (count >= ALLOWED_FAILURES) {
                return past;
            }
            admitted[0] = true;
            return new Failures(count + 1, now);
        });
        return admitted[0];
    }

    public void succeeded(String username, String origin) {
        failures.remove(Attempted.of(username, origin));
    }

    private record Attempted(String username, String origin) {
        static Attempted of(String username, String origin) {
            return new Attempted(username.strip().toLowerCase(Locale.ROOT), origin);
        }
    }

    private record Failures(int count, Instant last) {
    }
}
