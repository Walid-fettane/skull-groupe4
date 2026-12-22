package fr.miage.skull;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.startsWith;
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

    private int inscrireEtLireId(String email) throws Exception {
        Integer idJoueur = JsonPath.read(inscrire(email), "$.idJoueur");
        return idJoueur;
    }

    private ResultActions signaler(String jeton, int idJoueurSignale) throws Exception {
        return mockMvc.perform(post("/api/v1/signalements").header("Authorization", jeton)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"idJoueurSignale\":" + idJoueurSignale + ",\"idPartie\":10,\"raison\":\"triche\"}"));
    }

    private ResultActions changerStatut(String jeton, int idJoueur, String statut) throws Exception {
        return mockMvc.perform(patch("/api/v1/admin/joueurs/" + idJoueur).header("Authorization", jeton)
                .contentType(MediaType.APPLICATION_JSON).content("{\"statut\":\"" + statut + "\"}"));
    }

    @Test
    void loginRenvoieUnJetonBearer() throws Exception {
        inscrire("emma@test.fr");
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON).content(json("emma@test.fr", "secret123")))
                .andExpect(status().isOk())
                .andExpect(content().string(startsWith("Bearer ")));
    }

    @Test
    void inscriptionAvecEmailInvalideRefusee() throws Exception {
        mockMvc.perform(post("/api/v1/joueurs")
                        .contentType(MediaType.APPLICATION_JSON).content(json("pas-un-email", "secret123")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void inscriptionSansMotDePasseRefusee() throws Exception {
        mockMvc.perform(post("/api/v1/joueurs")
                        .contentType(MediaType.APPLICATION_JSON).content(json("vide@test.fr", "")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void leMotDePasseNEstJamaisRenvoye() throws Exception {
        mockMvc.perform(post("/api/v1/joueurs")
                        .contentType(MediaType.APPLICATION_JSON).content(json("fanny@test.fr", "secret123")))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.email").value("fanny@test.fr"))
                .andExpect(jsonPath("$.motDePasse").doesNotExist());
    }

    @Test
    void joueurVoitSonPropreProfil() throws Exception {
        int idJoueur = inscrireEtLireId("gael@test.fr");
        mockMvc.perform(get("/api/v1/joueurs/" + idJoueur)
                        .header("Authorization", login("gael@test.fr", "secret123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("gael@test.fr"));
    }

    @Test
    void joueurNeVoitPasLeProfilDUnAutre() throws Exception {
        int idAutre = inscrireEtLireId("hugo@test.fr");
        inscrire("ines@test.fr");
        mockMvc.perform(get("/api/v1/joueurs/" + idAutre)
                        .header("Authorization", login("ines@test.fr", "secret123")))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminVoitNImporteQuelProfil() throws Exception {
        int idJoueur = inscrireEtLireId("jade@test.fr");
        mockMvc.perform(get("/api/v1/joueurs/" + idJoueur)
                        .header("Authorization", login("admin@skull.fr", "admin123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("jade@test.fr"));
    }

    @Test
    void profilInconnuIntrouvable() throws Exception {
        mockMvc.perform(get("/api/v1/joueurs/9999")
                        .header("Authorization", login("admin@skull.fr", "admin123")))
                .andExpect(status().isNotFound());
    }

    @Test
    void signalementCreePuisDoublonRefuse() throws Exception {
        int idSignale = inscrireEtLireId("karl@test.fr");
        inscrire("lina@test.fr");
        String jeton = login("lina@test.fr", "secret123");

        signaler(jeton, idSignale)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.statut").value("EN_ATTENTE"));
        signaler(jeton, idSignale).andExpect(status().isConflict());
    }

    @Test
    void impossibleDeSeSignalerSoiMemeParLApi() throws Exception {
        int idJoueur = inscrireEtLireId("marc@test.fr");
        signaler(login("marc@test.fr", "secret123"), idJoueur).andExpect(status().is(422));
    }

    @Test
    void joueurReactivePeutSeReconnecter() throws Exception {
        int idJoueur = inscrireEtLireId("nora@test.fr");
        String jetonAdmin = login("admin@skull.fr", "admin123");

        changerStatut(jetonAdmin, idJoueur, "BANNI").andExpect(status().isOk());
        changerStatut(jetonAdmin, idJoueur, "ACTIF")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("ACTIF"));

        login("nora@test.fr", "secret123");
    }

    @Test
    void jetonFalsifieRefuse() throws Exception {
        int idJoueur = inscrireEtLireId("oscar@test.fr");
        String jeton = login("oscar@test.fr", "secret123");
        String falsifie = jeton.substring(0, jeton.lastIndexOf('.') + 1) + "signaturefausse";

        mockMvc.perform(get("/api/v1/joueurs/" + idJoueur).header("Authorization", falsifie))
                .andExpect(status().isUnauthorized());
    }
}
