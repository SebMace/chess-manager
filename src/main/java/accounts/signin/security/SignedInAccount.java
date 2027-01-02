package accounts.signin.security;

import accounts.domain.Account;
import accounts.domain.AccountId;
import accounts.domain.Username;
import org.springframework.security.core.CredentialsContainer;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.List;

/**
 * Who a session belongs to. The name of the principal is the identifier of the account, which never changes: it is
 * what the other contexts are given. There are no roles (ADR 0047).
 */
public class SignedInAccount implements UserDetails, CredentialsContainer {
    private final AccountId id;
    private final Username username;
    private String passwordHash;

    SignedInAccount(Account account) {
        this.id = account.id();
        this.username = account.username();
        this.passwordHash = account.passwordHash();
    }

    public Username username() {
        return username;
    }

    @Override
    public String getUsername() {
        return id.value().toString();
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public List<GrantedAuthority> getAuthorities() {
        return List.of();
    }

    /** The hash is not kept in the session once the password has been checked. */
    @Override
    public void eraseCredentials() {
        passwordHash = null;
    }
}
