package infrastructure;

import clubmanagement.createclub.CreateClub;
import clubmanagement.registermember.RegisterNewMember;
import competition.createcompetition.CreateCompetition;
import competition.engageteam.EngageTeam;
import competition.schedulematch.ScheduleMatch;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.simple.JdbcClient;

@Configuration
@Profile("dev")
class DevelopmentConfiguration {
    @Bean
    DevelopmentData developmentData(JdbcClient jdbc, CreateClub createClub, RegisterNewMember registerNewMember,
                                    CreateCompetition createCompetition, EngageTeam engageTeam,
                                    ScheduleMatch scheduleMatch) {
        return new DevelopmentData(jdbc, createClub, registerNewMember, createCompetition, engageTeam, scheduleMatch);
    }
}
