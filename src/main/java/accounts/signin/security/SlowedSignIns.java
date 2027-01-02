package accounts.signin.security;

import accounts.signin.SignInAttempts;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Objects;

/** Answers 429 to an attempt that is one too many, without looking at its password. */
public class SlowedSignIns extends OncePerRequestFilter {
    private final SignInAttempts attempts;
    private final String signIn;

    public SlowedSignIns(SignInAttempts attempts, String signIn) {
        this.attempts = attempts;
        this.signIn = signIn;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (!"POST".equals(request.getMethod()) || !signIn.equals(request.getServletPath())) {
            chain.doFilter(request, response);
            return;
        }
        String username = Objects.requireNonNullElse(request.getParameter("username"), "");
        // Behind the proxy of a deployment, the address it forwards (server.forward-headers-strategy).
        if (attempts.admit(username, request.getRemoteAddr())) {
            chain.doFilter(request, response);
        } else {
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        }
    }
}
