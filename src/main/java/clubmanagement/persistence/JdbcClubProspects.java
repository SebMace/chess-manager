package clubmanagement.persistence;

import clubmanagement.domain.club.RelationshipStatus;
import clubmanagement.domain.club.vo.ClubId;
import clubmanagement.ports.ClubProspect;
import clubmanagement.ports.ClubProspects;
import org.springframework.jdbc.core.simple.JdbcClient;

import java.util.List;
import java.util.Optional;

public class JdbcClubProspects implements ClubProspects {
    private final JdbcClient jdbc;

    public JdbcClubProspects(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<ClubProspect> ofClub(ClubId club) {
        return jdbc.sql("""
                        SELECT p.first_name, p.last_name, p.email
                        FROM club_relationship r JOIN person p ON p.id = r.person_id
                        WHERE r.club_id = :club AND r.status = :prospect
                        ORDER BY p.last_name, p.first_name""")
                .param("club", club.clubId())
                .param("prospect", RelationshipStatus.PROSPECT.name())
                .query((row, rowNumber) -> new ClubProspect(row.getString("first_name"), row.getString("last_name"),
                        Optional.ofNullable(row.getString("email"))))
                .list();
    }
}
