import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { Prospect, Prospects } from '../ports/prospects';

@Injectable()
export class HttpProspects implements Prospects {
  private readonly http = inject(HttpClient);

  register(clubId: string, prospect: Prospect): Observable<void> {
    return this.http.post<void>(`api/clubs/${clubId}/prospects`, prospect);
  }
}
