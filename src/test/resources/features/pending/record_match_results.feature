# Specified before it is implemented: the scenarios join the build gate (@acceptance) once they pass.
@competition @to_implement
Feature: Record the results of a match
  As an administrator of Chess Manager
  I want to record the results of a match board by board
  So that the club keeps the memory of who played whom and how each game ended

  Scenario: The administrator records the six boards of a match
    Given the competition "Nationale 4", organized by the league "Centre-Val de Loire" and played on 6 boards, has been created for the season 2026-2027
    And the club "Les Cavaliers de la Loire" has engaged a team in the competition "Nationale 4"
    And the club "Pithiviers Roque Club" has engaged a team in the competition "Nationale 4"
    And a match of the round 1 of the competition "Nationale 4" is scheduled on 11 October 2026, the team 1 of the club "Les Cavaliers de la Loire" receiving the team 1 of the club "Pithiviers Roque Club"
    And the club "Les Cavaliers de la Loire" has the players:
      | player          | rating |
      | Bastien Durand  | 2092   |
      | Fabien Fournier | 2028   |
      | Antoine Robert  | 2009   |
      | Inès Leroy      | 1904   |
      | Alice Bernard   | 1871   |
      | Damien Michel   | 1839   |
    And the club "Pithiviers Roque Club" has the players:
      | player          | rating |
      | Hugo Moreau     | 2313   |
      | Élodie Morel    | 2049   |
      | Damien Roux     | 1897   |
      | Antoine Leroy   | 1836   |
      | Inès Lefebvre   | 1829   |
      | Bastien Laurent | 1773   |
    When the administrator records the results of the match of the round 1 of the competition "Nationale 4", board by board:
      | board | Les Cavaliers de la Loire | Pithiviers Roque Club | result |
      | 1     | Bastien Durand            | Hugo Moreau           | 0-1    |
      | 2     | Fabien Fournier           | Élodie Morel          | ½-½    |
      | 3     | Antoine Robert            | Damien Roux           | 1-0    |
      | 4     | Inès Leroy                | Antoine Leroy         | 0-1    |
      | 5     | Alice Bernard             | Inès Lefebvre         | ½-½    |
      | 6     | Damien Michel             | Bastien Laurent       | ½-½    |
    Then the match of the round 1 of the competition "Nationale 4" has these results, board by board:
      | board | white           | black           | result |
      | 1     | Bastien Durand  | Hugo Moreau     | 0-1    |
      | 2     | Élodie Morel    | Fabien Fournier | ½-½    |
      | 3     | Antoine Robert  | Damien Roux     | 1-0    |
      | 4     | Antoine Leroy   | Inès Leroy      | 0-1    |
      | 5     | Alice Bernard   | Inès Lefebvre   | ½-½    |
      | 6     | Bastien Laurent | Damien Michel   | ½-½    |
