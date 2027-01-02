@accounts
Feature: Create an account
  As the administrator of Chess Manager
  I want to create an account for a person I invite
  So that they can later sign in

  @acceptance
  Scenario: A person is given an account with a password of their own
    When the administrator creates the account "xavier"
    Then the administrator is given a password for "xavier"
    And the password of "xavier" is not kept as written

  @acceptance
  Scenario: Two people cannot share a username
    Given the account "xavier" exists
    When the administrator creates the account "Xavier"
    Then the administrator is told that the username "xavier" is already taken
    And "xavier" keeps the first password
