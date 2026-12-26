import { firstValueFrom } from 'rxjs';
import { adapterAgainst, frontEndContract } from '../../../testing/front-end-contract';
import { HttpGames } from './http-games';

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
        response.jsonBody({ startingPosition: START, moves: [{ san: 'Nf3', position: AFTER_NF3 }] }))
      .executeTest(async (mockServer) => {
        await expect(replay(mockServer.url, '1. Nf3 *')).resolves.toEqual({
          kind: 'replayed',
          game: { startingPosition: START, moves: [{ san: 'Nf3', position: AFTER_NF3 }] },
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
});
