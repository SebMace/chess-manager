import { Component, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';

/** The bubble that tells, next to each way of saving a game, where the file goes. */
@Component({
  selector: 'app-download-help',
  imports: [MatButtonModule],
  styleUrl: './download-help.css',
  template: `
    <button
      matButton="outlined"
      type="button"
      aria-label="Aide : où sont enregistrées les parties"
      aria-describedby="download-help"
      (click)="open()"
      (mouseenter)="open()"
      (focus)="open()"
      (mouseleave)="close()"
      (blur)="close()"
      (keydown.escape)="close()"
    >?</button>
    @if (shown()) {
      <span role="tooltip" id="download-help">Les parties sont enregistrées dans votre dossier « Téléchargements ».</span>
    }
  `,
})
export class DownloadHelp {
  protected readonly shown = signal(false);

  protected open(): void {
    this.shown.set(true);
  }

  protected close(): void {
    this.shown.set(false);
  }
}
