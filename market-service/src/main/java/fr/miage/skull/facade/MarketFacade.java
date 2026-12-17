package fr.miage.skull.facade;

import fr.miage.skull.dtos.AchatDTO;
import fr.miage.skull.dtos.ApparenceDTO;
import fr.miage.skull.modele.StatutApparence;
import java.util.List;

public interface MarketFacade {
    List<ApparenceDTO> getApparences(StatutApparence statut);
    ApparenceDTO getApparence(long idApparence);
    AchatDTO commencerAchat(long idJoueur, long idApparence);
    AchatDTO validerAchat(long idJoueur, long idAchat, int reponse);
}
