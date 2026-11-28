package fr.miage.skull.controleur;

import fr.miage.skull.dtos.ConnexionDTO;
import fr.miage.skull.facade.PlayerFacade;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthControleur {

    private final PlayerFacade playerFacade;

    public AuthControleur(PlayerFacade playerFacade) {
        this.playerFacade = playerFacade;
    }

    @PostMapping("/login")
    public ResponseEntity<String> connexion(@RequestBody ConnexionDTO dto) {
        return ResponseEntity.ok("Bearer " + playerFacade.connecter(dto));
    }

    @ExceptionHandler(DisabledException.class)
    public ResponseEntity<String> compteBanni(DisabledException e) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Compte banni");
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<String> identifiantsInvalides(AuthenticationException e) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Identifiants invalides");
    }
}
