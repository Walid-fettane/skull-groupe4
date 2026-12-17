package fr.miage.skull;

import com.jayway.jsonpath.JsonPath;
import fr.miage.skull.security.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Tests d'intégration : Spring + base SQLite de test + requêtes simulées (MockMvc)
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:sqlite:target/market-test.db",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class MarketApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService; // même clé que le PlayerService

    // Fabrique le jeton qu'aurait renvoyé le login du PlayerService
    private String jeton(long idJoueur) {
        return "Bearer " + jwtService.generateToken("joueur" + idJoueur + "@test.fr", idJoueur, List.of("ROLE_JOUEUR"));
    }

    // Lit "7 x 8" ou "7 + 8" et calcule le résultat
    private int resoudre(String operation) {
        String[] morceaux = operation.split(" ");
        int a = Integer.parseInt(morceaux[0]);
        int b = Integer.parseInt(morceaux[2]);
        return morceaux[1].equals("x") ? a * b : a + b;
    }

    // Commence l'achat de la première apparence verrouillée
    private String commencerAchat(String jeton) throws Exception {
        String catalogue = mockMvc.perform(get("/api/v1/apparences?statut=VERROUILLEE").header("Authorization", jeton))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        Number idApparence = JsonPath.read(catalogue, "$[0].idApparence");

        return mockMvc.perform(post("/api/v1/achats").header("Authorization", jeton)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idApparence\": " + idApparence + "}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.statut").value("EN_ATTENTE"))
                .andReturn().getResponse().getContentAsString();
    }

    @Test
    void catalogueSansJetonRefuse() throws Exception {
        mockMvc.perform(get("/api/v1/apparences"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void bonneReponseDebloqueLApparence() throws Exception {
        String jeton = jeton(1L);
        String achat = commencerAchat(jeton);
        Number idAchat = JsonPath.read(achat, "$.idAchat");
        Number idApparence = JsonPath.read(achat, "$.idApparence");
        String operation = JsonPath.read(achat, "$.operation");

        mockMvc.perform(post("/api/v1/achats/" + idAchat + "/validations").header("Authorization", jeton)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reponse\": " + resoudre(operation) + "}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.statut").value("VALIDE"));

        // Disponible pour tous : un autre joueur la voit débloquée
        mockMvc.perform(get("/api/v1/apparences/" + idApparence).header("Authorization", jeton(2L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("DISPONIBLE"));
    }

    @Test
    void mauvaiseReponseRefusee() throws Exception {
        String jeton = jeton(1L);
        String achat = commencerAchat(jeton);
        Number idAchat = JsonPath.read(achat, "$.idAchat");
        String operation = JsonPath.read(achat, "$.operation");

        mockMvc.perform(post("/api/v1/achats/" + idAchat + "/validations").header("Authorization", jeton)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reponse\": " + (resoudre(operation) + 1) + "}"))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.statut").value("ECHOUE"));
    }
}
