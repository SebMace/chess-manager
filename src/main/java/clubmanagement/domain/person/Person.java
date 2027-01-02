package clubmanagement.domain.person;

import clubmanagement.domain.exceptions.FideIdAlreadyAssignedException;
import clubmanagement.domain.member.vo.EloRating;
import clubmanagement.domain.member.vo.FfeId;
import clubmanagement.domain.member.vo.FideTitle;
import clubmanagement.domain.member.vo.FideId;
import clubmanagement.domain.person.vo.PersonId;

import java.util.Objects;
import java.util.Optional;

public class Person {

    private final PersonId personId;
    private FideId fideId;
    private final String firstName;
    private final String lastName;
    private final String email;
    /** Received with the first A or B license and never changed; absent for a person never licensed. */
    private FfeId ffeId;

    private EloRating eloRating;
    private EloRating eloRatingLastRecorded;
    /** A title held for life; absent for most players. Not the FIDE identifier, which is {@code fideId}. */
    private FideTitle fideTitle;


    public Person(PersonId personId,
                  String firstName,
                  String lastName) {
        this(personId, firstName, lastName, null);
    }

    public Person(PersonId personId, String firstName, String lastName, String email) {
        this(personId, firstName, lastName, email, null);
    }

    private Person(PersonId personId, String firstName, String lastName, String email, FfeId ffeId) {
        if (personId == null) throw new IllegalArgumentException("personId cannot be null");
        if (firstName == null || firstName.isBlank()) throw new IllegalArgumentException("A person has a first name");
        if (lastName == null || lastName.isBlank()) throw new IllegalArgumentException("A person has a last name");
        if (email != null && email.isBlank()) throw new IllegalArgumentException("An email is either absent or filled in");
        this.personId = personId;
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.ffeId = ffeId;
    }

    /** A person registered with an FFE license, and so with the personal FFE identifier it gave them. */
    public static Person licensedPlayer(PersonId personId, String firstName, String lastName, FfeId ffeId) {
        return new Person(personId, firstName, lastName, null, ffeId);
    }

    /** A licensed player registered with what the FFE says about them: their rating and their FIDE title, if any. */
    public static Person registeredLicensedPlayer(PersonId personId, String firstName, String lastName, FfeId ffeId,
                                                  Optional<EloRating> eloRating, Optional<FideTitle> fideTitle) {
        Person player = licensedPlayer(personId, firstName, lastName, ffeId);
        player.eloRating = eloRating.orElse(null);
        player.fideTitle = fideTitle.orElse(null);
        return player;
    }

    public Optional<FideTitle> fideTitle() { return Optional.ofNullable(fideTitle); }

    public Optional<FfeId> ffeId() { return Optional.ofNullable(ffeId); }

    /** Taking a first A or B license gives the person the FFE identifier they keep for good. */
    public void takesFirstLicense(FfeId ffeId) {
        if (this.ffeId != null) throw new IllegalStateException("A licensed player keeps the FFE identifier of their first license");
        this.ffeId = ffeId;
    }


    public String firstName() {
        return firstName;
    }
    public Optional<String> email() { return Optional.ofNullable(email); }
    public String lastName() {
        return lastName;
    }

    public void giveEloRating(EloRating eloRating) {
        this.eloRating = eloRating;
    }

    public void recordEloRating(EloRating eloRating) {
        this.eloRatingLastRecorded = this.eloRating;
        this.eloRating = eloRating;
    }

    public EloRating eloRating() {
    return this.eloRating;
    }

    public void registerFideId(FideId fideId) throws FideIdAlreadyAssignedException {
        if (this.fideId != null) throw new FideIdAlreadyAssignedException();
        this.fideId = fideId;
    }

    public Optional<FideId> fideId() {return Optional.ofNullable(fideId);}

    public PersonId id() {return personId;}
    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        Person person = (Person) o;
        return Objects.equals(personId, person.personId);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(personId);
    }
}
