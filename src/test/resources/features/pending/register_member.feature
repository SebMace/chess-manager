# Only scenarios tagged @acceptance are connected to Cucumber step definitions.
# Missing-license rejection is implemented; the remaining scenarios still await bindings.
@club_management @to_implement
@membership
Feature: Register a licensed member of a club
  As a club administrator
  I want to register licensed people affiliated with my club as members
  So that membership reflects their license and seasonal affiliation

  @acceptance
  Scenario: An administrator registers a licensed player as a member of a club
    Given an administrator has created the club "U.S. Orléans.Echecs"
    When an administrator registers Camille Martin, whose FFE identifier is "K58213", as a member of "U.S. Orléans.Echecs" for the 2026-2027 season with an A license
    Then Camille Martin is a member of "U.S. Orléans.Echecs" for the 2026-2027 season with an A license
    And the FFE identifier of Camille Martin is "K58213"

  @acceptance
  Scenario: A player whose FFE identifier is already known is not registered twice
    Given an administrator has created the club "U.S. Orléans.Echecs"
    And an administrator has created the club "Échiquier fictif d'Olivet"
    And an administrator registers Camille Martin, whose FFE identifier is "K58213", as a member of "U.S. Orléans.Echecs" for the 2026-2027 season with an A license
    When an administrator attempts to register Alex Durand with the same FFE identifier "K58213" as a member of "Échiquier fictif d'Olivet"
    Then the administrator is told that a player is already registered with this FFE identifier
    And Alex Durand is not a member of "Échiquier fictif d'Olivet"

  Scenario Outline: Register a member with an FFE license
    Given Orléans is a club managed by the application
    And Camille has an FFE identifier and a license of type <type>
    And Camille is not yet affiliated for the 2026-2027 season
    When Camille is registered as a member of Orléans for that season
    Then Camille is a member of Orléans for that season
    And Camille retains the same internal identity and FFE identifier

    Examples:
      | type |
      | A    |
      | B    |

  @acceptance
  Scenario: Reject registration of a member without a license
    Given Camille has neither an A license nor a B license
    When an attempt is made to create Camille as a member
    Then member creation is rejected
    And no member is created

  Scenario: Reject registration of a member without an FFE identifier
    Given an A license is supplied for Camille without an FFE identifier
    When an attempt is made to create Camille as a member
    Then member creation is rejected
    And no member is created
