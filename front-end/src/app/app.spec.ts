import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { App } from './app';
import { appConfig } from './app.config';

describe('App', () => {
  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [App],
      providers: [...appConfig.providers, provideHttpClientTesting()],
    })
      .compileComponents();
  });

  async function openApplication(): Promise<ComponentFixture<App>> {
    const fixture = TestBed.createComponent(App);
    await TestBed.inject(Router).navigateByUrl('/');
    await fixture.whenStable();
    return fixture;
  }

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
      .expectOne({ method: 'GET', url: '/api/competitions' })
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
    http.expectOne({ method: 'GET', url: '/api/games' })
      .flush([{ id: 'a', white: 'Alice', black: 'Hugo', result: 'UNKNOWN', pgn: '*' }]);
    await fixture.whenStable();
    buttonNamed(page, 'Consulter').click();
    await fixture.whenStable();
    http.expectOne({ method: 'POST', url: '/api/games/replay' });

    linkNamed(page, 'Rejouer une partie').click();
    await fixture.whenStable();

    expect(page.querySelector('textarea')!.readOnly).toBe(false);
    expect(page.querySelector('textarea')!.value).toBe('');
    expect(buttonNamed(page, 'Rejouer')).toBeTruthy();
  });

  it('lets the administrator define the opening hours of a club', async () => {
    const fixture = TestBed.createComponent(App);
    await TestBed.inject(Router).navigateByUrl('/clubs/club-1/opening-hours');
    await fixture.whenStable();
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
