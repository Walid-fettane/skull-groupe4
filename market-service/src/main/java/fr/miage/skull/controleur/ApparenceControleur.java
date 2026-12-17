package fr.miage.skull.controleur;

import fr.miage.skull.dtos.ApparenceDTO;
import fr.miage.skull.facade.MarketFacade;
import fr.miage.skull.modele.StatutApparence;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/apparences")
public class ApparenceControleur {

    private final MarketFacade marketFacade;

    public ApparenceControleur(MarketFacade marketFacade) {
        this.marketFacade = marketFacade;
    }

    // GET /api/v1/apparences ou /api/v1/apparences?statut=DISPONIBLE
    @GetMapping
    public ResponseEntity<List<ApparenceDTO>> getApparences(@RequestParam(required = false) StatutApparence statut) {
        return ResponseEntity.ok(marketFacade.getApparences(statut));
    }

    @GetMapping("/{idApparence}")
    public ResponseEntity<ApparenceDTO> getApparence(@PathVariable long idApparence) {
        return ResponseEntity.ok(marketFacade.getApparence(idApparence));
    }
}
