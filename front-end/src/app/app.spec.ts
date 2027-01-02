import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { App } from './app';
import { appConfig } from './app.config';
import { of } from 'rxjs';
import { Features } from './features/ports/features';

describe('App', () => {
  let clubsOpen: boolean;

  beforeEach(async () => {
    clubsOpen = true;
    await TestBed.configureTestingModule({
      imports: [App],
      providers: [
        ...appConfig.providers,
        provideHttpClientTesting(),
        { provide: Features, useValue: { clubsAndCompetitions: () => of(clubsOpen) } },
      ],
    })
      .compileComponents();
  });

  async function openApplication(address = '/'): Promise<ComponentFixture<App>> {
    const fixture = await arrive(address);
    answerWhoIsSignedIn({ username: 'alice' });
    await fixture.whenStable();
    return fixture;
  }

  async function arrive(address = '/'): Promise<ComponentFixture<App>> {
    const fixture = TestBed.createComponent(App);
    await TestBed.inject(Router).navigateByUrl(address);
    await fixture.whenStable();
    return fixture;
  }

  function answerWhoIsSignedIn(session: { username: string } | null): void {
    const request = TestBed.inject(HttpTestingController).expectOne({ method: 'GET', url: 'api/session' });
    if (session) request.flush(session);
    else request.flush(null, { status: 401, statusText: 'Unauthorized' });
  }

  it('asks a person who is not signed in to sign in, and shows them nothing else', async () => {
    const fixture = await arrive('/games');
    answerWhoIsSignedIn(null);
    await fixture.whenStable();
    const page = fixture.nativeElement as HTMLElement;

    expect(labels(page)).toEqual(["Nom d'utilisateur", 'Mot de passe']);
    expect(page.querySelector('nav')).toBeNull();
    TestBed.inject(HttpTestingController).expectNone('api/games');
  });

  it('shows the screen asked for once the person has signed in', async () => {
    const fixture = await arrive('/games');
    answerWhoIsSignedIn(null);
    await fixture.whenStable();
    const page = fixture.nativeElement as HTMLElement;
    const http = TestBed.inject(HttpTestingController);
    const [username, password] = Array.from(page.querySelectorAll('input'));
    username.value = 'alice';
    password.value = 'secret';

    buttonNamed(page, 'Se connecter').click();
    http.expectOne({ method: 'POST', url: 'api/login' }).flush(null, { status: 204, statusText: 'No Content' });
    answerWhoIsSignedIn({ username: 'alice' });
    await fixture.whenStable();

    expect(page.textContent).toContain('Connecté : alice');
    http.expectOne({ method: 'GET', url: 'api/games' });
  });

  it('lets the person sign out, after which nothing of the application is shown', async () => {
    const fixture = await openApplication();
    const page = fixture.nativeElement as HTMLElement;

    buttonNamed(page, 'Se déconnecter').click();
    TestBed.inject(HttpTestingController)
      .expectOne({ method: 'POST', url: 'api/logout' })
      .flush(null, { status: 204, statusText: 'No Content' });
    // Signing out drops the CSRF token: asking who is signed in brings the one the next sign-in needs.
    answerWhoIsSignedIn(null);
    await fixture.whenStable();

    expect(labels(page)).toEqual(["Nom d'utilisateur", 'Mot de passe']);
    expect(page.querySelector('nav')).toBeNull();
  });

  it('asks to sign in again when the session has ended', async () => {
    const fixture = await openApplication('/games');
    const page = fixture.nativeElement as HTMLElement;

    TestBed.inject(HttpTestingController)
      .expectOne({ method: 'GET', url: 'api/games' })
      .flush(null, { status: 401, statusText: 'Unauthorized' });
    await fixture.whenStable();

    expect(labels(page)).toEqual(["Nom d'utilisateur", 'Mot de passe']);
  });

  it.each(['/', '/clubs/new', '/clubs/club-1/members', '/competitions', '/competitions/new'])(
    'offers only the games where clubs and competitions are closed, and leads there from %s', async (address) => {
      clubsOpen = false;

      const page = (await openApplication(address)).nativeElement as HTMLElement;

      expect(Array.from(page.querySelectorAll('nav a'), (link) => link.textContent?.trim()))
        .toEqual(['Rejouer une partie', 'Saisir une partie', 'Mes parties']);
      expect(TestBed.inject(Router).url).toBe('/games');
    });

  it('should create the app', () => {
    const fixture = TestBed.createComponent(App);
    const app = fixture.componentInstance;
    expect(app).toBeTruthy();
  });

  it('first lets the administrator consult the clubs of their committee', async () => {
    const page = (await openApplication()).nativeElement as HTMLElement;

    expect(labels(page)).toContain('Numéro de votre département');
  });

  it('lets the administrator go and create a club', async () => {
    const fixture = await openApplication();
    const page = fixture.nativeElement as HTMLElement;

    linkNamed(page, 'Créer un club').click();
    await fixture.whenStable();

    expect(labels(page)).toContain('Nom du club');
  });

  it('lets the administrator go and create a competition', async () => {
    const fixture = await openApplication();
    const page = fixture.nativeElement as HTMLElement;

    linkNamed(page, 'Créer une compétition').click();
    await fixture.whenStable();

    expect(labels(page)).toContain('Nom de la compétition');
  });

  it('lets the administrator consult the competitions of the season', async () => {
    const fixture = await openApplication();
    const page = fixture.nativeElement as HTMLElement;

    linkNamed(page, 'Compétitions').click();
    await fixture.whenStable();
    TestBed.inject(HttpTestingController)
      .expectOne({ method: 'GET', url: 'api/competitions' })
      .flush({ season: { yearBegin: 2026, yearEnd: 2027 }, competitions: [] });
    await fixture.whenStable();

    expect(page.querySelector('h2')?.textContent).toBe('Compétitions de la saison 2026-2027');
  });

  it('lets the administrator come back to the clubs of their committee', async () => {
    const fixture = await openApplication();
    const page = fixture.nativeElement as HTMLElement;
    linkNamed(page, 'Créer un club').click();
    await fixture.whenStable();

    linkNamed(page, 'Clubs').click();
    await fixture.whenStable();

    expect(labels(page)).toContain('Numéro de votre département');
  });

  it('lets the player paste another game after consulting one they keep', async () => {
    const fixture = await openApplication();
    const page = fixture.nativeElement as HTMLElement;
    linkNamed(page, 'Mes parties').click();
    await fixture.whenStable();
    const http = TestBed.inject(HttpTestingController);
    http.expectOne({ method: 'GET', url: 'api/games' })
      .flush([{ id: 'a', white: 'Alice', black: 'Hugo', result: 'UNKNOWN', pgn: '*' }]);
    await fixture.whenStable();
    buttonNamed(page, 'Consulter').click();
    await fixture.whenStable();
    http.expectOne({ method: 'POST', url: 'api/games/replay' });

    linkNamed(page, 'Rejouer une partie').click();
    await fixture.whenStable();

    expect(page.querySelector('textarea')!.readOnly).toBe(false);
    expect(page.querySelector('textarea')!.value).toBe('');
    expect(buttonNamed(page, 'Rejouer')).toBeTruthy();
  });

  it('lets the administrator define the opening hours of a club', async () => {
    const fixture = await openApplication('/clubs/club-1/opening-hours');
    const page = fixture.nativeElement as HTMLElement;

    expect(page.querySelector('h2')?.textContent).toBe("Horaires d'ouverture du club");
  });
});

function labels(page: HTMLElement): (string | undefined)[] {
  return Array.from(page.querySelectorAll('label')).map(label => label.textContent?.trim());
}

function buttonNamed(page: HTMLElement, text: string): HTMLButtonElement {
  const button = Array.from(page.querySelectorAll('button')).find(b => b.textContent?.trim() === text);
  if (!button) throw new Error(`No button named "${text}"`);
  return button;
}

function linkNamed(page: HTMLElement, text: string): HTMLAnchorElement {
  const link = Array.from(page.querySelectorAll('a')).find(a => a.textContent?.trim() === text);
  if (!link) throw new Error(`No link named "${text}"`);
  return link;
}
