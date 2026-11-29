package fr.miage.skull.client.api;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.*;

class SessionTest {

    /** Construit un faux jeton "en-tête.payload.signature" comme celui du PlayerService. */
    private static String jeton(String payloadJson) {
        Base64.Encoder enc = Base64.getUrlEncoder().withoutPadding();
        return enc.encodeToString("{\"alg\":\"HS256\"}".getBytes(StandardCharsets.UTF_8)) + "."
                + enc.encodeToString(payloadJson.getBytes(StandardCharsets.UTF_8)) + ".signature";
    }

    @Test
    void lectureJetonJoueur() {
        String reponse = "Bearer " + jeton("{\"sub\":\"alice@skull.fr\",\"idJoueur\":2,\"roles\":[\"ROLE_JOUEUR\"]}");

        Session session = Session.depuisReponseLogin(reponse);

        assertEquals(2L, session.idJoueur());
        assertEquals("alice@skull.fr", session.email());
        assertFalse(session.admin());
        assertTrue(session.entete().startsWith("Bearer "));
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