package accounts.domain;

import java.util.UUID;

/** The identity of an account, which stays the same whatever the account is called. */
public record AccountId(UUID value) {
    public static AccountId random() {
        return new AccountId(UUID.randomUUID());
    }
}
