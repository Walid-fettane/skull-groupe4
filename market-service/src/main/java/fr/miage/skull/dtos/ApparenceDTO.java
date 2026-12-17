package fr.miage.skull.dtos;

import fr.miage.skull.modele.StatutApparence;

public record ApparenceDTO(Long idApparence, String nom, String culture,
                           String imageFleur, String imageCrane, StatutApparence statut) {
}
