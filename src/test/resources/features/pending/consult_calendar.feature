# Specified before it is implemented: the scenarios join the build gate (@acceptance) once they pass.
@competition @to_implement
Feature: Consult the calendar of a competition
  As an administrator of Chess Manager
  I want to see the rounds of a competition with their matches
  So that I know when and against whom each team plays

  Scenario: The administrator sees a round to be played with its match
    Given the competition "Nationale 4", organized by the league "Centre-Val de Loire" and played on 6 boards, has been created for the season 2026-2027
    And the club "Les Cavaliers de la Loire" has engaged a team in the competition "Nationale 4"
    And the club "Pithiviers Roque Club" has engaged a team in the competition "Nationale 4"
    And a match of the round 1 of the competition "Nationale 4" is scheduled on 11 October 2026, the team 1 of the club "Les Cavaliers de la Loire" receiving the team 1 of the club "Pithiviers Roque Club"
    When the administrator consults the calendar of the competition "Nationale 4"
    Then the administrator sees the round 1, to be played, with a match on 11 October 2026 in which the team 1 of the club "Les Cavaliers de la Loire" receives the team 1 of the club "Pithiviers Roque Club"
