package fr.miage.skull.client.dtos;

public record SignalementDto(Long idSignalement, Long idJoueurSignale, Long idPartie, String raison, String statut) {
}
