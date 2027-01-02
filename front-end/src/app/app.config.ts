import { ApplicationConfig, provideBrowserGlobalErrorListeners } from '@angular/core';
import { provideRouter } from '@angular/router';
import { MAT_FORM_FIELD_DEFAULT_OPTIONS } from '@angular/material/form-field';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { routes } from './app.routes';
import { endedSession } from './accounts/http/ended-session';
import { HttpSessions } from './accounts/http/http-sessions';
import { Sessions } from './accounts/ports/sessions';
import { Games } from './chess-moves/ports/games';
import { Features } from './features/ports/features';
import { HttpFeatures } from './features/http/http-features';
import { HttpGames } from './chess-moves/http/http-games';
import { Clubs } from './club-management/ports/clubs';
import { HttpClubs } from './club-management/http/http-clubs';
import { Communes } from './club-management/ports/communes';
import { HttpCommunes } from './club-management/http/http-communes';
import { Competitions } from './competition/ports/competitions';
import { HttpCompetitions } from './competition/http/http-competitions';
import { OpeningHours } from './club-management/ports/opening-hours';
import { HttpOpeningHours } from './club-management/http/http-opening-hours';
import { Members } from './club-management/ports/members';
import { HttpMembers } from './club-management/http/http-members';
import { Prospects } from './club-management/ports/prospects';
import { HttpProspects } from './club-management/http/http-prospects';
import { Towns } from './club-management/ports/towns';
import { HttpTowns } from './club-management/http/http-towns';

export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),
    provideRouter(routes),
    provideHttpClient(withInterceptors([endedSession])),
    { provide: Sessions, useClass: HttpSessions },
    { provide: MAT_FORM_FIELD_DEFAULT_OPTIONS, useValue: { subscriptSizing: 'dynamic' } },
    { provide: Features, useClass: HttpFeatures },
    { provide: Games, useClass: HttpGames },
    { provide: Clubs, useClass: HttpClubs },
    { provide: Communes, useClass: HttpCommunes },
    { provide: Competitions, useClass: HttpCompetitions },
    { provide: Members, useClass: HttpMembers },
    { provide: Prospects, useClass: HttpProspects },
    { provide: OpeningHours, useClass: HttpOpeningHours },
    { provide: Towns, useClass: HttpTowns },
  ]
};
