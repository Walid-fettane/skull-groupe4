package fr.miage.skull.client.proxy;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.springframework.web.reactive.function.client.ClientResponse;
import reactor.core.publisher.Mono;
import tools.jackson.databind.json.JsonMapper;

public class ProxyException extends RuntimeException {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private final int statut;

    public ProxyException(int statut, String message) {
        super(message);
        this.statut = statut;
    }

    public int getStatut() {
        return statut;
    }

    static Mono<ProxyException> depuisReponse(ClientResponse reponse) {
        int statut = reponse.statusCode().value();
        return reponse.bodyToMono(String.class)
                .defaultIfEmpty("")
                .map(corps -> new ProxyException(statut, message(statut, corps)));
    }

    static ProxyException injoignable(String baseUrl) {
        return new ProxyException(0, "Service injoignable : " + baseUrl + " (est-il lancé ?)");
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record CorpsErreur(String message, String detail) {
    }

    static String message(int statut, String corps) {
        String detail = corps == null ? "" : corps.trim();
        if (detail.startsWith("{")) {
            try {
                CorpsErreur erreur = JSON.readValue(detail, CorpsErreur.class);
                detail = erreur.message() != null ? erreur.message()
                        : erreur.detail() != null ? erreur.detail() : "";
            } catch (RuntimeException e) {
                detail = "";
            }
        }
        if (detail.isEmpty()) {
            return messageParDefaut(statut);
        }
        return switch (statut) {
            case 401 -> "Non autorisé : " + detail;
            case 403 -> "Accès refusé : " + detail;
            default -> detail + " (" + statut + ")";
        };
    }

    private static String messageParDefaut(int statut) {
        return switch (statut) {
            case 400 -> "Données invalides, vérifiez votre saisie (400)";
            case 401 -> "Non autorisé, reconnectez-vous (401)";
            case 403 -> "Accès refusé, vous n'avez pas les droits (403)";
            case 404 -> "Élément introuvable (404)";
            case 409 -> "Action impossible dans l'état actuel (409)";
            case 422 -> "Action refusée, elle ne respecte pas les règles (422)";
            default -> "Erreur " + statut;
        };
    }
}
