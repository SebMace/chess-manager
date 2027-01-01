@chessmoves
Feature: Judge a move
  As a chess player
  I want to say how good a move of a kept game was
  So that I find my judgement again when I replay it

  @acceptance
  Scenario: A move is judged good
    Given the player has kept the game "e4 e5 Nf3"
    When the player judges "2. Nf3" as "good"
    Then "2. Nf3" is judged "good"
