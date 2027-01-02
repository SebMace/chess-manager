package accounts.domain;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * What a person types to sign in: not the name of a player. Capitals do not matter, so that "Xavier" and
 * "xavier" cannot be two people.
 */
public record Username(String value) {
    private static final Pattern ALLOWED = Pattern.compile("[A-Za-z0-9._-]+");

    public Username {
        if (value == null || !ALLOWED.matcher(value).matches()) {
            throw new InvalidUsername();
        }
        value = value.toLowerCase(Locale.ROOT);
    }
}
