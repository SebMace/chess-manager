package infrastructure;

import clubmanagement.domain.club.vo.ClubId;
import clubmanagement.domain.club.vo.Season;
import clubmanagement.domain.person.vo.PersonId;
import clubmanagement.ports.ClubRelationshipRepository;
import clubmanagement.ports.ClubRepository;
import clubmanagement.ports.PersonRepository;
import clubmanagement.registerprospect.RegisterProspect;
import org.springframework.transaction.support.TransactionOperations;

import java.util.function.Supplier;

/** RegisterProspect whose two saves, the person and their relationship with the club, succeed or fail together. */
class TransactionalRegisterProspect extends RegisterProspect {
    private final TransactionOperations transactions;

    TransactionalRegisterProspect(PersonRepository people, ClubRelationshipRepository relationships,
                                  ClubRepository clubs, Season currentSeason, Supplier<PersonId> identities,
                                  TransactionOperations transactions) {
        super(people, relationships, clubs, currentSeason, identities);
        this.transactions = transactions;
    }

    @Override
    public PersonId registerNewProspect(ClubId clubId, String firstName, String lastName, String email) {
        return transactions.execute(status -> super.registerNewProspect(clubId, firstName, lastName, email));
    }
}
