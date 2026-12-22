package fr.miage.skull.client.proxy;

import fr.miage.skull.client.dtos.AchatDto;
import fr.miage.skull.client.dtos.ApparenceDto;
import fr.miage.skull.client.dtos.DemandeAchatDto;
import fr.miage.skull.client.dtos.ReponseCalculDto;
import org.springframework.http.HttpStatusCode;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import reactor.core.publisher.Mono;

import java.util.List;

public class MarketProxy {

    private final String baseUrl;
    private final WebClient webClient;

    public MarketProxy(String baseUrl) {
        this.baseUrl = baseUrl;
        this.webClient = WebClient.builder()
                .baseUrl(baseUrl)
                .build();
    }

    public Mono<List<ApparenceDto>> apparences(String jeton) {
        return webClient.get()
                .uri("/api/v1/apparences")
                .headers(entetes -> entetes.setBearerAuth(jeton))
                .retrieve()
                .onStatus(HttpStatusCode::isError, ProxyException::depuisReponse)
                .bodyToFlux(ApparenceDto.class)
                .collectList()
                .onErrorMap(WebClientRequestException.class, e -> ProxyException.injoignable(baseUrl));
    }

    public Mono<AchatDto> commencerAchat(long idApparence, String jeton) {
        return webClient.post()
                .uri("/api/v1/achats")
                .headers(entetes -> entetes.setBearerAuth(jeton))
                .bodyValue(new DemandeAchatDto(idApparence))
                .retrieve()
                .onStatus(HttpStatusCode::isError, ProxyException::depuisReponse)
                .bodyToMono(AchatDto.class)
                .onErrorMap(WebClientRequestException.class, e -> ProxyException.injoignable(baseUrl));
    }

    public Mono<AchatDto> validerAchat(long idAchat, int reponse, String jeton) {
        return webClient.post()
                .uri("/api/v1/achats/{idAchat}/validations", idAchat)
                .headers(entetes -> entetes.setBearerAuth(jeton))
                .bodyValue(new ReponseCalculDto(reponse))
                .retrieve()
                .onStatus(HttpStatusCode::isError, ProxyException::depuisReponse)
                .bodyToMono(AchatDto.class)
                .onErrorMap(WebClientRequestException.class, e -> ProxyException.injoignable(baseUrl));
    }

    public String urlImage(String nomFichier) {
        return baseUrl + "/images/" + nomFichier;
    }
}
