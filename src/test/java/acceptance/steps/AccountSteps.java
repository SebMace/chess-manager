package acceptance.steps;

import accounts.createaccount.CreateAccount;
import accounts.createaccount.UsernameAlreadyTaken;
import accounts.domain.AccountId;
import accounts.domain.Username;
import accounts.ports.InMemoryAccounts;
import accounts.renewpassword.RenewPassword;
import accounts.renewpassword.UnknownAccount;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

public class AccountSteps {
    private final InMemoryAccounts accounts = new InMemoryAccounts();
    private int drawn;
    private final CreateAccount createAccount = new CreateAccount(accounts, password -> "hashed " + password,
            () -> "password " + ++drawn, () -> new AccountId(UUID.randomUUID()));

    private final RenewPassword renewPassword = new RenewPassword(accounts, password -> "hashed " + password,
            () -> "password " + ++drawn);

    private String password;
    private String newPassword;
    private UsernameAlreadyTaken refusal;
    private UnknownAccount unknown;

    @Given("the account {string} exists")
    public void theAccountExists(String username) {
        password = createAccount.create(new Username(username));
    }

    @When("the administrator creates the account {string}")
    public void theAdministratorCreatesTheAccount(String username) {
        try {
            password = createAccount.create(new Username(username));
        } catch (UsernameAlreadyTaken refusal) {
            this.refusal = refusal;
        }
    }

    @Then("the administrator is given a password for {string}")
    public void theAdministratorIsGivenAPassword(String username) {
        assertNotNull(password);
    }

    @Then("the password of {string} is not kept as written")
    public void thePasswordIsNotKeptAsWritten(String username) {
        assertNotEquals(password, passwordKeptFor(username));
    }

    @Then("the administrator is told that the username {string} is already taken")
    public void theUsernameIsAlreadyTaken(String username) {
        assertNotNull(refusal, "the creation should have been refused");
        assertEquals(new Username(username), refusal.username());
    }

    @Then("{string} keeps the first password")
    public void keepsTheFirstPassword(String username) {
        assertEquals("hashed " + password, passwordKeptFor(username));
    }

    @When("the administrator renews the password of {string}")
    public void theAdministratorRenewsThePassword(String username) {
        try {
            newPassword = renewPassword.renew(new Username(username));
        } catch (UnknownAccount refusal) {
            unknown = refusal;
        }
    }

    @Then("the administrator is given a new password for {string}")
    public void theAdministratorIsGivenANewPassword(String username) {
        assertNotNull(newPassword);
        assertNotEquals(password, newPassword);
    }

    @Then("the new password of {string} replaces the previous one")
    public void theNewPasswordReplacesThePreviousOne(String username) {
        assertEquals("hashed " + newPassword, passwordKeptFor(username));
    }

    @Then("the administrator is told that there is no account {string}")
    public void thereIsNoAccount(String username) {
        assertNotNull(unknown, "the renewal should have been refused");
        assertEquals(new Username(username), unknown.username());
    }

    private String passwordKeptFor(String username) {
        return accounts.withUsername(new Username(username)).orElseThrow().passwordHash();
    }
}
