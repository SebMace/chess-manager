import { Routes } from '@angular/router';
import { clubsAndCompetitionsOpen } from './features/clubs-and-competitions';
import { ClubsOfCommittee } from './club-management/clubs-of-committee/clubs-of-committee';
import { EnterGame } from './chess-moves/enter-game/enter-game';
import { ReplayGame } from './chess-moves/replay-game/replay-game';
import { KeptGames } from './chess-moves/kept-games/kept-games';
import { CreateClub } from './club-management/create-club/create-club';
import { DefineOpeningHours } from './club-management/define-opening-hours/define-opening-hours';
import { MembersOfClub } from './club-management/members-of-club/members-of-club';
import { ProspectsOfClub } from './club-management/prospects-of-club/prospects-of-club';
import { CompetitionsOfSeason } from './competition/competitions-of-season/competitions-of-season';
import { CreateCompetition } from './competition/create-competition/create-competition';

export const routes: Routes = [
  { path: '', component: ClubsOfCommittee, canActivate: [clubsAndCompetitionsOpen], title: 'Clubs — Chess Manager' },
  { path: 'clubs/new', component: CreateClub, canActivate: [clubsAndCompetitionsOpen], title: 'Créer un club — Chess Manager' },
  {
    path: 'clubs/:id/opening-hours',
    component: DefineOpeningHours, canActivate: [clubsAndCompetitionsOpen],
    title: "Horaires d'ouverture — Chess Manager",
  },
  { path: 'clubs/:id/members', component: MembersOfClub, canActivate: [clubsAndCompetitionsOpen], title: 'Membres du club — Chess Manager' },
  { path: 'clubs/:id/prospects', component: ProspectsOfClub, canActivate: [clubsAndCompetitionsOpen], title: 'Prospects du club — Chess Manager' },
  { path: 'competitions', component: CompetitionsOfSeason, canActivate: [clubsAndCompetitionsOpen], title: 'Compétitions — Chess Manager' },
  { path: 'competitions/new', component: CreateCompetition, canActivate: [clubsAndCompetitionsOpen], title: 'Créer une compétition — Chess Manager' },
  { path: 'games', component: KeptGames, title: 'Mes parties — Chess Manager' },
  { path: 'games/replay', component: ReplayGame, title: 'Rejouer une partie — Chess Manager' },
  // A kept game is consulted on its own route: the menu then opens a fresh, empty replay.
  { path: 'games/consult', component: ReplayGame, title: 'Rejouer une partie — Chess Manager' },
  { path: 'games/enter', component: EnterGame, title: 'Saisir une partie — Chess Manager' },
];
