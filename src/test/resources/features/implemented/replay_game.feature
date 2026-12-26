@chessmoves
Feature: Replay a game from its PGN
  As a chess player
  I want to replay a game from its PGN
  So that I can follow it move by move

  @acceptance
  Scenario: A game without any move stays at the starting position
    When the player replays the PGN "*"
    Then the game starts from the standard position
    And the game has no move

  @acceptance
  Scenario: Each move leads to a new position
    When the player replays the PGN "1. Nf3 Nf6 *"
    Then the game starts from the standard position
    And the player sees these moves, each with the position it leads to:
      | move | position                                                      |
      | Nf3  | rnbqkbnr/pppppppp/8/8/8/5N2/PPPPPPPP/RNBQKB1R b KQkq - 1 1    |
      | Nf6  | rnbqkb1r/pppppppp/5n2/8/8/5N2/PPPPPPPP/RNBQKB1R w KQkq - 2 2  |

  @acceptance
  Scenario: A game can start from another position
    When the player replays this PGN:
      """
      [SetUp "1"]
      [FEN "8/P6k/8/8/8/8/8/K7 w - - 0 1"]

      1. a8=Q *
      """
    Then the game starts from the position "8/P6k/8/8/8/8/8/K7 w - - 0 1"
    And the player sees these moves, each with the position it leads to:
      | move | position                        |
      | a8=Q | Q7/7k/8/8/8/8/8/K7 b - - 0 1    |

  @acceptance
  Scenario Outline: The player sees how the game ended
    When the player replays the PGN "<pgn>"
    Then the player sees that <ending>

    Examples:
      | pgn              | ending               |
      | 1. e4 e5 1-0     | White won            |
      | 1. e4 e5 0-1     | Black won            |
      | 1. e4 e5 1/2-1/2 | the game was drawn   |
      | 1. e4 e5 *       | no result is written |

  @acceptance
  Scenario: A move that the rules forbid stops the replay
    When the player replays the PGN "1. Nf3 Nf6 2. e5 *"
    Then the player is told that the move 2. e5 is illegal

  @acceptance
  Scenario: A text that tells no game is refused
    When the player replays the PGN "this is not a game"
    Then the player is told that the PGN must tell exactly one game
