package fr.miage.skull.controleur;

import fr.miage.skull.dtos.InscriptionDTO;
import fr.miage.skull.dtos.JoueurDTO;
import fr.miage.skull.exceptions.AccesInterditException;
import fr.miage.skull.facade.PlayerFacade;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@RestController
@RequestMapping("/api/v1/joueurs")
public class JoueurControleur {

    private final PlayerFacade playerFacade;

    public JoueurControleur(PlayerFacade playerFacade) {
        this.playerFacade = playerFacade;
    }

    @PostMapping
    public ResponseEntity<JoueurDTO> inscrire(@Valid @RequestBody InscriptionDTO dto) {
        JoueurDTO cree = playerFacade.inscrire(dto);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(cree.idJoueur()).toUri();
        return ResponseEntity.created(location).body(cree);
    }

    @GetMapping("/{idJoueur}")
    public ResponseEntity<JoueurDTO> getJoueur(@PathVariable long idJoueur, Authentication authentication) {
        JoueurDTO joueur = playerFacade.getJoueur(idJoueur);
        boolean estAdmin = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (!estAdmin && !joueur.email().equals(authentication.getName())) {
            throw new AccesInterditException("Ce n'est pas votre compte");
        }
        return ResponseEntity.ok(joueur);
    }
}
