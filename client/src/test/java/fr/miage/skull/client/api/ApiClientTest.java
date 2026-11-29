package fr.miage.skull.client.api;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ApiClientTest {

    private final ApiClient api = new ApiClient();

    @Test
    void messageErreurJson() {
        assertEquals("Email déjà utilisé (409)",
                api.messageErreur(409, "{\"message\":\"Email déjà utilisé\"}"));
    }

    @Test
    void messageErreurTexteBrut() {
        assertEquals("Non autorisé : Identifiants invalides",
                api.messageErreur(401, "Identifiants invalides"));
        assertEquals("Accès refusé : Compte banni", api.messageErreur(403, "Compte banni"));
    }

    @Test
    void messageErreurSansCorps() {
        assertEquals("Erreur 500", api.messageErreur(500, ""));
    }

    @Test
    void serviceEteintDonneUneErreurLisible() {
        System.setProperty("skull.player.url", "http://localhost:1");
        ApiClient horsLigne = new ApiClient();
        ApiException e = assertThrows(ApiException.class, () -> horsLigne.connecter("a@b.fr", "x"));
        assertEquals(0, e.getStatut());
        assertTrue(e.getMessage().startsWith("Service injoignable"));
        System.clearProperty("skull.player.url");
    }
}