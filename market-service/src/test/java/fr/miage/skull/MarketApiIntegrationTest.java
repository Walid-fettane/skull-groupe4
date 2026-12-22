package fr.miage.skull;

import com.jayway.jsonpath.JsonPath;
import fr.miage.skull.security.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertEquals;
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

    private ResultActions acheter(String jeton, String corps) throws Exception {
        return mockMvc.perform(post("/api/v1/achats").header("Authorization", jeton)
                .contentType(MediaType.APPLICATION_JSON).content(corps));
    }

    private ResultActions valider(String jeton, Number idAchat, int reponse) throws Exception {
        return mockMvc.perform(post("/api/v1/achats/" + idAchat + "/validations").header("Authorization", jeton)
                .contentType(MediaType.APPLICATION_JSON).content("{\"reponse\": " + reponse + "}"));
    }

    @Test
    void catalogueContientLesQuatreApparences() throws Exception {
        mockMvc.perform(get("/api/v1/apparences").header("Authorization", jeton(1L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(4)));
    }

    @Test
    void catalogueFiltreParStatut() throws Exception {
        mockMvc.perform(get("/api/v1/apparences?statut=VERROUILLEE").header("Authorization", jeton(1L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].statut", everyItem(is("VERROUILLEE"))));
    }

    @Test
    void apparenceInconnueIntrouvable() throws Exception {
        mockMvc.perform(get("/api/v1/apparences/9999").header("Authorization", jeton(1L)))
                .andExpect(status().isNotFound());
    }

    @Test
    void acheterUneApparenceDejaDisponibleRefuse() throws Exception {
        String jeton = jeton(1L);
        String catalogue = mockMvc.perform(get("/api/v1/apparences?statut=DISPONIBLE").header("Authorization", jeton))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        Number idApparence = JsonPath.read(catalogue, "$[0].idApparence");

        acheter(jeton, "{\"idApparence\": " + idApparence + "}").andExpect(status().isConflict());
    }

    @Test
    void validerLAchatDUnAutreJoueurRefuse() throws Exception {
        Number idAchat = JsonPath.read(commencerAchat(jeton(1L)), "$.idAchat");

        valider(jeton(2L), idAchat, 10).andExpect(status().isForbidden());
    }

    @Test
    void validerDeuxFoisLeMemeAchatRefuse() throws Exception {
        String jeton = jeton(1L);
        Number idAchat = JsonPath.read(commencerAchat(jeton), "$.idAchat");

        valider(jeton, idAchat, -1).andExpect(status().is(422));
        valider(jeton, idAchat, -1).andExpect(status().isConflict());
    }

    @Test
    void validerUnAchatInconnuIntrouvable() throws Exception {
        valider(jeton(1L), 9999, 10).andExpect(status().isNotFound());
    }

    @Test
    void acheterSansIdApparenceRefuse() throws Exception {
        acheter(jeton(1L), "{}").andExpect(status().isBadRequest());
    }

    @Test
    void imagesAccessiblesSansJeton() throws Exception {
        mockMvc.perform(get("/images/crane-viking.png"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG));
    }

    @Test
    void leResultatDuCalculNEstJamaisEnvoye() throws Exception {
        String achat = commencerAchat(jeton(1L));

        Map<String, Object> champs = JsonPath.read(achat, "$");
        assertEquals(Set.of("idAchat", "idApparence", "operation", "statut"), champs.keySet());
    }
}
