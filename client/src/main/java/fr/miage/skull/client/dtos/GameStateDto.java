package fr.miage.skull.client.dtos;

import java.util.List;

public record GameStateDto(long gameId, String status, String statusCoup, long coupNumero, long idJoueurCourant,
                           int enchereEnCours, MesDisquesDto mesDisques, DisqueFinChallengeDto dFinChallengeDTO,
                           List<PlayerGameDto> playerGames, Long vainqueurId) {
}
