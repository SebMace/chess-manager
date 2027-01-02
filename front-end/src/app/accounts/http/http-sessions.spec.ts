import { MatchersV3 } from '@pact-foundation/pact';
import { firstValueFrom } from 'rxjs';
import { adapterAgainst, frontEndContract } from '../../../testing/front-end-contract';
import { HttpSessions } from './http-sessions';

const NOBODY = 'the account alice exists and nobody is signed in';
const FORM = 'application/x-www-form-urlencoded;charset=UTF-8';

// Pact takes a body that is not JSON as bytes; the tests run on Node, whose types the application does not load.
declare const Buffer: { from(text: string): any };

describe('HttpSessions', () => {
  const sessions = (url: string) => adapterAgainst(HttpSessions, url);

  it('tells who is signed in', () =>
    frontEndContract
      .addInteraction()
      .uponReceiving('the session of the person signed in')
      .withRequest('GET', '/api/session')
      .willRespondWith(200, (response) => response.jsonBody({ username: MatchersV3.string('alice') }))
      .executeTest(async (mockServer) => {
        await expect(firstValueFrom(sessions(mockServer.url).current())).resolves.toBe('alice');
      }));

  it('tells that nobody is signed in', () =>
    frontEndContract
      .addInteraction()
      .given(NOBODY)
      .uponReceiving('a question about the session when nobody is signed in')
      .withRequest('GET', '/api/session')
      .willRespondWith(401)
      .executeTest(async (mockServer) => {
        await expect(firstValueFrom(sessions(mockServer.url).current())).resolves.toBeNull();
      }));

  const signingIn = (description: string, password: string) =>
    frontEndContract
      .addInteraction()
      .given(NOBODY)
      .uponReceiving(description)
      .withRequest('POST', '/api/login', (request) =>
        request
        .body(FORM, Buffer.from(`username=alice&password=${password}`))
        // The bytes are compared as they are: Pact would otherwise guess the type of each field of the form.
        .matchingRules({ body: ['username', 'password'].map(
          (field) => ({ path: `$.${field}`, rules: [MatchersV3.equal(field)] })) }));

  it('signs in', () =>
    signingIn('a sign-in with the password of the account', 'the%20password%20of%20alice')
      .willRespondWith(204)
      .executeTest(async (mockServer) => {
        await expect(firstValueFrom(sessions(mockServer.url).signIn('alice', 'the password of alice')))
          .resolves.toBe('accepted');
      }));

  it('tells that the username or the password is refused', () =>
    signingIn('a sign-in with a wrong password', 'wrong')
      .willRespondWith(401)
      .executeTest(async (mockServer) => {
        await expect(firstValueFrom(sessions(mockServer.url).signIn('alice', 'wrong'))).resolves.toBe('refused');
      }));

  it('tells that too many attempts have been made', () =>
    frontEndContract
      .addInteraction()
      .given('too many wrong passwords have just been typed for the account bruno')
      .uponReceiving('a sign-in after too many failed attempts')
      .withRequest('POST', '/api/login', (request) =>
        request
          .body(FORM, Buffer.from('username=bruno&password=wrong'))
          .matchingRules({ body: ['username', 'password'].map(
            (field) => ({ path: `$.${field}`, rules: [MatchersV3.equal(field)] })) }))
      .willRespondWith(429)
      .executeTest(async (mockServer) => {
        await expect(firstValueFrom(sessions(mockServer.url).signIn('bruno', 'wrong'))).resolves.toBe('too-many');
      }));

  it('signs out', () =>
    frontEndContract
      .addInteraction()
      .uponReceiving('a sign-out')
      .withRequest('POST', '/api/logout')
      .willRespondWith(204)
      .executeTest(async (mockServer) => {
        await expect(firstValueFrom(sessions(mockServer.url).signOut())).resolves.toBeNull();
      }));
});
