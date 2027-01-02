package accounts.signin;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SignInAttemptsTests {
    private static final String HOME = "192.0.2.1";

    private Instant now = Instant.parse("2027-01-02T10:00:00Z");
    private final SignInAttempts attempts = new SignInAttempts(new Clock() {
        @Override
        public Instant instant() {
            return now;
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            throw new UnsupportedOperationException();
        }
    });

    private void fail(String username, int times) {
        for (int attempt = 0; attempt < times; attempt++) {
            assertTrue(attempts.admit(username, HOME), "attempt " + (attempt + 1));
        }
    }

    private void wait(int minutes, int seconds) {
        now = now.plus(Duration.ofMinutes(minutes)).plusSeconds(seconds);
    }

    @Test
    void after_five_failed_attempts_the_next_one_is_not_admitted() {
        fail("alice", 5);

        assertFalse(attempts.admit("alice", HOME));
    }

    @Test
    void attempts_are_admitted_again_after_fifteen_minutes() {
        fail("alice", 5);

        wait(14, 59);
        assertFalse(attempts.admit("alice", HOME));
        wait(0, 1);
        fail("alice", 5);
        assertFalse(attempts.admit("alice", HOME));
    }

    @Test
    void failures_are_forgotten_after_fifteen_minutes() {
        fail("alice", 4);

        wait(15, 0);

        fail("alice", 5);
    }

    @Test
    void signing_in_starts_the_count_again() {
        fail("alice", 5);

        attempts.succeeded("alice", HOME);

        fail("alice", 5);
    }

    @Test
    void failures_from_elsewhere_or_on_another_name_hold_nobody_back() {
        fail("alice", 5);

        assertTrue(attempts.admit("alice", "198.51.100.7"));
        assertTrue(attempts.admit("bruno", HOME));
    }

    @Test
    void a_name_written_differently_is_the_same_name() {
        fail("alice", 5);

        assertFalse(attempts.admit(" ALICE ", HOME));
    }
}
