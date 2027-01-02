package infrastructure;

import clubmanagement.createclub.CreateClub;
import clubmanagement.registermember.RegisterNewMember;
import competition.createcompetition.CreateCompetition;
import competition.engageteam.EngageTeam;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.simple.JdbcClient;

/** A command of the back-end turns the demonstration data off: it leaves the database as it is. */
@Configuration
@Profile("dev")
@ConditionalOnBooleanProperty(name = "chess-manager.demonstration-data", matchIfMissing = true)
class DevelopmentConfiguration {
    @Bean
    DevelopmentData developmentData(JdbcClient jdbc, CreateClub createClub, RegisterNewMember registerNewMember,
                                    CreateCompetition createCompetition, EngageTeam engageTeam) {
        return new DevelopmentData(jdbc, createClub, registerNewMember, createCompetition, engageTeam);
    }
}
