@chessmoves
Feature: Enter a game move by move
  As a chess player
  I want to enter a game by playing its moves on a board
  So that I have it written down without knowing the notation

  @acceptance
  Scenario: A move played on the board is written down
    Given a game where no move has been played
    When the player moves from "g1" to "f3"
    Then the game reads "Nf3"

  @acceptance
  Scenario: A move that the rules forbid is not written down
    Given a game where no move has been played
    When the player moves from "e2" to "e5"
    Then the player is told that moving from "e2" to "e5" is illegal
    And the game reads ""

  @acceptance
  Scenario: A pawn reaching the last rank waits for the player's choice
    Given a game that reads "b4 a5 bxa5 Nc6 a6 Nf6 axb7 Ng8"
    When the player moves from "b7" to "a8"
    Then the player is asked which piece the pawn becomes on "a8"

  @acceptance
  Scenario: The pawn becomes the chosen piece
    Given a game that reads "b4 a5 bxa5 Nc6 a6 Nf6 axb7 Ng8"
    When the player moves from "b7" to "a8" and chooses a knight
    Then the game reads "b4 a5 bxa5 Nc6 a6 Nf6 axb7 Ng8 bxa8=N"

  @acceptance
  Scenario: Choosing a square that only one piece reaches moves that piece
    Given a game that reads "c4 c5"
    When the player chooses the square "c3"
    Then the game reads "c4 c5 Nc3"

  @acceptance
  Scenario: Choosing a square that several pieces reach leaves the choice of the piece
    Given a game where no move has been played
    When the player chooses the square "c3"
    Then the player is told that several pieces can move to "c3"
    And the game reads ""
