package fr.miage.skull.dtos;

import fr.miage.skull.modele.StatutJoueur;
import jakarta.validation.constraints.NotNull;

public record StatutDTO(@NotNull StatutJoueur statut) {
}
