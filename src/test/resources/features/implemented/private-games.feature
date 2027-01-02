@chessmoves
Feature: Keep one's games to oneself
  As a player
  I want the games I keep to be mine
  So that nobody else reads or changes them

  Background:
    Given "Alice" has kept a game she can still annotate

  @acceptance
  Scenario: A player does not find the games of another player
    When "Bruno" looks for their games
    Then "Bruno" finds no game

  @acceptance
  Scenario: The game of another player cannot be read or annotated
    When "Bruno" tries to read and annotate the game of "Alice"
    Then "Bruno" does not find the game
    And "Alice" finds her game as she left it

  @acceptance
  Scenario: The game of another player cannot be deleted or written over
    When "Bruno" tries to delete and to finish the game of "Alice"
    Then "Alice" finds her game as she left it
