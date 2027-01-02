package clubmanagement.registerprospect.rest;

import clubmanagement.domain.club.vo.ClubId;
import clubmanagement.domain.exceptions.UnknownClub;
import clubmanagement.registerprospect.RegisterProspect;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
public class RegisterProspectController {
    private final RegisterProspect registerProspect;

    public RegisterProspectController(RegisterProspect registerProspect) {
        this.registerProspect = registerProspect;
    }

    @PostMapping("/clubs/{club}/prospects")
    public ResponseEntity<Void> register(@PathVariable UUID club, @RequestBody RegisterProspectRequest request) {
        registerProspect.registerNewProspect(new ClubId(club), request.firstName(), request.lastName(), request.email());
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Void> refuseInvalidProspect() {
        return ResponseEntity.badRequest().build();
    }

    @ExceptionHandler(UnknownClub.class)
    public ResponseEntity<Void> refuseUnknownClub() {
        return ResponseEntity.notFound().build();
    }

    /** The email is null when the prospect gave none. */
    public record RegisterProspectRequest(String firstName, String lastName, String email) {
    }
}
