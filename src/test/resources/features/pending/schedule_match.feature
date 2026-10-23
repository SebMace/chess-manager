# Specified before it is implemented: the scenarios join the build gate (@acceptance) once they pass.
@competition @to_implement
Feature: Schedule a match
  As an administrator of Chess Manager
  I want to schedule a match of a round of a competition
  So that the teams know when and against whom they play

  Scenario: The administrator schedules a match of a round
    Given the competition "Nationale 4", organized by the league "Centre-Val de Loire" and played on 6 boards, has been created for the season 2026-2027
    And the club "Les Cavaliers de la Loire" has engaged a team in the competition "Nationale 4"
    And the club "Pithiviers Roque Club" has engaged a team in the competition "Nationale 4"
    When the administrator schedules, for the round 1 of the competition "Nationale 4" on 11 October 2026, the team 1 of the club "Les Cavaliers de la Loire" to receive the team 1 of the club "Pithiviers Roque Club"
    Then the round 1 of the competition "Nationale 4" has a match on 11 October 2026 in which the team 1 of the club "Les Cavaliers de la Loire" receives the team 1 of the club "Pithiviers Roque Club"
