import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { MatchersV3 } from '@pact-foundation/pact';
import { firstValueFrom } from 'rxjs';
import { adapterAgainst, frontEndContract } from '../../../testing/front-end-contract';
import { HttpGames } from './http-games';
import { GameAlreadyOver, PlayersAlreadySet } from '../ports/games';

const START = 'rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1';
const AFTER_NF3 = 'rnbqkbnr/pppppppp/8/8/8/5N2/PPPPPPPP/RNBQKB1R b KQkq - 1 1';

describe('HttpGames', () => {
  const replaying = (description: string, pgn: string) =>
    frontEndContract
      .addInteraction()
      .uponReceiving(description)
      .withRequest('POST', '/api/games/replay', (request) => request.jsonBody({ pgn }));

  const replay = (url: string, pgn: string) => firstValueFrom(adapterAgainst(HttpGames, url).replay(pgn));

  it('replays a game', () =>
    replaying('the replay of a game', '1. Nf3 *')
      .willRespondWith(200, (response) =>
        response.jsonBody({ startingPosition: START, moves: [{ san: 'Nf3', position: AFTER_NF3 }], result: 'UNKNOWN' }))
      .executeTest(async (mockServer) => {
        await expect(replay(mockServer.url, '1. Nf3 *')).resolves.toEqual({
          kind: 'replayed',
          game: { startingPosition: START, moves: [{ san: 'Nf3', position: AFTER_NF3 }] },
          result: 'UNKNOWN',
        });
      }));

  it('tells which move is illegal', () =>
    replaying('the replay of a game with an illegal move', '1. Nf3 Nf6 2. e5 *')
      .willRespondWith(400, (response) => response.jsonBody({ illegalMove: '2. e5' }))
      .executeTest(async (mockServer) => {
        await expect(replay(mockServer.url, '1. Nf3 Nf6 2. e5 *'))
          .resolves.toEqual({ kind: 'illegal-move', move: '2. e5' });
      }));

  it('tells that the text cannot be read as a game', () =>
    replaying('the replay of a text that tells no game', 'this is not a game')
      .willRespondWith(400)
      .executeTest(async (mockServer) => {
        await expect(replay(mockServer.url, 'this is not a game')).resolves.toEqual({ kind: 'unreadable' });
      }));

  const AFTER_E4 = 'rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR b KQkq e3 0 1';

  const entering = (description: string, moves: string[], from: string, to: string) =>
    frontEndContract
      .addInteraction()
      .uponReceiving(description)
      .withRequest('POST', '/api/games/moves', (request) =>
        request.jsonBody({ moves, from, to, promotion: 'NONE' }));

  const enter = (url: string, moves: string[], from: string, to: string) =>
    firstValueFrom(adapterAgainst(HttpGames, url).enter(moves, { from, to, promotion: 'NONE' }));

  it('writes down a move made on the board', () =>
    entering('a move made on the board', [], 'e2', 'e4')
      .willRespondWith(200, (response) =>
        response.jsonBody({ startingPosition: START, moves: [{ san: 'e4', position: AFTER_E4 }] }))
      .executeTest(async (mockServer) => {
        await expect(enter(mockServer.url, [], 'e2', 'e4')).resolves.toEqual({
          kind: 'entered',
          game: { startingPosition: START, moves: [{ san: 'e4', position: AFTER_E4 }] },
        });
      }));

  it('writes down a checkmate, which its notation marks', () => {
    const moves = [
      { san: 'f3', position: 'rnbqkbnr/pppppppp/8/8/8/5P2/PPPPP1PP/RNBQKBNR b KQkq - 0 1' },
      { san: 'e5', position: 'rnbqkbnr/pppp1ppp/8/4p3/8/5P2/PPPPP1PP/RNBQKBNR w KQkq e6 0 2' },
      { san: 'g4', position: 'rnbqkbnr/pppp1ppp/8/4p3/6P1/5P2/PPPPP2P/RNBQKBNR b KQkq g3 0 2' },
      { san: 'Qh4#', position: 'rnb1kbnr/pppp1ppp/8/4p3/6Pq/5P2/PPPPP2P/RNBQKBNR w KQkq - 1 3' },
    ];
    return entering('a move that checkmates', ['f3', 'e5', 'g4'], 'd8', 'h4')
      .willRespondWith(200, (response) => response.jsonBody({ startingPosition: START, moves }))
      .executeTest(async (mockServer) => {
        await expect(enter(mockServer.url, ['f3', 'e5', 'g4'], 'd8', 'h4')).resolves.toEqual({
          kind: 'entered',
          game: { startingPosition: START, moves },
        });
      });
  });

  it('tells that the move made on the board is illegal', () =>
    entering('an illegal move made on the board', [], 'e2', 'e5')
      .willRespondWith(400, (response) => response.jsonBody({ refusal: 'illegal-move' }))
      .executeTest(async (mockServer) => {
        await expect(enter(mockServer.url, [], 'e2', 'e5')).resolves.toEqual({ kind: 'illegal-move' });
      }));

  it('asks which piece a pawn becomes', () => {
    const moves = ['b4', 'a5', 'bxa5', 'Nc6', 'a6', 'Nf6', 'axb7', 'Ng8'];
    return entering('a pawn reaching the last rank', moves, 'b7', 'a8')
      .willRespondWith(400, (response) => response.jsonBody({ refusal: 'promotion-required' }))
      .executeTest(async (mockServer) => {
        await expect(enter(mockServer.url, moves, 'b7', 'a8')).resolves.toEqual({ kind: 'promotion-required' });
      });
  });

  const choosing = (description: string, moves: string[], to: string) =>
    frontEndContract
      .addInteraction()
      .uponReceiving(description)
      .withRequest('POST', '/api/games/moves/to', (request) =>
        request.jsonBody({ moves, to, promotion: 'NONE' }));

  const choose = (url: string, moves: string[], to: string) =>
    firstValueFrom(adapterAgainst(HttpGames, url).enterTo(moves, to, 'NONE'));

  it('moves the only piece that reaches the square chosen', () =>
    choosing('a square that one piece reaches', [], 'e4')
      .willRespondWith(200, (response) =>
        response.jsonBody({ startingPosition: START, moves: [{ san: 'e4', position: AFTER_E4 }] }))
      .executeTest(async (mockServer) => {
        await expect(choose(mockServer.url, [], 'e4')).resolves.toMatchObject({ kind: 'entered' });
      }));

  it('tells that several pieces reach the square chosen', () =>
    choosing('a square that several pieces reach', [], 'c3')
      .willRespondWith(400, (response) => response.jsonBody({ refusal: 'several-pieces' }))
      .executeTest(async (mockServer) => {
        await expect(choose(mockServer.url, [], 'c3')).resolves.toEqual({ kind: 'several-pieces' });
      }));

  it('tells that no piece reaches the square chosen', () =>
    choosing('a square that no piece reaches', [], 'e5')
      .willRespondWith(400, (response) => response.jsonBody({ refusal: 'no-piece' }))
      .executeTest(async (mockServer) => {
        await expect(choose(mockServer.url, [], 'e5')).resolves.toEqual({ kind: 'no-piece' });
      }));

  it('keeps a game', () => {
    const game = {
      moves: ['e4'], white: 'Bernard, Alice', black: 'Dubois, Hugo', result: 'WHITE_WINS', whiteElo: 1850, blackElo: 2100,
    } as const;
    const id = '5d3c5b0e-6a52-4f3f-9c57-2a1d8c1b7f10';
    return frontEndContract
      .addInteraction()
      .uponReceiving('a game to keep')
      .withRequest('POST', '/api/games', (request) => request.jsonBody(game))
      .willRespondWith(201, (response) =>
        response.jsonBody({ id: MatchersV3.uuid(id), pgn: MatchersV3.string('1. e4 1-0') }))
      .executeTest(async (mockServer) => {
        await expect(firstValueFrom(adapterAgainst(HttpGames, mockServer.url).keep(game)))
          .resolves.toEqual({ id, pgn: '1. e4 1-0' });
      });
  });

  it('keeps again a game kept unfinished', () => {
    const game = { moves: ['e4', 'e5'], white: 'Alice Bernard', black: 'Hugo Dubois', result: 'UNKNOWN' } as const;
    const id = '5d3c5b0e-6a52-4f3f-9c57-2a1d8c1b7f10';
    return frontEndContract
      .addInteraction()
      .given('an unfinished game is kept')
      .uponReceiving('a kept game to keep again')
      .withRequest('PUT', MatchersV3.fromProviderState('/api/games/${gameId}', `/api/games/${id}`),
        (request) => request.jsonBody(game))
      .willRespondWith(200, (response) =>
        response.jsonBody({ id: MatchersV3.uuid(id), pgn: MatchersV3.string('1. e4 e5 *') }))
      .executeTest(async (mockServer) => {
        await expect(firstValueFrom(adapterAgainst(HttpGames, mockServer.url).keepAgain(id, game)))
          .resolves.toEqual({ id, pgn: '1. e4 e5 *' });
      });
  });

  it('tells that the players saved with a game are not changed', () => {
    const id = '5d3c5b0e-6a52-4f3f-9c57-2a1d8c1b7f10';
    const game = { moves: ['e4'], white: 'Durand, Alice', black: 'NN', result: 'UNKNOWN' } as const;
    return frontEndContract
      .addInteraction()
      .given('a game still going on is kept with its players')
      .uponReceiving('a request to change the players of a game')
      .withRequest('PUT', MatchersV3.fromProviderState('/api/games/${gameId}', `/api/games/${id}`), (request) =>
        request.jsonBody(game))
      .willRespondWith(409, (response) => response.jsonBody({ refusal: 'players-set' }))
      .executeTest(async (mockServer) => {
        await expect(firstValueFrom(adapterAgainst(HttpGames, mockServer.url).keepAgain(id, game)))
          .rejects.toBeInstanceOf(PlayersAlreadySet);
      });
  });

  it('tells that a game already over is not written over', () => {
    const id = '5d3c5b0e-6a52-4f3f-9c57-2a1d8c1b7f10';
    const game = { moves: ['e4'], white: 'Alice Bernard', black: 'Hugo Dubois', result: 'UNKNOWN' } as const;
    return frontEndContract
      .addInteraction()
      .given('a game of Alice Bernard against Hugo Dubois is kept')
      .uponReceiving('a request to save a game that is already over')
      .withRequest('PUT', MatchersV3.fromProviderState('/api/games/${gameId}', `/api/games/${id}`), (request) =>
        request.jsonBody(game))
      .willRespondWith(409, (response) => response.jsonBody({ refusal: 'game-over' }))
      .executeTest(async (mockServer) => {
        await expect(firstValueFrom(adapterAgainst(HttpGames, mockServer.url).keepAgain(id, game)))
          .rejects.toBeInstanceOf(GameAlreadyOver);
      });
  });

  const GAME_ID = '5d3c5b0e-6a52-4f3f-9c57-2a1d8c1b7f10';

  it('lists the games kept', () => {
    const game = { id: GAME_ID, white: 'Alice Bernard', black: 'Hugo Dubois', result: 'WHITE_WINS', pgn: '1. e4 1-0' } as const;
    return frontEndContract
      .addInteraction()
      .given('a game of Alice Bernard against Hugo Dubois is kept')
      .uponReceiving('a request for the games kept')
      .withRequest('GET', '/api/games')
      .willRespondWith(200, (response) =>
        response.jsonBody(MatchersV3.eachLike({
          id: MatchersV3.uuid(game.id),
          white: game.white,
          black: game.black,
          result: game.result,
          pgn: MatchersV3.string(game.pgn),
        })))
      .executeTest(async (mockServer) => {
        await expect(firstValueFrom(adapterAgainst(HttpGames, mockServer.url).kept())).resolves.toEqual([game]);
      });
  });

  const AFTER_D4 = 'rnbqkbnr/pppppppp/8/8/3P4/8/PPP1PPPP/RNBQKBNR b KQkq d3 0 1';

  it('gives the lines proposed on a kept game', () => {
    const proposed = { pgn: '1. e4 (1. d4) 1-0', variations: [{ insteadOf: 1, moves: [{ san: 'd4', position: AFTER_D4 }] }] };
    return frontEndContract
      .addInteraction()
      .given('a line is proposed instead of the first move of a kept game')
      .uponReceiving('a request for the lines proposed on a kept game')
      .withRequest('GET', MatchersV3.fromProviderState('/api/games/${gameId}/variations', `/api/games/${GAME_ID}/variations`))
      .willRespondWith(200, (response) =>
        response.jsonBody({
          pgn: MatchersV3.string(proposed.pgn),
          variations: MatchersV3.eachLike({ insteadOf: 1, moves: MatchersV3.eachLike({ san: 'd4', position: AFTER_D4 }) }),
        }))
      .executeTest(async (mockServer) => {
        await expect(firstValueFrom(adapterAgainst(HttpGames, mockServer.url).variationsOf(GAME_ID))).resolves.toEqual(proposed);
      });
  });

  it('tells that a game is not one of those of the player', () =>
    frontEndContract
      .addInteraction()
      .given('a game is kept by another player')
      .uponReceiving('a request for the lines proposed on a game of another player')
      .withRequest('GET', MatchersV3.fromProviderState('/api/games/${gameId}/variations', `/api/games/${GAME_ID}/variations`))
      .willRespondWith(404)
      .executeTest(async (mockServer) => {
        await expect(firstValueFrom(adapterAgainst(HttpGames, mockServer.url).variationsOf(GAME_ID)))
          .rejects.toMatchObject({ status: 404 });
      }));

  it('gives what is said about the moves of the lines proposed', () => {
    const move = { san: 'd4', position: AFTER_D4, judgement: 'GOOD', comment: 'Autre centre.' } as const;
    return frontEndContract
      .addInteraction()
      .given('the move proposed instead of the first move of a kept game is judged good and commented')
      .uponReceiving('a request for the annotated lines proposed on a kept game')
      .withRequest('GET', MatchersV3.fromProviderState('/api/games/${gameId}/variations', `/api/games/${GAME_ID}/variations`))
      .willRespondWith(200, (response) =>
        response.jsonBody({ pgn: MatchersV3.string('1. e4 (1. d4 $1 {Autre centre.}) 1-0'), variations: [{ insteadOf: 1, moves: [move] }] }))
      .executeTest(async (mockServer) => {
        const { variations } = await firstValueFrom(adapterAgainst(HttpGames, mockServer.url).variationsOf(GAME_ID));
        expect(variations).toEqual([{ insteadOf: 1, moves: [move] }]);
      });
  });

  /** Annotates the first move of the line proposed instead of the first move of a kept game. */
  const annotatingAVariation = (description: string, annotation: 'judgement' | 'comment', method: 'PUT' | 'DELETE', body?: object) => {
    const route = `/variations/1/moves/1/${annotation}`;
    return frontEndContract
      .addInteraction()
      .given('a line is proposed instead of the first move of a kept game')
      .uponReceiving(description)
      .withRequest(method, MatchersV3.fromProviderState('/api/games/${gameId}' + route, `/api/games/${GAME_ID}${route}`),
        (request) => (body ? request.jsonBody(body) : request))
      .willRespondWith(200, (response) => response.jsonBody({ pgn: MatchersV3.string('1. e4 (1. d4) 1-0') }));
  };

  it.each<[string, 'PUT' | 'DELETE', 'GOOD' | undefined]>([
    ['the judgement of a move of a variation', 'PUT', 'GOOD'],
    ['the withdrawal of the judgement of a move of a variation', 'DELETE', undefined],
  ])('sends %s', (description, method, judgement) =>
    annotatingAVariation(description, 'judgement', method, judgement && { judgement })
      .executeTest(async (mockServer) => {
        await expect(firstValueFrom(adapterAgainst(HttpGames, mockServer.url)
          .judgeInVariation(GAME_ID, { insteadOf: 1, step: 1 }, judgement))).resolves.toEqual({ pgn: '1. e4 (1. d4) 1-0' });
      }));

  it.each<[string, 'PUT' | 'DELETE', string]>([
    ['the comment of a move of a variation', 'PUT', 'Autre centre.'],
    ['the withdrawal of the comment of a move of a variation', 'DELETE', ' '],
  ])('sends %s', (description, method, comment) =>
    annotatingAVariation(description, 'comment', method, comment.trim() ? { comment } : undefined)
      .executeTest(async (mockServer) => {
        await expect(firstValueFrom(adapterAgainst(HttpGames, mockServer.url)
          .commentInVariation(GAME_ID, { insteadOf: 1, step: 1 }, comment))).resolves.toEqual({ kind: 'kept', pgn: '1. e4 (1. d4) 1-0' });
      }));

  const proposing = (description: string, moves: string[]) =>
    frontEndContract
      .addInteraction()
      .given('a game of Alice Bernard against Hugo Dubois is kept')
      .uponReceiving(description)
      .withRequest('PUT', MatchersV3.fromProviderState('/api/games/${gameId}/variations/1', `/api/games/${GAME_ID}/variations/1`),
        (request) => request.jsonBody({ moves }));

  const propose = (url: string, moves: string[]) => firstValueFrom(adapterAgainst(HttpGames, url).propose(GAME_ID, 1, moves));

  it('keeps the line proposed instead of a move', () =>
    proposing('a line proposed instead of a move', ['d4'])
      .willRespondWith(200, (response) => response.jsonBody({ pgn: MatchersV3.string('1. e4 (1. d4) 1-0') }))
      .executeTest(async (mockServer) => {
        await expect(propose(mockServer.url, ['d4'])).resolves.toEqual({ kind: 'kept', pgn: '1. e4 (1. d4) 1-0' });
      }));

  it('tells that the line proposed starts with the move played', () =>
    proposing('a line that starts with the move played', ['e4'])
      .willRespondWith(400, (response) => response.jsonBody({ refusal: 'same-as-played' }))
      .executeTest(async (mockServer) => {
        await expect(propose(mockServer.url, ['e4'])).resolves.toEqual({ kind: 'same-as-played' });
      }));

  it('gives the judgements of the moves of a kept game', () =>
    frontEndContract
      .addInteraction()
      .given('the first move of a kept game is judged good')
      .uponReceiving('a request for the judgements of a kept game')
      .withRequest('GET', MatchersV3.fromProviderState('/api/games/${gameId}/judgements', `/api/games/${GAME_ID}/judgements`))
      .willRespondWith(200, (response) => response.jsonBody(MatchersV3.eachLike({ move: 1, judgement: 'GOOD' })))
      .executeTest(async (mockServer) => {
        await expect(firstValueFrom(adapterAgainst(HttpGames, mockServer.url).judgementsOf(GAME_ID)))
          .resolves.toEqual([{ move: 1, judgement: 'GOOD' }]);
      }));

  const judging = (description: string, method: 'PUT' | 'DELETE', judgement?: 'GOOD') =>
    frontEndContract
      .addInteraction()
      .given('a game of Alice Bernard against Hugo Dubois is kept')
      .uponReceiving(description)
      .withRequest(method, MatchersV3.fromProviderState('/api/games/${gameId}/moves/1/judgement', `/api/games/${GAME_ID}/moves/1/judgement`),
        (request) => (judgement ? request.jsonBody({ judgement }) : request))
      .willRespondWith(200, (response) => response.jsonBody({ pgn: MatchersV3.string('1. e4 $1 1-0') }))
      .executeTest(async (mockServer) => {
        await expect(firstValueFrom(adapterAgainst(HttpGames, mockServer.url).judge(GAME_ID, 1, judgement)))
          .resolves.toEqual({ pgn: '1. e4 $1 1-0' });
      });

  it('keeps the judgement of a move', () => judging('the judgement of a move', 'PUT', 'GOOD'));

  it('withdraws the judgement of a move', () => judging('the withdrawal of the judgement of a move', 'DELETE'));

  it('gives the evaluations of the positions of a kept game', () =>
    frontEndContract
      .addInteraction()
      .given('the position after the first move of a kept game is evaluated as unclear')
      .uponReceiving('a request for the evaluations of a kept game')
      .withRequest('GET', MatchersV3.fromProviderState('/api/games/${gameId}/evaluations', `/api/games/${GAME_ID}/evaluations`))
      .willRespondWith(200, (response) => response.jsonBody(MatchersV3.eachLike({ move: 1, evaluation: 'UNCLEAR' })))
      .executeTest(async (mockServer) => {
        await expect(firstValueFrom(adapterAgainst(HttpGames, mockServer.url).evaluationsOf(GAME_ID)))
          .resolves.toEqual([{ move: 1, evaluation: 'UNCLEAR' }]);
      }));

  it.each<[string, 'PUT' | 'DELETE', 'WHITE_SLIGHTLY_BETTER' | undefined]>([
    ['the evaluation of a position', 'PUT', 'WHITE_SLIGHTLY_BETTER'],
    ['the withdrawal of the evaluation of a position', 'DELETE', undefined],
  ])('sends %s', (description, method, evaluation) =>
    frontEndContract
      .addInteraction()
      .given('a game of Alice Bernard against Hugo Dubois is kept')
      .uponReceiving(description)
      .withRequest(method, MatchersV3.fromProviderState('/api/games/${gameId}/moves/1/evaluation', `/api/games/${GAME_ID}/moves/1/evaluation`),
        (request) => (evaluation ? request.jsonBody({ evaluation }) : request))
      .willRespondWith(200, (response) => response.jsonBody({ pgn: MatchersV3.string('1. e4 $14 1-0') }))
      .executeTest(async (mockServer) => {
        await expect(firstValueFrom(adapterAgainst(HttpGames, mockServer.url).evaluate(GAME_ID, 1, evaluation)))
          .resolves.toEqual({ pgn: '1. e4 $14 1-0' });
      }));

  it('gives the comments of the moves of a kept game', () =>
    frontEndContract
      .addInteraction()
      .given('the first move of a kept game is commented')
      .uponReceiving('a request for the comments of a kept game')
      .withRequest('GET', MatchersV3.fromProviderState('/api/games/${gameId}/comments', `/api/games/${GAME_ID}/comments`))
      .willRespondWith(200, (response) => response.jsonBody(MatchersV3.eachLike({ move: 1, comment: 'Prend le centre.' })))
      .executeTest(async (mockServer) => {
        await expect(firstValueFrom(adapterAgainst(HttpGames, mockServer.url).commentsOf(GAME_ID)))
          .resolves.toEqual([{ move: 1, comment: 'Prend le centre.' }]);
      }));

  const commenting = (description: string, method: 'PUT' | 'DELETE', comment?: string) =>
    frontEndContract
      .addInteraction()
      .given('a game of Alice Bernard against Hugo Dubois is kept')
      .uponReceiving(description)
      .withRequest(method, MatchersV3.fromProviderState('/api/games/${gameId}/moves/1/comment', `/api/games/${GAME_ID}/moves/1/comment`),
        (request) => (comment ? request.jsonBody({ comment }) : request))
      .willRespondWith(200, (response) => response.jsonBody({ pgn: MatchersV3.string('1. e4 {Prend le centre.} 1-0') }))
      .executeTest(async (mockServer) => {
        await expect(firstValueFrom(adapterAgainst(HttpGames, mockServer.url).comment(GAME_ID, 1, comment ?? '')))
          .resolves.toEqual({ kind: 'kept', pgn: '1. e4 {Prend le centre.} 1-0' });
      });

  it('keeps the comment of a move', () => commenting('the comment of a move', 'PUT', 'Prend le centre.'));

  it('withdraws the comment of a move left blank', () => commenting('the withdrawal of the comment of a move', 'DELETE'));

  it('tells that a comment cannot be written down', () =>
    frontEndContract
      .addInteraction()
      .given('a game of Alice Bernard against Hugo Dubois is kept')
      .uponReceiving('a comment that a PGN cannot hold')
      .withRequest('PUT', MatchersV3.fromProviderState('/api/games/${gameId}/moves/1/comment', `/api/games/${GAME_ID}/moves/1/comment`),
        (request) => request.jsonBody({ comment: 'Bien }' }))
      .willRespondWith(400, (response) => response.jsonBody({ refusal: 'unwritable-comment' }))
      .executeTest(async (mockServer) => {
        await expect(firstValueFrom(adapterAgainst(HttpGames, mockServer.url).comment(GAME_ID, 1, 'Bien }')))
          .resolves.toEqual({ kind: 'unwritable' });
      }));

  it('deletes a kept game', () =>
    frontEndContract
      .addInteraction()
      .given('a game of Alice Bernard against Hugo Dubois is kept')
      .uponReceiving('the deletion of a kept game')
      // The identifier of the game is generated by the back-end, which injects it from the provider state.
      .withRequest('DELETE', MatchersV3.fromProviderState('/api/games/${gameId}', `/api/games/${GAME_ID}`))
      .willRespondWith(204)
      .executeTest(async (mockServer) => {
        await expect(firstValueFrom(adapterAgainst(HttpGames, mockServer.url).delete(GAME_ID))).resolves.toBeNull();
      }));
});

describe('HttpGames under a path', () => {
  it('asks for the kept games relative to where the application is served', () => {
    TestBed.configureTestingModule({
      providers: [HttpGames, provideHttpClient(), provideHttpClientTesting()],
    });

    TestBed.inject(HttpGames).kept().subscribe();

    TestBed.inject(HttpTestingController).expectOne('api/games');
  });
});
