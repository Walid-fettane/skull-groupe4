package fr.miage.skull.client.dtos;

public record SalonDto(Long idSalon, Long idCreateur, long nbMaxJoueur, long nbAi, String status, Long idGame) {
}
