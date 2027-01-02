@accounts
Feature: Create an account
  As the administrator of Chess Manager
  I want to create an account for a person I invite
  So that they can later sign in

  @acceptance
  Scenario: A person is given an account with a password of their own
    When the administrator creates the account "alice"
    Then the administrator is given a password for "alice"
    And the password of "alice" is not kept as written

  @acceptance
  Scenario: Two people cannot share a username
    Given the account "alice" exists
    When the administrator creates the account "Alice"
    Then the administrator is told that the username "alice" is already taken
    And "alice" keeps the first password
