package fr.miage.skull.service;

import fr.miage.skull.FinPartieDTO;
import fr.miage.skull.security.JwtService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;

@Component
public class LadderClient {

    private static final String CHEMIN_FIN_PARTIE = "/api/v1/historique/games";

    private final RestClient restClient;
    private final JwtService jwtService;

    public LadderClient(@Value("${skull.ladder-service.url}") String urlLadderService, JwtService jwtService) {
        this.restClient = RestClient.create(urlLadderService);
        this.jwtService = jwtService;
    }

    public void enregistrerFinPartie(FinPartieDTO finPartie) {
        try {
            restClient.post()
                    .uri(CHEMIN_FIN_PARTIE)
                    .headers(entetes -> entetes.setBearerAuth(
                            jwtService.generateToken("game-service", 0L, List.of("ROLE_SERVICE"))))
                    .body(finPartie)
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException e) {
        }
    }
}
