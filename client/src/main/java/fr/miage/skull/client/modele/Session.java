package fr.miage.skull.client.modele;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;

public record Session(String jeton, long idJoueur, String email, boolean admin) {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    @JsonIgnoreProperties(ignoreUnknown = true)
    record ContenuJeton(String sub, Long idJoueur, List<String> roles) {
    }

    public static Session depuisReponseLogin(String reponseLogin) {
        String jeton = reponseLogin.trim();
        if (jeton.startsWith("Bearer ")) {
            jeton = jeton.substring("Bearer ".length());
        }
        String[] parties = jeton.split("\\.");
        if (parties.length < 2) {
            throw new IllegalArgumentException("Jeton JWT invalide");
        }
        String contenu = new String(Base64.getUrlDecoder().decode(parties[1]), StandardCharsets.UTF_8);
        ContenuJeton claims = JSON.readValue(contenu, ContenuJeton.class);
        boolean admin = claims.roles() != null && claims.roles().contains("ROLE_ADMIN");
        long idJoueur = claims.idJoueur() == null ? 0 : claims.idJoueur();
        return new Session(jeton, idJoueur, claims.sub(), admin);
    }

    public String entete() {
        return "Bearer " + jeton;
    }
}
