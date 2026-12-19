package fr.miage.skull.client.proxy;

import fr.miage.skull.client.dtos.IdentifiantsDto;
import fr.miage.skull.client.dtos.JoueurDto;
import org.springframework.http.HttpStatusCode;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import reactor.core.publisher.Mono;

public class PlayerProxy {

    private final String baseUrl;
    private final WebClient webClient;

    public PlayerProxy(String baseUrl) {
        this.baseUrl = baseUrl;
        this.webClient = WebClient.builder()
                .baseUrl(baseUrl)
                .build();
    }

    public Mono<JoueurDto> inscrire(IdentifiantsDto identifiants) {
        return webClient.post()
                .uri("/api/v1/joueurs")
                .bodyValue(identifiants)
                .retrieve()
                .onStatus(HttpStatusCode::isError, ProxyException::depuisReponse)
                .bodyToMono(JoueurDto.class)
                .onErrorMap(WebClientRequestException.class, e -> ProxyException.injoignable(baseUrl));
    }

    public Mono<String> connecter(IdentifiantsDto identifiants) {
        return webClient.post()
                .uri("/api/v1/auth/login")
                .bodyValue(identifiants)
                .retrieve()
                .onStatus(HttpStatusCode::isError, ProxyException::depuisReponse)
                .bodyToMono(String.class)
                .onErrorMap(WebClientRequestException.class, e -> ProxyException.injoignable(baseUrl));
    }
}
