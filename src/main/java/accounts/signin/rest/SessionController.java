package accounts.signin.rest;

import accounts.signin.security.SignedInAccount;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class SessionController {
    public record Session(String username) {
    }

    @GetMapping("/session")
    public Session session(@AuthenticationPrincipal SignedInAccount signedIn) {
        return new Session(signedIn.username().value());
    }
}
