package fr.miage.skull.client.proxy;

import fr.miage.skull.client.dtos.CoupDto;
import fr.miage.skull.client.dtos.DemandeSalonDto;
import fr.miage.skull.client.dtos.GameStateDto;
import fr.miage.skull.client.dtos.SalonDto;
import org.springframework.http.HttpStatusCode;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import reactor.core.publisher.Mono;

import java.util.List;

public class GameProxy {

    private final String baseUrl;
    private final WebClient webClient;

    public GameProxy(String baseUrl) {
        this.baseUrl = baseUrl;
        this.webClient = WebClient.builder()
                .baseUrl(baseUrl)
                .build();
    }

    public Mono<List<SalonDto>> salons(String jeton) {
        return webClient.get()
                .uri("/api/v1/salons")
                .headers(entetes -> entetes.setBearerAuth(jeton))
                .retrieve()
                .onStatus(HttpStatusCode::isError, ProxyException::depuisReponse)
                .bodyToFlux(SalonDto.class)
                .collectList()
                .onErrorMap(WebClientRequestException.class, e -> ProxyException.injoignable(baseUrl));
    }

    public Mono<SalonDto> salon(long idSalon, String jeton) {
        return webClient.get()
                .uri("/api/v1/salons/{idSalon}", idSalon)
                .headers(entetes -> entetes.setBearerAuth(jeton))
                .retrieve()
                .onStatus(HttpStatusCode::isError, ProxyException::depuisReponse)
                .bodyToMono(SalonDto.class)
                .onErrorMap(WebClientRequestException.class, e -> ProxyException.injoignable(baseUrl));
    }

    public Mono<SalonDto> creerSalon(DemandeSalonDto demande, String jeton) {
        return webClient.post()
                .uri("/api/v1/salons")
                .headers(entetes -> entetes.setBearerAuth(jeton))
                .bodyValue(demande)
                .retrieve()
                .onStatus(HttpStatusCode::isError, ProxyException::depuisReponse)
                .bodyToMono(SalonDto.class)
                .onErrorMap(WebClientRequestException.class, e -> ProxyException.injoignable(baseUrl));
    }

    public Mono<SalonDto> rejoindreSalon(long idSalon, String jeton) {
        return webClient.put()
                .uri("/api/v1/salons/{idSalon}/players/me", idSalon)
                .headers(entetes -> entetes.setBearerAuth(jeton))
                .retrieve()
                .onStatus(HttpStatusCode::isError, ProxyException::depuisReponse)
                .bodyToMono(SalonDto.class)
                .onErrorMap(WebClientRequestException.class, e -> ProxyException.injoignable(baseUrl));
    }

    public Mono<Void> quitterSalon(long idSalon, String jeton) {
        return webClient.delete()
                .uri("/api/v1/salons/{idSalon}/players/me", idSalon)
                .headers(entetes -> entetes.setBearerAuth(jeton))
                .retrieve()
                .onStatus(HttpStatusCode::isError, ProxyException::depuisReponse)
                .toBodilessEntity()
                .then()
                .onErrorMap(WebClientRequestException.class, e -> ProxyException.injoignable(baseUrl));
    }

    public Mono<GameStateDto> partie(long idGame, String jeton) {
        return webClient.get()
                .uri("/api/v1/games/{idGame}", idGame)
                .headers(entetes -> entetes.setBearerAuth(jeton))
                .retrieve()
                .onStatus(HttpStatusCode::isError, ProxyException::depuisReponse)
                .bodyToMono(GameStateDto.class)
                .onErrorMap(WebClientRequestException.class, e -> ProxyException.injoignable(baseUrl));
    }

    public Mono<GameStateDto> jouerCoup(long idGame, CoupDto coup, String jeton) {
        return webClient.post()
                .uri("/api/v1/games/{idGame}/moves", idGame)
                .headers(entetes -> entetes.setBearerAuth(jeton))
                .bodyValue(coup)
                .retrieve()
                .onStatus(HttpStatusCode::isError, ProxyException::depuisReponse)
                .bodyToMono(GameStateDto.class)
                .onErrorMap(WebClientRequestException.class, e -> ProxyException.injoignable(baseUrl));
    }
}
