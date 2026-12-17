package fr.miage.skull.client.api;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

/** Vérifie que le client affiche les bons messages d'erreur. */
class ApiClientTest {

    private final ApiClient api = new ApiClient();

    /** Le service répond en JSON avec un champ "message" : on affiche ce message. */
    @Test
    void messageErreurJson() {
        assertEquals("Email déjà utilisé (409)",
                api.messageErreur(409, "{\"message\":\"Email déjà utilisé\"}"));
    }

    /** Le service répond en texte simple : on affiche ce texte. */
    @Test
    void messageErreurTexteBrut() {
        assertEquals("Non autorisé : Identifiants invalides",
                api.messageErreur(401, "Identifiants invalides"));
        assertEquals("Accès refusé : Compte banni", api.messageErreur(403, "Compte banni"));
    }

    /** Code non prévu et aucune explication : on affiche juste le code. */
    @Test
    void messageErreurSansCorps() {
        assertEquals("Erreur 500", api.messageErreur(500, ""));
    }

    /** Service éteint : on a une erreur claire, pas un plantage. */
    @Test
    void serviceEteintDonneUneErreurLisible() {
        // personne n'écoute sur le port 1, c'est comme un service éteint
        System.setProperty("skull.player.url", "http://localhost:1");
        ApiClient horsLigne = new ApiClient();
        ApiException e = assertThrows(ApiException.class, () -> horsLigne.connecter("a@b.fr", "x"));
        assertEquals(0, e.getStatut());
        assertTrue(e.getMessage().startsWith("Service injoignable"));
        System.clearProperty("skull.player.url");
    }

    /** Le GameService met son explication dans le champ "detail" : on l'affiche aussi. */
    @Test
    void messageErreurProblemDetail() {
        assertEquals("Ce n'est pas votre tour (409)", api.messageErreur(409,
                "{\"title\":\"Conflict\",\"status\":409,\"detail\":\"Ce n'est pas votre tour\"}"));
        assertEquals("L'enchère est invalide (422)",
                api.messageErreur(422, "{\"status\":422,\"detail\":\"L'enchère est invalide\"}"));
    }

    /** Sans explication du service, chaque code important a quand même sa phrase. */
    @Test
    void chaqueCodeAUnMessageParDefaut() {
        for (int statut : new int[]{400, 401, 403, 404, 409, 422}) {
            String message = api.messageErreur(statut, "");
            assertTrue(message.endsWith("(" + statut + ")"), message);
            // "Erreur 404" tout court ne serait pas assez clair
            assertFalse(message.startsWith("Erreur"), message);
        }
    }

    /** Du JSON sans "message" ni "detail" : on affiche notre phrase. */
    @Test
    void jsonSansExplicationDonneLeMessageParDefaut() {
        assertEquals("Élément introuvable (404)",
                api.messageErreur(404, "{\"status\":404,\"error\":\"Not Found\",\"path\":\"/x\"}"));
    }

    /** Vrai échange HTTP : un petit serveur de test répond toujours 403 "Compte banni". */
    @Test
    void erreurHttpDevientApiException() throws Exception {
        // port 0 = Java choisit un port libre
        HttpServer serveur = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        serveur.createContext("/api/v1/auth/login", echange -> {
            byte[] corps = "Compte banni".getBytes(StandardCharsets.UTF_8);
            echange.sendResponseHeaders(403, corps.length);
            echange.getResponseBody().write(corps);
            echange.close();
        });
        serveur.start();
        // le client parle à ce faux serveur au lieu du PlayerService
        System.setProperty("skull.player.url", "http://localhost:" + serveur.getAddress().getPort());
        try {
            ApiClient client = new ApiClient();
            ApiException e = assertThrows(ApiException.class, () -> client.connecter("a@b.fr", "x"));
            assertEquals(403, e.getStatut());
            assertEquals("Accès refusé : Compte banni", e.getMessage());
            // la connexion a échoué, donc il ne doit pas y avoir de session
            assertNull(client.getSession());
        } finally {
            // on remet tout comme avant, même si le test échoue
            System.clearProperty("skull.player.url");
            serveur.stop(0);
        }
    }
}