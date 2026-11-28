package fr.miage.skull.controleur;

import fr.miage.skull.dtos.SignalementJoueurDTO;
import fr.miage.skull.facade.PlayerFacade;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/signalements")
public class SignalementControleur {

    private final PlayerFacade playerFacade;

    public SignalementControleur(PlayerFacade playerFacade) {
        this.playerFacade = playerFacade;
    }

    @PostMapping
    public ResponseEntity<SignalementJoueurDTO> signaler(@Valid @RequestBody SignalementJoueurDTO dto,
                                                         Authentication authentication) {
        // le signaleur est le joueur du jeton, pas un id envoyé par le client
        long idSignaleur = playerFacade.getJoueurParEmail(authentication.getName()).idJoueur();
        return ResponseEntity.status(HttpStatus.CREATED).body(playerFacade.signaler(idSignaleur, dto));
    }
}
