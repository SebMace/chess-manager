package accounts.signin.security;

import accounts.domain.InvalidUsername;
import accounts.domain.Username;
import accounts.ports.Accounts;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

/** Lets Spring Security find the account of a username typed to sign in. */
public class AccountSignIns implements UserDetailsService {
    private final Accounts accounts;

    public AccountSignIns(Accounts accounts) {
        this.accounts = accounts;
    }

    @Override
    public UserDetails loadUserByUsername(String typed) {
        try {
            return accounts.withUsername(new Username(typed))
                    .map(SignedInAccount::new)
                    .orElseThrow(() -> new UsernameNotFoundException("No such account"));
        } catch (InvalidUsername impossible) {
            throw new UsernameNotFoundException("No such account", impossible);
        }
    }
}
