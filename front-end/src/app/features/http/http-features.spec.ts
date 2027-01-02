import { MatchersV3 } from '@pact-foundation/pact';
import { firstValueFrom } from 'rxjs';
import { adapterAgainst, frontEndContract } from '../../../testing/front-end-contract';
import { HttpFeatures } from './http-features';

describe('HttpFeatures', () => {
  it('tells whether clubs and competitions are open', () =>
    frontEndContract
      .addInteraction()
      .uponReceiving('a question about what is open')
      .withRequest('GET', '/api/features')
      .willRespondWith(200, (response) => response.jsonBody({ clubsAndCompetitions: MatchersV3.boolean(true) }))
      .executeTest(async (mockServer) => {
        await expect(firstValueFrom(adapterAgainst(HttpFeatures, mockServer.url).clubsAndCompetitions())).resolves.toBe(true);
      }));
});
