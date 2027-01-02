package clubmanagement.ports;

import clubmanagement.domain.member.vo.FfeId;
import clubmanagement.domain.person.Person;
import clubmanagement.domain.person.vo.PersonId;
import java.util.Optional;

public interface PersonRepository {
    Optional<Person> find(PersonId personId);
    boolean existsWithFfeId(FfeId ffeId);
    void save(Person person);
}
