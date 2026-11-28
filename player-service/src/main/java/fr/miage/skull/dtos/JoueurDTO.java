package fr.miage.skull.dtos;

import fr.miage.skull.modele.Role;
import fr.miage.skull.modele.StatutJoueur;
import java.time.LocalDate;

// Pas de mot de passe : il ne sort jamais du service
public record JoueurDTO(Long idJoueur, String email, Role role, StatutJoueur statut, LocalDate dateInscription) {
}
