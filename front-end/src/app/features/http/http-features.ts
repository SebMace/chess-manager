import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, map } from 'rxjs';
import { Features } from '../ports/features';

@Injectable()
export class HttpFeatures implements Features {
  private readonly http = inject(HttpClient);

  clubsAndCompetitions(): Observable<boolean> {
    return this.http.get<{ clubsAndCompetitions: boolean }>('api/features')
      .pipe(map((features) => features.clubsAndCompetitions));
  }
}
