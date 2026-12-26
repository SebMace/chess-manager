import { TestBed } from '@angular/core/testing';
import { DownloadHelp } from './download-help';

describe('DownloadHelp', () => {
  it('explains where the games are saved, until the player leaves it', async () => {
    const fixture = TestBed.createComponent(DownloadHelp);
    const page: HTMLElement = fixture.nativeElement;
    await fixture.whenStable();
    const help = page.querySelector('button')!;
    const bubble = () => page.querySelector('[role="tooltip"]');

    expect(bubble()).toBeNull();
    help.click();
    await fixture.whenStable();
    expect(bubble()!.textContent).toContain('Les parties sont enregistrées dans votre dossier « Téléchargements ».');

    help.dispatchEvent(new Event('blur'));
    await fixture.whenStable();
    expect(bubble()).toBeNull();
  });
});
