@chessmoves
Feature: Consult and delete the kept games
  As a chess player
  I want to find the games I kept and delete those I no longer want
  So that my games stay at hand

  @acceptance
  Scenario: A kept game is found again with its players and its result
    Given a kept game of "Alice Bernard" against "Hugo Dubois", won by white
    When the player consults the kept games
    Then the kept games are "Alice Bernard - Hugo Dubois 1-0"

  @acceptance
  Scenario: A deleted game is no longer kept
    Given a kept game of "Alice Bernard" against "Hugo Dubois", won by white
    And a kept game of "Inès Petit" against "Louis Roux", won by white
    When the player deletes the game of "Alice Bernard" against "Hugo Dubois"
    And the player consults the kept games
    Then the kept games are "Inès Petit - Louis Roux 1-0"
