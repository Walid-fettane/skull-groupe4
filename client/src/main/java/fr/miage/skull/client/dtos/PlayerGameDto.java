package fr.miage.skull.client.dtos;

import java.util.List;

public record PlayerGameDto(long playerId, String username, long skinId, int disqueMain,
                            List<DisqueDto> disques, int manchesGagnees) {
}
