import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClientTesting, HttpTestingController } from '@angular/common/http/testing';
import { HttpSessions } from '../http/http-sessions';
import { Sessions } from '../ports/sessions';
import { SignIn } from './sign-in';

describe('SignIn', () => {
  let fixture: ComponentFixture<SignIn>;
  let server: HttpTestingController;
  let page: HTMLElement;

  beforeEach(async () => {
    TestBed.configureTestingModule({
      providers: [provideHttpClientTesting(), { provide: Sessions, useClass: HttpSessions }],
    });
    fixture = TestBed.createComponent(SignIn);
    server = TestBed.inject(HttpTestingController);
    page = fixture.nativeElement as HTMLElement;
    await fixture.whenStable();
  });

  const inputs = () => Array.from(page.querySelectorAll('input'));

  async function signInWith(username: string, password: string): Promise<void> {
    const [name, secret] = inputs();
    name.value = username;
    secret.value = password;
    page.querySelector<HTMLButtonElement>('button[type="submit"]')!.click();
    await fixture.whenStable();
  }

  it('lets a password manager fill in the two fields, the password staying hidden', () => {
    expect(inputs().map((input) => [input.type, input.autocomplete])).toEqual([
      ['text', 'username'],
      ['password', 'current-password'],
    ]);
  });

  it('says that the username or the password is wrong, without saying which', async () => {
    await signInWith('alice', 'wrong');

    server.expectOne('api/login').flush(null, { status: 401, statusText: 'Unauthorized' });
    await fixture.whenStable();

    expect(page.querySelector('[role="alert"]')?.textContent?.trim())
      .toBe("Le nom d'utilisateur ou le mot de passe est incorrect.");
  });

  it('says that too many attempts have been made, and for how long', async () => {
    await signInWith('alice', 'wrong');

    server.expectOne('api/login').flush(null, { status: 429, statusText: 'Too Many Requests' });
    await fixture.whenStable();

    expect(page.querySelector('[role="alert"]')?.textContent?.trim())
      .toBe('Trop d\'essais ratés. La connexion est refusée pendant 15 minutes.');
  });

  it('says that signing in failed when the application does not answer', async () => {
    await signInWith('alice', 'secret');

    server.expectOne('api/login').flush(null, { status: 500, statusText: 'Server Error' });
    await fixture.whenStable();

    expect(page.querySelector('[role="alert"]')?.textContent?.trim())
      .toBe("La connexion n'a pas abouti. Réessayez.");
  });

  it.each([['', 'secret'], ['alice', '']])('sends nothing when a field is empty (%j, %j)', async (name, password) => {
    await signInWith(name, password);

    server.expectNone('api/login');
    expect(page.querySelector('[role="alert"]')?.textContent?.trim())
      .toBe("Saisissez votre nom d'utilisateur et votre mot de passe.");
  });
});
