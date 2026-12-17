package fr.miage.skull.controleur;

import fr.miage.skull.dtos.AchatDTO;
import fr.miage.skull.dtos.DemandeAchatDTO;
import fr.miage.skull.dtos.ReponseCalculDTO;
import fr.miage.skull.facade.MarketFacade;
import fr.miage.skull.modele.StatutAchat;
import fr.miage.skull.security.JoueurAuthentifie;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/achats")
public class AchatControleur {

    private final MarketFacade marketFacade;

    public AchatControleur(MarketFacade marketFacade) {
        this.marketFacade = marketFacade;
    }

    // L'acheteur est le joueur du jeton, pas un id envoyé par le client
    @PostMapping
    public ResponseEntity<AchatDTO> commencerAchat(@Valid @RequestBody DemandeAchatDTO dto,
                                                   @AuthenticationPrincipal JoueurAuthentifie joueur) {
        AchatDTO achat = marketFacade.commencerAchat(joueur.idJoueur(), dto.idApparence());
        return ResponseEntity.status(HttpStatus.CREATED).body(achat);
    }

    // 201 si la réponse est juste, 422 sinon
    @PostMapping("/{idAchat}/validations")
    public ResponseEntity<AchatDTO> validerAchat(@PathVariable long idAchat,
                                                 @Valid @RequestBody ReponseCalculDTO dto,
                                                 @AuthenticationPrincipal JoueurAuthentifie joueur) {
        AchatDTO achat = marketFacade.validerAchat(joueur.idJoueur(), idAchat, dto.reponse());
        HttpStatus code = (achat.statut() == StatutAchat.VALIDE)
                ? HttpStatus.CREATED
                : HttpStatus.UNPROCESSABLE_ENTITY;
        return ResponseEntity.status(code).body(achat);
    }
}
