package accounts.domain;

/** What a person signs in with. The password itself is never part of it. */
public record Account(AccountId id, Username username, String passwordHash) {
    /** The same account, whose password has been replaced: what belongs to it still does. */
    public Account withPasswordHash(String hash) {
        return new Account(id, username, hash);
    }
}
