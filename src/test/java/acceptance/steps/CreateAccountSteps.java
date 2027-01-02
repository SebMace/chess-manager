package acceptance.steps;

import accounts.createaccount.CreateAccount;
import accounts.createaccount.LoginAlreadyTaken;
import accounts.domain.AccountId;
import accounts.domain.Login;
import accounts.ports.InMemoryAccounts;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

public class CreateAccountSteps {
    private final InMemoryAccounts accounts = new InMemoryAccounts();
    private int drawn;
    private final CreateAccount createAccount = new CreateAccount(accounts, password -> "hashed " + password,
            () -> "password " + ++drawn, () -> new AccountId(UUID.randomUUID()));

    private String password;
    private LoginAlreadyTaken refusal;

    @Given("the account {string} exists")
    public void theAccountExists(String login) {
        password = createAccount.create(new Login(login));
    }

    @When("the administrator creates the account {string}")
    public void theAdministratorCreatesTheAccount(String login) {
        try {
            password = createAccount.create(new Login(login));
        } catch (LoginAlreadyTaken refusal) {
            this.refusal = refusal;
        }
    }

    @Then("the administrator is given a password for {string}")
    public void theAdministratorIsGivenAPassword(String login) {
        assertNotNull(password);
    }

    @Then("the password of {string} is not kept as written")
    public void thePasswordIsNotKeptAsWritten(String login) {
        assertNotEquals(password, passwordKeptFor(login));
    }

    @Then("the administrator is told that the login {string} is already taken")
    public void theLoginIsAlreadyTaken(String login) {
        assertNotNull(refusal, "the creation should have been refused");
    }

    @Then("{string} keeps the first password")
    public void keepsTheFirstPassword(String login) {
        assertEquals("hashed " + password, passwordKeptFor(login));
    }

    private String passwordKeptFor(String login) {
        return accounts.withLogin(new Login(login)).orElseThrow().passwordHash();
    }
}
