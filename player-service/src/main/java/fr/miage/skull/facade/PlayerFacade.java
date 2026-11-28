package fr.miage.skull.facade;

import fr.miage.skull.dtos.*;
import fr.miage.skull.modele.StatutJoueur;
import fr.miage.skull.modele.StatutSignalement;
import java.util.List;

public interface PlayerFacade {
    JoueurDTO inscrire(InscriptionDTO dto);
    String connecter(ConnexionDTO dto);
    JoueurDTO getJoueur(long idJoueur);
    JoueurDTO getJoueurParEmail(String email);
    SignalementJoueurDTO signaler(long idSignaleur, SignalementJoueurDTO dto);
    List<SignalementJoueurDTO> getSignalements(StatutSignalement statut);
    JoueurDTO changerStatut(long idJoueur, StatutJoueur statut);
}
