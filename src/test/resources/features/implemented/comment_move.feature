@chessmoves
Feature: Comment a move
  As a chess player
  I want to write what I think of a move of a kept game
  So that I find it again when I replay the game

  @acceptance
  Scenario: A move is commented
    Given the player has kept the game "e4 e5 Nf3"
    When the player comments "2. Nf3" with "Le cavalier attaque le pion e5."
    Then the comment on "2. Nf3" is "Le cavalier attaque le pion e5."
