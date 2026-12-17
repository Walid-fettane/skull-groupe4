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
 * Seule classe du client qui parle aux services REST.
 * Les écrans appellent ses méthodes et ne font jamais de requête HTTP eux-mêmes.
 */
public class ApiClient {

    // adresse de chaque service : localhost par défaut, modifiable avec une variable (ex. SKULL_PLAYER_URL)
    private final String urlPlayer = config("skull.player.url", "SKULL_PLAYER_URL", "http://localhost:8081");
    private final String urlGame = config("skull.game.url", "SKULL_GAME_URL", "http://localhost:8082");
    private final String urlLadder = config("skull.ladder.url", "SKULL_LADDER_URL", "http://localhost:8083");
    private final String urlMarket = config("skull.market.url", "SKULL_MARKET_URL", "http://localhost:8084");

    // http envoie les requêtes (on abandonne si la connexion prend plus de 5 s)
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    // json écrit et lit le JSON
    private final ObjectMapper json = new ObjectMapper();

    // le joueur connecté et son jeton (null si personne n'est connecté)
    private Session session;

    // ---------- PlayerService : comptes, signalements, admin ----------

    /** Crée un compte. */
    public void inscrire(String email, String motDePasse) throws ApiException {
        ObjectNode corps = json.createObjectNode().put("email", email).put("motDePasse", motDePasse);
        envoyer(requete(urlPlayer + "/api/v1/joueurs").POST(corpsJson(corps)));
    }

    /** Connecte le joueur : le service renvoie un jeton JWT, qu'on garde dans la session. */
    public Session connecter(String email, String motDePasse) throws ApiException {
        ObjectNode corps = json.createObjectNode().put("email", email).put("motDePasse", motDePasse);
        String reponse = envoyer(requete(urlPlayer + "/api/v1/auth/login").POST(corpsJson(corps)));
        session = Session.depuisReponseLogin(reponse);
        return session;
    }

    /** Déconnecte le joueur : on oublie simplement le jeton. */
    public void deconnecter() {
        session = null;
    }

    public Session getSession() {
        return session;
    }

    /** Signale un joueur pour une partie, avec une raison. */
    public void signaler(long idJoueurSignale, long idPartie, String raison) throws ApiException {
        ObjectNode corps = json.createObjectNode()
                .put("idJoueurSignale", idJoueurSignale).put("idPartie", idPartie).put("raison", raison);
        envoyer(requete(urlPlayer + "/api/v1/signalements").POST(corpsJson(corps)));
    }

    /** Liste des signalements (réservé à l'admin). */
    public JsonNode signalements() throws ApiException {
        return lireJson(envoyer(requete(urlPlayer + "/api/v1/admin/signalements").GET()));
    }

    /** Bannit ou réactive un joueur (réservé à l'admin). Le statut vaut "BANNI" ou "ACTIF". */
    public void changerStatut(long idJoueur, String statut) throws ApiException {
        ObjectNode corps = json.createObjectNode().put("statut", statut);
        // PATCH = on modifie une seule partie du joueur, ici son statut
        envoyer(requete(urlPlayer + "/api/v1/admin/joueurs/" + idJoueur)
                .method("PATCH", corpsJson(corps)));
    }

    // ---------- GameService : salons ----------

    /** Liste des salons qui attendent des joueurs. */
    public JsonNode listerSalons() throws ApiException {
        return lireJson(envoyer(requete(urlGame + "/api/v1/salons").GET()));
    }

    /** Détail d'un salon. Quand il est plein, il contient le numéro de la partie. */
    public JsonNode getSalon(long idSalon) throws ApiException {
        return lireJson(envoyer(requete(urlGame + "/api/v1/salons/" + idSalon).GET()));
    }

    /** Crée un salon avec un nombre de joueurs max et un nombre d'IA. */
    public JsonNode creerSalon(int nbMaxJoueurs, int nbIA) throws ApiException {
        // idCreateur est encore demandé par le service des salons
        ObjectNode corps = json.createObjectNode()
                .put("idCreateur", session.idJoueur()).put("nbMaxJoueur", nbMaxJoueurs).put("nbAi", nbIA);
        return lireJson(envoyer(requete(urlGame + "/api/v1/salons").POST(corpsJson(corps))));
    }

    /** Rejoint un salon. */
    public JsonNode joindreSalon(long idSalon) throws ApiException {
        // pas d'id à envoyer : le GameService sait qui on est grâce au jeton
        String url = urlGame + "/api/v1/salons/" + idSalon + "/joindre";
        return lireJson(envoyer(requete(url).POST(HttpRequest.BodyPublishers.noBody())));
    }

    /** Quitte un salon ou une partie. */
    public void quitterSalon(long idSalon) throws ApiException {
        String url = urlGame + "/api/v1/salons/" + idSalon + "/quitter";
        envoyer(requete(url).DELETE());
    }

    // ---------- GameService : partie ----------

    /** État de la partie. PartieVue l'appelle toutes les 1,5 s. */
    public JsonNode etatPartie(long idGame) throws ApiException {
        return lireJson(envoyer(requete(urlGame + "/api/v1/games/" + idGame).GET()));
    }

    /**
     * Joue un coup (poser un disque, enchérir, passer, révéler, enlever un disque).
     * Le GameService refuse les nombres à 0, donc on met 1 dans les champs inutiles pour ce coup.
     */
    public JsonNode jouerCoup(long idGame, String coupType, String disqueType,
                              int slotDisque, int enchere, long idJoueurCible) throws ApiException {
        ObjectNode corps = json.createObjectNode()
                .put("coupType", coupType)
                .put("slotDisque", Math.max(1, slotDisque))
                .put("encherirNb", Math.max(1, enchere))
                .put("revelerPlayerId", Math.max(1, idJoueurCible));
        // le type de disque (fleur ou crâne) ne sert que quand on pose un disque
        if (disqueType != null) {
            corps.put("disqueType", disqueType);
        }
        return lireJson(envoyer(requete(urlGame + "/api/v1/games/" + idGame + "/moves")
                .POST(corpsJson(corps))));
    }

    // ---------- LadderService : classement et historique ----------

    /** Classement de tous les joueurs. */
    public JsonNode classement() throws ApiException {
        return lireJson(envoyer(requete(urlLadder + "/api/v1/ladder").GET()));
    }

    /** Historique du joueur connecté (404 s'il n'a encore fini aucune partie). */
    public JsonNode historique() throws ApiException {
        return lireJson(envoyer(requete(urlLadder + "/api/v1/historique/" + session.idJoueur()).GET()));
    }

    // ---------- MarketService : boutique ----------

    /** Liste des apparences de la boutique. */
    public JsonNode apparences() throws ApiException {
        return lireJson(envoyer(requete(urlMarket + "/api/v1/apparences").GET()));
    }

    /** Commence un achat : le service renvoie un calcul à résoudre. */
    public JsonNode commencerAchat(long idApparence) throws ApiException {
        ObjectNode corps = json.createObjectNode().put("idApparence", idApparence);
        return lireJson(envoyer(requete(urlMarket + "/api/v1/achats").POST(corpsJson(corps))));
    }

    /** Envoie la réponse au calcul (erreur 422 si elle est fausse). */
    public JsonNode validerAchat(long idAchat, int reponse) throws ApiException {
        ObjectNode corps = json.createObjectNode().put("reponse", reponse);
        return lireJson(envoyer(requete(urlMarket + "/api/v1/achats/" + idAchat + "/validations")
                .POST(corpsJson(corps))));
    }

    /** Adresse complète d'une image de la boutique. */
    public String urlImage(String nomFichier) {
        return urlMarket + "/images/" + nomFichier;
    }

    // ---------- outils HTTP, utilisés par toutes les méthodes au-dessus ----------

    /** Prépare une requête et ajoute le jeton JWT si on est connecté. */
    private HttpRequest.Builder requete(String url) {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(10)) // on attend la réponse 10 s maximum
                .header("Accept", "application/json");
        if (session != null) {
            // l'en-tête vaut "Bearer " + le jeton : il prouve au service qui on est
            builder.header("Authorization", session.entete());
        }
        return builder;
    }

    /** Transforme un objet JSON en texte pour l'envoyer dans la requête. */
    private HttpRequest.BodyPublisher corpsJson(JsonNode corps) {
        return HttpRequest.BodyPublishers.ofString(corps.toString());
    }

    /** Envoie la requête et renvoie la réponse. En cas de problème, lève une ApiException. */
    private String envoyer(HttpRequest.Builder builder) throws ApiException {
        HttpRequest req = builder.header("Content-Type", "application/json").build();
        try {
            HttpResponse<String> rep = http.send(req, HttpResponse.BodyHandlers.ofString());
            // à partir de 400, c'est une erreur (401, 403, 404...)
            if (rep.statusCode() >= 400) {
                throw new ApiException(rep.statusCode(), messageErreur(rep.statusCode(), rep.body()));
            }
            return rep.body();
        } catch (IOException e) {
            // aucune réponse : le service est sûrement éteint. On met 0, car il n'y a pas de code HTTP
            throw new ApiException(0, "Service injoignable : " + req.uri().getHost() + ":" + req.uri().getPort()
                    + " (est-il lancé ?)");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ApiException(0, "Requête interrompue");
        }
    }

    /** Transforme le texte reçu en objet JSON. */
    private JsonNode lireJson(String texte) throws ApiException {
        try {
            return texte == null || texte.isBlank() ? json.nullNode() : json.readTree(texte);
        } catch (IOException e) {
            throw new ApiException(0, "Réponse JSON invalide");
        }
    }

    /** Choisit la phrase à afficher quand un service répond par une erreur. */
    String messageErreur(int statut, String corps) {
        String detail = corps == null ? "" : corps.trim();
        try {
            JsonNode noeud = json.readTree(detail);
            if (noeud.isObject()) {
                // réponse en JSON : l'explication est dans "message" ou dans "detail"
                detail = noeud.path("message").asText(noeud.path("detail").asText(""));
            }
        } catch (IOException ignore) {
            // réponse en texte simple : on la garde telle quelle
        }
        // le service n'a rien expliqué : on affiche notre propre phrase
        if (detail.isEmpty()) {
            return messageParDefaut(statut);
        }
        // sinon on affiche son explication
        return switch (statut) {
            case 401 -> "Non autorisé : " + detail;
            case 403 -> "Accès refusé : " + detail;
            default -> detail + " (" + statut + ")";
        };
    }

    /** Phrase affichée quand le service renvoie une erreur sans explication. */
    private String messageParDefaut(int statut) {
        return switch (statut) {
            case 400 -> "Données invalides, vérifiez votre saisie (400)";
            // 401 : soit on n'est pas encore connecté, soit le jeton n'est plus valable
            case 401 -> session == null
                    ? "Demande refusée, vérifiez l'email et le mot de passe (401)"
                    : "Session expirée, reconnectez-vous (401)";
            case 403 -> "Accès refusé, vous n'avez pas les droits (403)";
            case 404 -> "Élément introuvable (404)";
            case 409 -> "Action impossible dans l'état actuel (409)";
            case 422 -> "Action refusée, elle ne respecte pas les règles (422)";
            default -> "Erreur " + statut;
        };
    }

    /** Cherche une adresse : d'abord l'option Java (-D), puis la variable d'environnement, sinon localhost. */
    private static String config(String propriete, String variable, String parDefaut) {
        String valeur = System.getProperty(propriete);
        if (valeur == null || valeur.isBlank()) {
            valeur = System.getenv(variable);
        }
        return valeur == null || valeur.isBlank() ? parDefaut : valeur;
    }
}