package fr.miage.skull.client.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * Point d'accès unique du client vers les web services REST.
 * Les URL peuvent être changées avec -Dskull.player.url=... ou la variable SKULL_PLAYER_URL (idem game, ladder).
 */
public class ApiClient {

    private final String urlPlayer = config("skull.player.url", "SKULL_PLAYER_URL", "http://localhost:8081");
    private final String urlGame = config("skull.game.url", "SKULL_GAME_URL", "http://localhost:8082");
    private final String urlLadder = config("skull.ladder.url", "SKULL_LADDER_URL", "http://localhost:8083");

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private final ObjectMapper json = new ObjectMapper();

    private Session session;

    // ---------- PlayerService ----------

    public void inscrire(String email, String motDePasse) throws ApiException {
        ObjectNode corps = json.createObjectNode().put("email", email).put("motDePasse", motDePasse);
        envoyer(requete(urlPlayer + "/api/v1/joueurs").POST(corpsJson(corps)));
    }

    public Session connecter(String email, String motDePasse) throws ApiException {
        ObjectNode corps = json.createObjectNode().put("email", email).put("motDePasse", motDePasse);
        String reponse = envoyer(requete(urlPlayer + "/api/v1/auth/login").POST(corpsJson(corps)));
        session = Session.depuisReponseLogin(reponse);
        return session;
    }

    public void deconnecter() {
        session = null;
    }

    public Session getSession() {
        return session;
    }

    public void signaler(long idJoueurSignale, long idPartie, String raison) throws ApiException {
        ObjectNode corps = json.createObjectNode()
                .put("idJoueurSignale", idJoueurSignale).put("idPartie", idPartie).put("raison", raison);
        envoyer(requete(urlPlayer + "/api/v1/signalements").POST(corpsJson(corps)));
    }

    public JsonNode signalements() throws ApiException {
        return lireJson(envoyer(requete(urlPlayer + "/api/v1/admin/signalements").GET()));
    }

    /** @param statut "BANNI" ou "ACTIF" */
    public void changerStatut(long idJoueur, String statut) throws ApiException {
        ObjectNode corps = json.createObjectNode().put("statut", statut);
        envoyer(requete(urlPlayer + "/api/v1/admin/joueurs/" + idJoueur)
                .method("PATCH", corpsJson(corps)));
    }

    // ---------- GameService : salons ----------

    public JsonNode listerSalons() throws ApiException {
        return lireJson(envoyer(requete(urlGame + "/api/v1/salons").GET()));
    }

    public JsonNode getSalon(long idSalon) throws ApiException {
        return lireJson(envoyer(requete(urlGame + "/api/v1/salons/" + idSalon).GET()));
    }

    public JsonNode creerSalon(int nbMaxJoueurs, int nbIA) throws ApiException {
        ObjectNode corps = json.createObjectNode()
                .put("idCreateur", session.idJoueur()).put("nbMaxJoueur", nbMaxJoueurs).put("nbAi", nbIA);
        return lireJson(envoyer(requete(urlGame + "/api/v1/salons").POST(corpsJson(corps))));
    }

    public JsonNode joindreSalon(long idSalon) throws ApiException {
        String url = urlGame + "/api/v1/salons/" + idSalon + "/joindre?idJoueur=" + session.idJoueur();
        return lireJson(envoyer(requete(url).POST(HttpRequest.BodyPublishers.noBody())));
    }

    public void quitterSalon(long idSalon) throws ApiException {
        String url = urlGame + "/api/v1/salons/" + idSalon + "/quitter?idJoueur=" + session.idJoueur();
        envoyer(requete(url).DELETE());
    }

    // ---------- GameService : partie ----------

    public JsonNode etatPartie(long idGame) throws ApiException {
        return lireJson(envoyer(requete(urlGame + "/api/v1/games/" + idGame)
                .header("X-Player-Id", String.valueOf(session.idJoueur())).GET()));
    }

    /**
     * Joue un coup. Le GameService valide tous les champs numériques en @Positive,
     * donc on met 1 dans ceux qui ne servent pas pour ce type de coup (comme le fait l'IA).
     */
    public JsonNode jouerCoup(long idGame, String coupType, String disqueType,
                              int slotDisque, int enchere, long idJoueurCible) throws ApiException {
        ObjectNode corps = json.createObjectNode()
                .put("coupType", coupType)
                .put("slotDisque", Math.max(1, slotDisque))
                .put("encherirNb", Math.max(1, enchere))
                .put("revelerPlayerId", Math.max(1, idJoueurCible));
        if (disqueType != null) {
            corps.put("disqueType", disqueType);
        }
        return lireJson(envoyer(requete(urlGame + "/api/v1/games/" + idGame + "/moves")
                .header("X-Player-Id", String.valueOf(session.idJoueur())).POST(corpsJson(corps))));
    }

    // ---------- LadderService ----------

    public JsonNode classement() throws ApiException {
        return lireJson(envoyer(requete(urlLadder + "/api/v1/ladder").GET()));
    }

    /** Historique du joueur connecté (404 s'il n'a encore fini aucune partie). */
    public JsonNode historique() throws ApiException {
        return lireJson(envoyer(requete(urlLadder + "/api/v1/historique/" + session.idJoueur()).GET()));
    }

    // ---------- outils HTTP ----------

    private HttpRequest.Builder requete(String url) {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(10))
                .header("Accept", "application/json");
        if (session != null) {
            builder.header("Authorization", session.entete());
        }
        return builder;
    }

    private HttpRequest.BodyPublisher corpsJson(JsonNode corps) {
        return HttpRequest.BodyPublishers.ofString(corps.toString());
    }

    private String envoyer(HttpRequest.Builder builder) throws ApiException {
        HttpRequest req = builder.header("Content-Type", "application/json").build();
        try {
            HttpResponse<String> rep = http.send(req, HttpResponse.BodyHandlers.ofString());
            if (rep.statusCode() >= 400) {
                throw new ApiException(rep.statusCode(), messageErreur(rep.statusCode(), rep.body()));
            }
            return rep.body();
        } catch (IOException e) {
            throw new ApiException(0, "Service injoignable : " + req.uri().getHost() + ":" + req.uri().getPort()
                    + " (est-il lancé ?)");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ApiException(0, "Requête interrompue");
        }
    }

    private JsonNode lireJson(String texte) throws ApiException {
        try {
            return texte == null || texte.isBlank() ? json.nullNode() : json.readTree(texte);
        } catch (IOException e) {
            throw new ApiException(0, "Réponse JSON invalide");
        }
    }

    /** Message lisible pour l'utilisateur à partir de la réponse d'erreur du service. */
    String messageErreur(int statut, String corps) {
        String detail = corps == null ? "" : corps.trim();
        try {
            JsonNode noeud = json.readTree(detail);
            for (String champ : new String[]{"message", "detail", "error"}) {
                if (noeud.hasNonNull(champ)) {
                    detail = noeud.get(champ).asText();
                    break;
                }
            }
        } catch (IOException ignore) {
            // corps en texte brut : on le garde tel quel
        }
        return switch (statut) {
            case 401 -> "Non autorisé" + (detail.isEmpty() ? "" : " : " + detail);
            case 403 -> "Accès refusé" + (detail.isEmpty() ? "" : " : " + detail);
            default -> detail.isEmpty() ? "Erreur " + statut : detail + " (" + statut + ")";
        };
    }

    private static String config(String propriete, String variable, String parDefaut) {
        String valeur = System.getProperty(propriete);
        if (valeur == null || valeur.isBlank()) {
            valeur = System.getenv(variable);
        }
        return valeur == null || valeur.isBlank() ? parDefaut : valeur;
    }
}