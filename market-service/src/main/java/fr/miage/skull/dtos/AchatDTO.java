package fr.miage.skull.dtos;

import fr.miage.skull.modele.StatutAchat;

// sans le résultat attendu (secret)
public record AchatDTO(Long idAchat, Long idApparence, String operation, StatutAchat statut) {
}
