package fr.miage.skull.dtos;

import fr.miage.skull.modele.StatutSignalement;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

// idSignalement et statut sont remplis par le serveur
public record SignalementJoueurDTO(Long idSignalement,
                                   @NotNull Long idJoueurSignale,
                                   @NotNull Long idPartie,
                                   @NotBlank String raison,
                                   StatutSignalement statut) {
}
