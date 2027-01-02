package support;

import accounts.createaccount.CreateAccount;
import accounts.domain.Username;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.CookieManager;
import java.net.HttpCookie;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/** Speaks to the API as the screens do: it keeps the cookies and repeats the CSRF token in its header. */
public class ApiClient {
    private final String root;
    private final CookieManager cookies = new CookieManager();
    private final HttpClient http = HttpClient.newBuilder().cookieHandler(cookies).build();

    public ApiClient(int port) {
        this.root = "http://localhost:" + port;
    }

    /** The client of a person who has just signed in with an account created for them. */
    public static ApiClient signedIn(int port, CreateAccount createAccount) {
        String username = "tester-" + UUID.randomUUID();
        ApiClient client = new ApiClient(port);
        client.signIn(username, createAccount.create(new Username(username)));
        return client;
    }

    /** Sends a request built by a test, to which the CSRF token is added. */
    public <T> HttpResponse<T> send(HttpRequest request, HttpResponse.BodyHandler<T> body) {
        HttpRequest.Builder withToken = HttpRequest.newBuilder(request, (name, value) -> true);
        cookie("XSRF-TOKEN").ifPresent(token -> withToken.header("X-XSRF-TOKEN", token));
        try {
            return http.send(withToken.build(), body);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }

    public HttpResponse<String> get(String path) {
        return exchange(request(path).GET());
    }

    public HttpResponse<String> post(String path, String json) {
        return exchange(withToken(request(path))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json)));
    }

    public HttpResponse<String> postWithoutToken(String path, String json) {
        return exchange(request(path).header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json)));
    }

    public HttpResponse<String> signIn(String username, String password) {
        if (cookie("XSRF-TOKEN").isEmpty()) {
            get("/api/session");
        }
        return exchange(withToken(request("/api/login"))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString("username=" + encoded(username)
                        + "&password=" + encoded(password))));
    }

    public HttpResponse<String> signOut() {
        return exchange(withToken(request("/api/logout")).POST(HttpRequest.BodyPublishers.noBody()));
    }

    public Optional<String> cookie(String name) {
        return cookies.getCookieStore().getCookies().stream()
                .filter(cookie -> cookie.getName().equals(name))
                .map(HttpCookie::getValue)
                .findFirst();
    }

    /** The cookies held, as a browser sends them back. */
    public String cookieHeader() {
        return cookies.getCookieStore().getCookies().stream()
                .map(cookie -> cookie.getName() + "=" + cookie.getValue())
                .collect(Collectors.joining("; "));
    }

    private HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(URI.create(root + path));
    }

    private HttpRequest.Builder withToken(HttpRequest.Builder request) {
        cookie("XSRF-TOKEN").ifPresent(token -> request.header("X-XSRF-TOKEN", token));
        return request;
    }

    private HttpResponse<String> exchange(HttpRequest.Builder request) {
        try {
            return http.send(request.build(), HttpResponse.BodyHandlers.ofString());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }

    private static String encoded(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
