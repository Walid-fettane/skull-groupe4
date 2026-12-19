package fr.miage.skull.client.dtos;

import java.time.LocalDate;

public record JoueurDto(Long idJoueur, String email, String role, String statut, LocalDate dateInscription) {
}
