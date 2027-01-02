package clubmanagement.registerprospect;

import clubmanagement.ports.ClubRelationshipRepository;
import clubmanagement.ports.ClubRepository;
import clubmanagement.ports.PersonRepository;
import clubmanagement.domain.club.ClubRelationship;
import clubmanagement.domain.club.ClubAffiliations;
import clubmanagement.domain.club.vo.ClubId;
import clubmanagement.domain.club.vo.Season;
import clubmanagement.domain.exceptions.UnknownClub;
import clubmanagement.domain.person.Person;
import clubmanagement.domain.person.vo.PersonId;

import java.util.function.Supplier;

/** An administrator registers, as a prospect of a club, a person interested in it who has no license. */
public class RegisterProspect {
    private final PersonRepository people;
    private final ClubRelationshipRepository relationships;
    private final ClubRepository clubs;
    private final Season currentSeason;
    private final Supplier<PersonId> identities;

    public RegisterProspect(PersonRepository people, ClubRelationshipRepository relationships,
                            ClubRepository clubs, Season currentSeason, Supplier<PersonId> identities) {
        this.people = people;
        this.relationships = relationships;
        this.clubs = clubs;
        this.currentSeason = currentSeason;
        this.identities = identities;
    }

    /** The email is null when the prospect gave none. */
    public PersonId registerNewProspect(ClubId clubId, String firstName, String lastName, String email) {
        clubs.find(clubId).orElseThrow(() -> new UnknownClub(clubId));
        PersonId id = identities.get();
        ClubRelationship relationship = new ClubRelationship(id, clubId);
        people.save(new Person(id, firstName, lastName, email));
        relationships.save(relationship);
        return id;
    }

    public void registerKnownPersonAsProspect(PersonId personId, ClubId clubId) {
        people.find(personId).orElseThrow();
        new ClubAffiliations(relationships.findByPerson(personId)).requireUnlicensed(currentSeason);
        relationships.save(new ClubRelationship(personId, clubId));
    }
}
