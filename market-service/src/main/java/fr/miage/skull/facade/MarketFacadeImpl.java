package fr.miage.skull.facade;

import fr.miage.skull.dtos.AchatDTO;
import fr.miage.skull.dtos.ApparenceDTO;
import fr.miage.skull.exceptions.AchatInterditException;
import fr.miage.skull.exceptions.ConflitException;
import fr.miage.skull.exceptions.IntrouvableException;
import fr.miage.skull.modele.Achat;
import fr.miage.skull.modele.Apparence;
import fr.miage.skull.modele.StatutApparence;
import fr.miage.skull.repository.AchatRepository;
import fr.miage.skull.repository.ApparenceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class MarketFacadeImpl implements MarketFacade {

    private final ApparenceRepository apparenceRepository;
    private final AchatRepository achatRepository;
    private final GenerateurCalcul generateurCalcul;

    public MarketFacadeImpl(ApparenceRepository apparenceRepository,
                            AchatRepository achatRepository,
                            GenerateurCalcul generateurCalcul) {
        this.apparenceRepository = apparenceRepository;
        this.achatRepository = achatRepository;
        this.generateurCalcul = generateurCalcul;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ApparenceDTO> getApparences(StatutApparence statut) {
        List<Apparence> apparences = (statut == null)
                ? apparenceRepository.findAll()
                : apparenceRepository.findByStatut(statut);
        return apparences.stream().map(this::toDto).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ApparenceDTO getApparence(long idApparence) {
        return toDto(trouverApparence(idApparence));
    }

    @Override
    public AchatDTO commencerAchat(long idJoueur, long idApparence) {
        Apparence apparence = trouverApparence(idApparence);
        if (apparence.estDisponible()) {
            throw new ConflitException("L'apparence " + apparence.getNom() + " est déjà disponible");
        }
        GenerateurCalcul.Calcul calcul = generateurCalcul.generer();
        Achat achat = new Achat(apparence, idJoueur, calcul.operation(), calcul.resultat());
        return toDto(achatRepository.save(achat));
    }

    @Override
    public AchatDTO validerAchat(long idJoueur, long idAchat, int reponse) {
        Achat achat = achatRepository.findById(idAchat)
                .orElseThrow(() -> new IntrouvableException("Achat " + idAchat + " introuvable"));
        if (!achat.getIdJoueur().equals(idJoueur)) {
            throw new AchatInterditException();
        }
        if (achat.estTermine()) {
            throw new ConflitException("L'achat " + idAchat + " est déjà terminé");
        }
        if (achat.getResultatAttendu() == reponse) {
            achat.valider();
            achat.getApparence().debloquer(); // disponible pour tous les joueurs
        } else {
            achat.echouer(); // garde l'échec en base ; le contrôleur renvoie 422
        }
        return toDto(achatRepository.save(achat));
    }

    private Apparence trouverApparence(long idApparence) {
        return apparenceRepository.findById(idApparence)
                .orElseThrow(() -> new IntrouvableException("Apparence " + idApparence + " introuvable"));
    }

    private ApparenceDTO toDto(Apparence a) {
        return new ApparenceDTO(a.getId(), a.getNom(), a.getCulture(),
                a.getImageFleur(), a.getImageCrane(), a.getStatut());
    }

    private AchatDTO toDto(Achat a) {
        return new AchatDTO(a.getId(), a.getApparence().getId(), a.getOperation(), a.getStatut());
    }
}
