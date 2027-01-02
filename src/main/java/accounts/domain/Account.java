package accounts.domain;

/** What a person signs in with. The password itself is never part of it. */
public record Account(AccountId id, Username username, String passwordHash) {
}
