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

  @acceptance
  Scenario: A move of a variation is judged good
    Given the player has kept the game "e4 e5 Nf3"
    And the player proposes "Bc4 Nc6" instead of "2. Nf3"
    When the player judges "2. Bc4" of the variation as "good"
    Then "2. Bc4" of the variation is judged "good"
    And the kept game reads "1. e4 e5 2. Nf3 (2. Bc4 $1 Nc6) 1-0"
