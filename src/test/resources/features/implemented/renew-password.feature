@accounts
Feature: Renew a password
  As the administrator of Chess Manager
  I want to give a new password to a person who has an account
  So that a lost password does not cost them their account

  @acceptance
  Scenario: A person is given a new password
    Given the account "alice" exists
    When the administrator renews the password of "Alice"
    Then the administrator is given a new password for "alice"
    And the new password of "alice" replaces the previous one

  @acceptance
  Scenario: Only an existing account has a password to renew
    When the administrator renews the password of "bruno"
    Then the administrator is told that there is no account "bruno"
