package fr.miage.skull.controlleur;


import fr.miage.skull.*;
import fr.miage.skull.exception.GlobalExceptionHandler;
import fr.miage.skull.service.LadderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class LadderTest {

    private static final String BASE = "/api/v1";

    @Mock
    private LadderService ladderService;

    @InjectMocks
    private Ladder ladderController;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(ladderController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private JoueurStatsDTO stats(long id, int victoires, int parties) {
        return new JoueurStatsDTO(id, victoires, parties);
    }

    private String jsonFinPartie(long idSalon, long gameServiceId, List<String> participantsJson) {
        return String.format(
                "{\"idSalon\": %d, \"gameServiceId\": %d, \"participants\": [%s]}",
                idSalon, gameServiceId, String.join(",", participantsJson));
    }

    private String participant(long id, int score, int tuiles, boolean vainqueur) {
        return String.format(
                "{\"idJoueur\": %d, \"score\": %d, \"tuilesRestantes\": %d, \"vainqueur\": %b}",
                id, score, tuiles, vainqueur);
    }


    @Test
    void getLeaderboardRetourne200EtLaListeTriee() throws Exception {
        when(ladderService.getLeaderboard()).thenReturn(List.of(
                stats(1L, 10, 20),
                stats(2L, 5, 15)));

        mockMvc.perform(get(BASE + "/ladder"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].idJoueur").value(1))
                .andExpect(jsonPath("$[0].nbVictoires").value(10))
                .andExpect(jsonPath("$[1].idJoueur").value(2))
                .andExpect(jsonPath("$[0].email").doesNotExist());
    }

    @Test
    void getLeaderboardRetourne200EtListeVideSiAucunJoueur() throws Exception {
        when(ladderService.getLeaderboard()).thenReturn(List.of());

        mockMvc.perform(get(BASE + "/ladder"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void getPlayerHistoryRetourne200EtLHistorique() throws Exception {
        HistoriqueDTO h = new HistoriqueDTO(42L, LocalDateTime.now(), 100, 2, true);
        when(ladderService.getHistoriqueByJoueur(1L)).thenReturn(Optional.of(List.of(h)));

        mockMvc.perform(get(BASE + "/historique/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].idPartie").value(42))
                .andExpect(jsonPath("$[0].vainqueur").value(true));
    }

    @Test
    void getPlayerHistoryRetourne200EtListeVideSiJoueurSansPartie() throws Exception {
        when(ladderService.getHistoriqueByJoueur(1L)).thenReturn(Optional.of(List.of()));

        mockMvc.perform(get(BASE + "/historique/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void getPlayerHistoryRetourne404SiJoueurInconnu() throws Exception {
        when(ladderService.getHistoriqueByJoueur(99L)).thenReturn(Optional.empty());

        mockMvc.perform(get(BASE + "/historique/99"))
                .andExpect(status().isNotFound())
                .andExpect(content().string(containsString("99")));
    }

    @Test
    void getPlayerHistoryRetourne400SiIdNonNumerique() throws Exception {
        mockMvc.perform(get(BASE + "/historique/abc"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(ladderService);
    }



    @Test
    void getGameHistoryRetourne200EtLeDetail() throws Exception {
        PartieDetailDTO detail = new PartieDetailDTO(
                42L, LocalDateTime.now(),
                List.of(new ParticipantDTO(1L, 100, 2, true)));
        when(ladderService.getHistoriqueByPartie(42L)).thenReturn(Optional.of(detail));

        mockMvc.perform(get(BASE + "/historique/games/42"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idPartie").value(42))
                .andExpect(jsonPath("$.participants", hasSize(1)))
                .andExpect(jsonPath("$.participants[0].vainqueur").value(true));
    }

    @Test
    void getGameHistoryRetourne404SiPartieInconnue() throws Exception {
        when(ladderService.getHistoriqueByPartie(99L)).thenReturn(Optional.empty());

        mockMvc.perform(get(BASE + "/historique/games/99"))
                .andExpect(status().isNotFound())
                .andExpect(content().string(containsString("99")));
    }

    @Test
    void getGameHistoryRetourne400SiIdNonNumerique() throws Exception {
        mockMvc.perform(get(BASE + "/historique/games/abc"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(ladderService);
    }

    @Test
    void enregistrerFinPartieRetourne201EtLeDetail() throws Exception {
        PartieDetailDTO detail = new PartieDetailDTO(
                42L, LocalDateTime.now(),
                List.of(new ParticipantDTO(1L, 100, 2, true)));
        when(ladderService.enregistrerFinPartie(any(FinPartieDTO.class))).thenReturn(detail);

        mockMvc.perform(post(BASE + "/historique/games")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonFinPartie(1L, 100L, List.of(
                                participant(1, 100, 2, true),
                                participant(2, 50, 0, false)))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idPartie").value(42));
    }

    @Test
    void enregistrerFinPartieRetourne400SiUnJoueurEstEnDouble() throws Exception {
        when(ladderService.enregistrerFinPartie(any(FinPartieDTO.class)))
                .thenThrow(new IllegalArgumentException("Un joueur apparaît plusieurs fois"));

        mockMvc.perform(post(BASE + "/historique/games")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonFinPartie(1L, 100L, List.of(
                                participant(1, 100, 2, true),
                                participant(1, 50, 0, false)))))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("plusieurs fois")));
    }

    @Test
    void enregistrerFinPartieRetourne400SiVainqueurAElimine() throws Exception {
        when(ladderService.enregistrerFinPartie(any(FinPartieDTO.class)))
                .thenThrow(new IllegalArgumentException("Un joueur éliminé ne peut pas être vainqueur : 1"));

        mockMvc.perform(post(BASE + "/historique/games")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonFinPartie(1L, 100L, List.of(
                                participant(1, 100, 0, true),
                                participant(2, 50, 0, false)))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void enregistrerFinPartieRetourne409SiPartieDejaEnregistree() throws Exception {
        when(ladderService.enregistrerFinPartie(any(FinPartieDTO.class)))
                .thenThrow(new IllegalStateException("La partie 100 a déjà été enregistrée."));

        mockMvc.perform(post(BASE + "/historique/games")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonFinPartie(1L, 100L, List.of(
                                participant(1, 100, 2, true)))))
                .andExpect(status().isConflict())
                .andExpect(content().string(containsString("déjà été enregistrée")));
    }

    @Test
    void enregistrerFinPartieRetourne400SiCorpsAbsent() throws Exception {
        mockMvc.perform(post(BASE + "/historique/games")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(ladderService);
    }

    @Test
    void enregistrerFinPartieRetourne400SiJsonInvalide() throws Exception {
        mockMvc.perform(post(BASE + "/historique/games")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ pas du json"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(ladderService);
    }

    @Test
    void enregistrerFinPartieRetourne415SiContentTypeNonJson() throws Exception {
        mockMvc.perform(post(BASE + "/historique/games")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content(jsonFinPartie(1L, 100L, List.of(participant(1, 100, 2, true)))))
                .andExpect(status().isUnsupportedMediaType());
        verifyNoInteractions(ladderService);
    }
    @Test
    void enregistrerFinPartieRetourne400SiParticipantsVides() throws Exception {
        mockMvc.perform(post(BASE + "/historique/games")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"gameServiceId\":100,\"idSalon\":1,\"participants\":[]}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(ladderService);
    }

    @Test
    void enregistrerFinPartieRetourne409SiViolationDeContrainte() throws Exception {
        when(ladderService.enregistrerFinPartie(any(FinPartieDTO.class)))
                .thenThrow(new DataIntegrityViolationException("unique"));

        mockMvc.perform(post(BASE + "/historique/games")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonFinPartie(1L, 100L, List.of(participant(1, 100, 2, true)))))
                .andExpect(status().isConflict());
    }

    @Test
    void enregistrerFinPartieRetourne400SiIdSalonManquant() throws Exception {
        mockMvc.perform(post(BASE + "/historique/games")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"gameServiceId\":100,\"participants\":[" + participant(1, 100, 2, true) + "]}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(ladderService);
    }

    @Test
    void enregistrerFinPartieRetourne400SiTuilesRestantesHorsLimites() throws Exception {
        mockMvc.perform(post(BASE + "/historique/games")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonFinPartie(1L, 100L, List.of(participant(1, 100, 5, true)))))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(ladderService);
    }

    @Test
    void enregistrerFinPartieRetourne400SiScoreNegatif() throws Exception {
        mockMvc.perform(post(BASE + "/historique/games")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonFinPartie(1L, 100L, List.of(participant(1, -1, 2, true)))))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(ladderService);
    }
}