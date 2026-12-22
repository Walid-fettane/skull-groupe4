package fr.miage.skull.client.proxy;

import fr.miage.skull.client.dtos.HistoriqueDto;
import fr.miage.skull.client.dtos.JoueurStatsDto;
import org.springframework.http.HttpStatusCode;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import reactor.core.publisher.Mono;

import java.util.List;

public class LadderProxy {

    private final String baseUrl;
    private final WebClient webClient;

    public LadderProxy(String baseUrl) {
        this.baseUrl = baseUrl;
        this.webClient = WebClient.builder()
                .baseUrl(baseUrl)
                .build();
    }

    public Mono<List<JoueurStatsDto>> classement(String jeton) {
        return webClient.get()
                .uri("/api/v1/ladder")
                .headers(entetes -> entetes.setBearerAuth(jeton))
                .retrieve()
                .onStatus(HttpStatusCode::isError, ProxyException::depuisReponse)
                .bodyToFlux(JoueurStatsDto.class)
                .collectList()
                .onErrorMap(WebClientRequestException.class, e -> ProxyException.injoignable(baseUrl));
    }

    public Mono<List<HistoriqueDto>> historique(long idJoueur, String jeton) {
        return webClient.get()
                .uri("/api/v1/historique/{idJoueur}", idJoueur)
                .headers(entetes -> entetes.setBearerAuth(jeton))
                .retrieve()
                .onStatus(HttpStatusCode::isError, ProxyException::depuisReponse)
                .bodyToFlux(HistoriqueDto.class)
                .collectList()
                .onErrorResume(ProxyException.class, e -> e.getStatut() == 404
                        ? Mono.just(List.<HistoriqueDto>of())
                        : Mono.<List<HistoriqueDto>>error(e))
                .onErrorMap(WebClientRequestException.class, e -> ProxyException.injoignable(baseUrl));
    }
}
