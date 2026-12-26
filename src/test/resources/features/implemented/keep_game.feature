@chessmoves
Feature: Keep a game
  As a chess player
  I want the game I entered to be kept
  So that I find it again later

  @acceptance
  Scenario: A game is kept with its players and its result
    Given the player has entered the moves "e4 e5 Nf3"
    When the player keeps the game of "Alice Bernard" against "Hugo Dubois", won by white
    Then the kept game of "Alice Bernard" against "Hugo Dubois" reads "1. e4 e5 2. Nf3 1-0"

  @acceptance
  Scenario: A game is kept when nothing is known about it
    Given the player has entered the moves "e4"
    When the player keeps the game without naming the players, its result unknown
    Then the kept game of unknown players reads "1. e4 *"
