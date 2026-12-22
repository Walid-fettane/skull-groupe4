package fr.miage.skull.client.proxy;

import com.sun.net.httpserver.HttpServer;
import fr.miage.skull.client.dtos.IdentifiantsDto;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class ProxyExceptionTest {

    private static final IdentifiantsDto IDENTIFIANTS = new IdentifiantsDto("a@b.fr", "x");

    @Test
    void messageDuService() {
        assertEquals("Email déjà utilisé (409)",
                ProxyException.message(409, "{\"message\":\"Email déjà utilisé\"}"));
        assertEquals("L'enchère est invalide (422)",
                ProxyException.message(422, "{\"status\":422,\"detail\":\"L'enchère est invalide\"}"));
        assertEquals("Accès refusé : Compte banni", ProxyException.message(403, "Compte banni"));
    }

    @Test
    void messageParDefaut() {
        assertEquals("Élément introuvable (404)", ProxyException.message(404, ""));
        assertEquals("Erreur 500", ProxyException.message(500, ""));
    }

    @Test
    void serviceEteint() {
        PlayerProxy proxy = new PlayerProxy("http://localhost:1");
        ProxyException e = assertThrows(ProxyException.class, () -> proxy.connecter(IDENTIFIANTS).block());

        assertEquals(0, e.getStatut());
        assertTrue(e.getMessage().startsWith("Service injoignable"));
    }

    @Test
    void erreurHttpDevientProxyException() throws Exception {
        HttpServer serveur = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        serveur.createContext("/", echange -> {
            byte[] corps = "Compte banni".getBytes(StandardCharsets.UTF_8);
            echange.sendResponseHeaders(403, corps.length);
            echange.getResponseBody().write(corps);
            echange.close();
        });
        serveur.start();
        try {
            PlayerProxy proxy = new PlayerProxy("http://localhost:" + serveur.getAddress().getPort());
            ProxyException e = assertThrows(ProxyException.class, () -> proxy.connecter(IDENTIFIANTS).block());
            assertEquals(403, e.getStatut());
            assertEquals("Accès refusé : Compte banni", e.getMessage());
        } finally {
            serveur.stop(0);
        }
    }
}
