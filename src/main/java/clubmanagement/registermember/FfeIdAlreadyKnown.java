package clubmanagement.registermember;

import clubmanagement.domain.member.vo.FfeId;

/** A person already has this FFE identifier, in this club or in another one. */
public class FfeIdAlreadyKnown extends RuntimeException {
    public FfeIdAlreadyKnown(FfeId ffeId) {
        super("A person is already registered with the FFE identifier " + ffeId.value());
    }
}
