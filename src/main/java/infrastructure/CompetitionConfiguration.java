package infrastructure;

import clubmanagement.ports.ClubMembers;
import clubmanagement.ports.ClubRepository;
import competition.calendarofcompetition.CalendarOfCompetition;
import competition.calendarofcompetition.rest.CalendarOfCompetitionController;
import competition.clubmanagement.ClubNamesFromClubManagement;
import competition.clubmanagement.ClubPlayersFromClubManagement;
import competition.competitionsofseason.CompetitionsOfSeason;
import competition.competitionsofseason.rest.CompetitionsOfSeasonController;
import competition.createcompetition.CreateCompetition;
import competition.createcompetition.rest.CreateCompetitionController;
import competition.domain.CompetitionId;
import competition.domain.MatchId;
import competition.domain.Season;
import competition.engageteam.EngageTeam;
import competition.persistence.JdbcCompetitionRepository;
import competition.persistence.JdbcMatchRepository;
import competition.ports.ClubNames;
import competition.ports.ClubPlayers;
import competition.ports.CompetitionRepository;
import competition.ports.MatchRepository;
import competition.recordmatchresults.RecordMatchResults;
import competition.schedulematch.ScheduleMatch;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionOperations;

import java.util.UUID;

@Configuration
class CompetitionConfiguration {
    /** One current season for the whole application (ADR 0025), translated into the language of this context. */
    private static final Season CURRENT_SEASON = new Season(ClubConfiguration.CURRENT_SEASON.yearBegin(),
            ClubConfiguration.CURRENT_SEASON.yearEnd());

    @Bean
    CompetitionRepository competitionRepository(JdbcClient jdbc, TransactionOperations transactions) {
        return new JdbcCompetitionRepository(jdbc, transactions);
    }

    @Bean
    CreateCompetition createCompetition(CompetitionRepository competitions) {
        return new CreateCompetition(competitions, CURRENT_SEASON, () -> new CompetitionId(UUID.randomUUID()));
    }

    @Bean
    EngageTeam engageTeam(CompetitionRepository competitions) {
        return new EngageTeam(competitions);
    }

    @Bean
    MatchRepository matchRepository(JdbcClient jdbc, TransactionOperations transactions) {
        return new JdbcMatchRepository(jdbc, transactions);
    }

    @Bean
    ScheduleMatch scheduleMatch(MatchRepository matches) {
        return new ScheduleMatch(matches, () -> new MatchId(UUID.randomUUID()));
    }

    @Bean
    ClubNames clubNames(ClubRepository clubs) {
        return new ClubNamesFromClubManagement(clubs);
    }

    @Bean
    ClubPlayers clubPlayers(ClubMembers clubMembers) {
        return new ClubPlayersFromClubManagement(clubMembers, ClubConfiguration.CURRENT_SEASON);
    }

    @Bean
    RecordMatchResults recordMatchResults(MatchRepository matches, ClubPlayers players) {
        return new RecordMatchResults(matches, players);
    }

    @Bean
    CalendarOfCompetition calendarOfCompetition(MatchRepository matches, ClubNames clubNames) {
        return new CalendarOfCompetition(matches, clubNames);
    }

    @Bean
    CalendarOfCompetitionController calendarOfCompetitionController(CalendarOfCompetition calendarOfCompetition) {
        return new CalendarOfCompetitionController(calendarOfCompetition);
    }

    @Bean
    CreateCompetitionController createCompetitionController(CreateCompetition createCompetition) {
        return new CreateCompetitionController(createCompetition);
    }

    @Bean
    CompetitionsOfSeason competitionsOfSeason(CompetitionRepository competitions) {
        return new CompetitionsOfSeason(competitions, CURRENT_SEASON);
    }

    @Bean
    CompetitionsOfSeasonController competitionsOfSeasonController(CompetitionsOfSeason competitionsOfSeason) {
        return new CompetitionsOfSeasonController(competitionsOfSeason);
    }
}
