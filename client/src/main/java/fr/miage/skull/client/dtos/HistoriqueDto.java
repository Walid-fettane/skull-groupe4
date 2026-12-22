package fr.miage.skull.client.dtos;

import java.time.LocalDateTime;

public record HistoriqueDto(Long idPartie, LocalDateTime dateFin, int score, int tuilesRestantes, boolean vainqueur) {
}
