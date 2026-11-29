package fr.miage.skull.client.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * Joueur connecté : le jeton JWT renvoyé par le PlayerService et les infos qu'il contient.
 * Le jeton est seulement décodé ici (pas vérifié) : c'est le rôle des services.
 */
public record Session(String jeton, long idJoueur, String email, boolean admin) {

    private static final ObjectMapper JSON = new ObjectMapper();

    /** @param reponseLogin texte renvoyé par POST /api/v1/auth/login, ex. "Bearer eyJ..." */
    public static Session depuisReponseLogin(String reponseLogin) {
        String jeton = reponseLogin.trim();
        if (jeton.startsWith("Bearer ")) {
            jeton = jeton.substring("Bearer ".length());
        }
        String[] parties = jeton.split("\\.");
        if (parties.length < 2) {
            throw new IllegalArgumentException("Jeton JWT invalide");
        }
        try {
            byte[] payload = Base64.getUrlDecoder().decode(parties[1]);
            JsonNode claims = JSON.readTree(new String(payload, StandardCharsets.UTF_8));
            boolean admin = false;
            for (JsonNode role : claims.path("roles")) {
                if ("ROLE_ADMIN".equals(role.asText())) {
                    admin = true;
                }
            }
            return new Session(jeton, claims.path("idJoueur").asLong(), claims.path("sub").asText(), admin);
        } catch (Exception e) {
            throw new IllegalArgumentException("Jeton JWT illisible", e);
        }
    }

    /** Valeur de l'en-tête Authorization à envoyer aux services. */
    public String entete() {
        return "Bearer " + jeton;
    }
}