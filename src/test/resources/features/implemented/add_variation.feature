@chessmoves
Feature: Add a variation to a game
  As a chess player
  I want to propose other moves on a kept game
  So that I keep what could have been played

  @acceptance
  Scenario: Another move is proposed instead of one that was played
    Given the player has kept the game "e4 e5 Nf3"
    When the player proposes "Bc4" instead of "2. Nf3"
    Then the kept game reads "1. e4 e5 2. Nf3 (2. Bc4) 1-0"

  @acceptance
  Scenario: No line is proposed on a game still being entered
    Given the player has saved for later the game "e4 e5"
    When the player proposes "d4" instead of "1. e4"
    Then the player is told to finish entering the game first
    And the kept game reads "1. e4 e5 *"
