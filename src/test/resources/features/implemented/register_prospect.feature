@club_management
@prospects
Feature: Register a prospect of a club
  As a club administrator
  I want to register a person interested in the club who has no license yet
  So that the club can keep in touch with them until they take one

  @acceptance
  Scenario: A prospect can be registered without an email address
    Given an administrator has created the club "U.S. Orléans.Echecs"
    When an administrator registers Camille Martin as a prospect of "U.S. Orléans.Echecs" without an email address
    Then Camille Martin is a prospect of "U.S. Orléans.Echecs"
    And no email address is known for Camille Martin

  @acceptance
  Scenario: A prospect cannot be registered without a last name
    Given an administrator has created the club "U.S. Orléans.Echecs"
    When an administrator attempts to register "Camille" without a last name as a prospect of "U.S. Orléans.Echecs"
    Then the registration of the prospect is refused
    And nobody is registered as a prospect of "U.S. Orléans.Echecs"

  @acceptance
  Scenario: A prospect cannot be registered with a club the application does not know
    When an administrator attempts to register Camille Martin as a prospect of a club the application does not know
    Then the administrator is told that the club of the prospect is unknown
