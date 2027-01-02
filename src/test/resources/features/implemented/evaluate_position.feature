@chessmoves
Feature: Evaluate a position
  As a chess player
  I want to say who stands better in a position of a kept game
  So that I find my evaluation again when I replay it

  @acceptance
  Scenario: A position is evaluated
    Given the player has kept the game "e4 e5 Nf3"
    When the player evaluates the position after "2. Nf3" as "white slightly better"
    Then the position after "2. Nf3" is evaluated "white slightly better"

  @acceptance
  Scenario: No position is evaluated in a game still being entered
    Given the player has saved for later the game "e4 e5"
    When the player evaluates the position after "1. e4" as "equal"
    Then the player is told to finish entering the game first
    And the kept game reads "1. e4 e5 *"
