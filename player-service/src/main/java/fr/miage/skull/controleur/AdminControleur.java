package fr.miage.skull.controleur;

import fr.miage.skull.dtos.JoueurDTO;
import fr.miage.skull.dtos.SignalementJoueurDTO;
import fr.miage.skull.dtos.StatutDTO;
import fr.miage.skull.facade.PlayerFacade;
import fr.miage.skull.modele.StatutSignalement;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// Tout /api/v1/admin/** est réservé au rôle ADMIN (SecurityConfig)
@RestController
@RequestMapping("/api/v1/admin")
public class AdminControleur {

    private final PlayerFacade playerFacade;

    public AdminControleur(PlayerFacade playerFacade) {
        this.playerFacade = playerFacade;
    }

    @GetMapping("/signalements")
    public ResponseEntity<List<SignalementJoueurDTO>> getSignalements(
            @RequestParam(required = false) StatutSignalement statut) {
        return ResponseEntity.ok(playerFacade.getSignalements(statut));
    }

    @PatchMapping("/joueurs/{idJoueur}")
    public ResponseEntity<JoueurDTO> changerStatut(@PathVariable long idJoueur,
                                                   @Valid @RequestBody StatutDTO dto) {
        return ResponseEntity.ok(playerFacade.changerStatut(idJoueur, dto.statut()));
    }
}
