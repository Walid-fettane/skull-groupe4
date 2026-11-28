package fr.miage.skull;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:sqlite:target/player-test.db",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class PlayerApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    private String json(String email, String motDePasse) {
        return "{\"email\":\"" + email + "\",\"motDePasse\":\"" + motDePasse + "\"}";
    }

    private String inscrire(String email) throws Exception {
        return mockMvc.perform(post("/api/v1/joueurs")
                        .contentType(MediaType.APPLICATION_JSON).content(json(email, "secret123")))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
    }

    private String login(String email, String motDePasse) throws Exception {
        return mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON).content(json(email, motDePasse)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
    }

    @Test
    void inscriptionPuisEmailDejaUtilise() throws Exception {
        inscrire("alice@test.fr");
        mockMvc.perform(post("/api/v1/joueurs")
                        .contentType(MediaType.APPLICATION_JSON).content(json("alice@test.fr", "secret123")))
                .andExpect(status().isConflict());
    }

    @Test
    void loginAvecMauvaisMotDePasse() throws Exception {
        inscrire("bob@test.fr");
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON).content(json("bob@test.fr", "faux")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void requeteSansJetonRefusee() throws Exception {
        mockMvc.perform(get("/api/v1/joueurs/1"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void joueurSansRoleAdminRefuse() throws Exception {
        inscrire("carl@test.fr");
        String token = login("carl@test.fr", "secret123");
        mockMvc.perform(get("/api/v1/admin/signalements").header("Authorization", token))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminBannitUnJoueurQuiNePeutPlusSeConnecter() throws Exception {
        String reponse = inscrire("dina@test.fr");
        Integer idJoueur = JsonPath.read(reponse, "$.idJoueur");
        String tokenAdmin = login("admin@skull.fr", "admin123");

        mockMvc.perform(patch("/api/v1/admin/joueurs/" + idJoueur)
                        .header("Authorization", tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"statut\":\"BANNI\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("BANNI"));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON).content(json("dina@test.fr", "secret123")))
                .andExpect(status().isForbidden());
    }
}
