package fr.miage.skull.client.proxy;

import fr.miage.skull.client.dtos.IdentifiantsDto;
import fr.miage.skull.client.dtos.JoueurDto;
import fr.miage.skull.client.dtos.SignalementDto;
import fr.miage.skull.client.dtos.StatutDto;
import org.springframework.http.HttpStatusCode;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import reactor.core.publisher.Mono;

import java.util.List;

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

    public Mono<SignalementDto> signaler(SignalementDto signalement, String jeton) {
        return webClient.post()
                .uri("/api/v1/signalements")
                .headers(entetes -> entetes.setBearerAuth(jeton))
                .bodyValue(signalement)
                .retrieve()
                .onStatus(HttpStatusCode::isError, ProxyException::depuisReponse)
                .bodyToMono(SignalementDto.class)
                .onErrorMap(WebClientRequestException.class, e -> ProxyException.injoignable(baseUrl));
    }

    public Mono<List<SignalementDto>> signalements(String jeton) {
        return webClient.get()
                .uri("/api/v1/admin/signalements")
                .headers(entetes -> entetes.setBearerAuth(jeton))
                .retrieve()
                .onStatus(HttpStatusCode::isError, ProxyException::depuisReponse)
                .bodyToFlux(SignalementDto.class)
                .collectList()
                .onErrorMap(WebClientRequestException.class, e -> ProxyException.injoignable(baseUrl));
    }

    public Mono<JoueurDto> changerStatut(long idJoueur, String statut, String jeton) {
        return webClient.patch()
                .uri("/api/v1/admin/joueurs/{idJoueur}", idJoueur)
                .headers(entetes -> entetes.setBearerAuth(jeton))
                .bodyValue(new StatutDto(statut))
                .retrieve()
                .onStatus(HttpStatusCode::isError, ProxyException::depuisReponse)
                .bodyToMono(JoueurDto.class)
                .onErrorMap(WebClientRequestException.class, e -> ProxyException.injoignable(baseUrl));
    }
}
