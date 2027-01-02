import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, TestRequest, provideHttpClientTesting } from '@angular/common/http/testing';
import { ActivatedRoute, convertToParamMap, provideRouter } from '@angular/router';
import { ProspectsOfClub } from './prospects-of-club';
import { Prospects } from '../ports/prospects';
import { HttpProspects } from '../http/http-prospects';

const PROSPECTS = 'api/clubs/club-1/prospects';
const CAMILLE = { firstName: 'Camille', lastName: 'Martin', email: 'camille@example.org' };
const ALEX_WITHOUT_EMAIL = { firstName: 'Alex', lastName: 'Durand', email: null };

describe('ProspectsOfClub', () => {
  let fixture: ComponentFixture<ProspectsOfClub>;
  let server: HttpTestingController;
  let page: HTMLElement;

  async function openProspects(prospects: unknown[]): Promise<void> {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter([]),
        { provide: ActivatedRoute, useValue: { snapshot: { paramMap: convertToParamMap({ id: 'club-1' }) } } },
        { provide: Prospects, useClass: HttpProspects },
      ],
    });
    fixture = TestBed.createComponent(ProspectsOfClub);
    server = TestBed.inject(HttpTestingController);
    page = fixture.nativeElement as HTMLElement;
    await fixture.whenStable();
    server.expectOne({ method: 'GET', url: PROSPECTS }).flush(prospects);
    await fixture.whenStable();
  }

  async function enter(firstName: string, lastName: string, email: string): Promise<void> {
    fill(fieldLabelled(page, 'Prénom'), firstName);
    fill(fieldLabelled(page, 'Nom'), lastName);
    fill(fieldLabelled(page, 'Courriel'), email);
    await fixture.whenStable();
  }

  function register(): TestRequest {
    buttonNamed(page, 'Inscrire le prospect').click();
    return server.expectOne({ method: 'POST', url: PROSPECTS });
  }

  it('shows the administrator the prospects of the club, with their email if they gave one', async () => {
    await openProspects([ALEX_WITHOUT_EMAIL, CAMILLE]);

    expect(shownProspects(page)).toEqual([
      ['Durand', 'Alex', 'Non renseigné'],
      ['Martin', 'Camille', 'camille@example.org'],
    ]);
  });

  it('tells the administrator when the club has no prospect yet', async () => {
    await openProspects([]);

    expect(page.textContent).toContain("Ce club n'a pas encore de prospect.");
  });

  it('registers a prospect, tells the administrator so and shows them among the prospects', async () => {
    await openProspects([]);
    await enter(' Camille ', 'Martin', 'camille@example.org');

    const request = register();
    request.flush(null, { status: 201, statusText: 'Created' });
    server.expectOne({ method: 'GET', url: PROSPECTS }).flush([CAMILLE]);
    await fixture.whenStable();

    expect(request.request.body).toEqual(CAMILLE);
    expect(page.textContent).toContain('Camille Martin est maintenant prospect du club.');
    expect(shownProspects(page)).toEqual([['Martin', 'Camille', 'camille@example.org']]);
    expect(fieldLabelled(page, 'Prénom').value).toBe('');
    expect(fieldLabelled(page, 'Courriel').value).toBe('');
  });

  it('registers a prospect who gave no email, without an email', async () => {
    await openProspects([]);
    await enter('Alex', 'Durand', ' ');

    expect(register().request.body).toEqual(ALEX_WITHOUT_EMAIL);
  });

  it('tells the administrator when the registration did not succeed, and keeps what they typed', async () => {
    await openProspects([ALEX_WITHOUT_EMAIL]);
    await enter('Camille', 'Martin', '');

    register().flush(null, { status: 400, statusText: 'Bad Request' });
    await fixture.whenStable();

    expect(page.querySelector('[role=alert]')?.textContent).toContain("L'inscription n'a pas abouti");
    expect(fieldLabelled(page, 'Prénom').value).toBe('Camille');
    expect(shownProspects(page).length).toBe(1);
    server.verify();
  });
});

function shownProspects(page: HTMLElement): string[][] {
  return Array.from(page.querySelectorAll('tbody tr')).map((row) =>
    Array.from(row.querySelectorAll('th, td')).map((cell) => cell.textContent?.trim() ?? ''),
  );
}

function fill(field: HTMLInputElement, value: string): void {
  field.value = value;
  field.dispatchEvent(new Event('input'));
}

function fieldLabelled(page: HTMLElement, text: string): HTMLInputElement {
  const label = Array.from(page.querySelectorAll('label')).find((l) => l.textContent?.trim() === text);
  if (!label?.control) throw new Error(`No field labelled "${text}"`);
  return label.control as HTMLInputElement;
}

function buttonNamed(page: HTMLElement, text: string): HTMLButtonElement {
  const button = Array.from(page.querySelectorAll('button')).find((b) => b.textContent?.trim() === text);
  if (!button) throw new Error(`No button named "${text}"`);
  return button;
}
