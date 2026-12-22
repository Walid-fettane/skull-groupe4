package fr.miage.skull.client.modele;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.*;

class SessionTest {

    private static String jeton(String contenu) {
        Base64.Encoder encodeur = Base64.getUrlEncoder().withoutPadding();
        return encodeur.encodeToString("{\"alg\":\"HS256\"}".getBytes(StandardCharsets.UTF_8)) + "."
                + encodeur.encodeToString(contenu.getBytes(StandardCharsets.UTF_8)) + ".signature";
    }

    @Test
    void lectureJetonJoueur() {
        Session session = Session.depuisReponseLogin("Bearer "
                + jeton("{\"sub\":\"alice@skull.fr\",\"idJoueur\":2,\"roles\":[\"ROLE_JOUEUR\"]}"));

        assertEquals(2L, session.idJoueur());
        assertEquals("alice@skull.fr", session.email());
        assertFalse(session.admin());
    }

    @Test
    void lectureJetonAdmin() {
        Session session = Session.depuisReponseLogin(
                jeton("{\"sub\":\"admin@skull.fr\",\"idJoueur\":1,\"roles\":[\"ROLE_ADMIN\"]}"));

        assertTrue(session.admin());
        assertEquals(1L, session.idJoueur());
    }

    @Test
    void jetonInvalideRefuse() {
        assertThrows(IllegalArgumentException.class, () -> Session.depuisReponseLogin("Bearer pasUnJeton"));
    }
}
