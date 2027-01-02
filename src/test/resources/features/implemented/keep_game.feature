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
  Scenario: A game is kept with the ratings of the players who are named
    Given the player has entered the moves "e4"
    When the player keeps the game of "Bernard, Alice" rated 1850 against a player left unnamed, won by white
    Then the kept game tells that white is rated 1850 and tells no rating for black

  @acceptance
  Scenario: A game is kept when nothing is known about it
    Given the player has entered the moves "e4"
    When the player keeps the game without naming the players, its result unknown
    Then the kept game of unknown players reads "1. e4 *"

  @acceptance
  Scenario: A game saved for later is taken up again and finished
    Given a game still going on is saved with the moves "e4 e5"
    When the player finishes it with the moves "e4 e5 Nf3", won by white
    Then the only kept game reads "1. e4 e5 2. Nf3 1-0"

  @acceptance
  Scenario: A game that is over is not written over
    Given the player has kept a game won by white with the moves "e4 e5"
    When the player saves "e4" for later over it
    Then the player is told that the game is already over
    And the only kept game reads "1. e4 e5 1-0"

  @acceptance
  Scenario: The players saved with a game can no longer be changed
    Given a game still going on is saved with the players "Bernard, Alice" and "NN"
    When the player finishes it naming "Dubois, Hugo" instead of "Bernard, Alice"
    Then the player is told that the players of the game are already set
