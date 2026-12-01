package fr.miage.skull.controlleur;

import fr.miage.skull.CoupDTO;
import fr.miage.skull.CoupType;
import fr.miage.skull.DisqueType;
import fr.miage.skull.GameStateDTO;
import fr.miage.skull.GameStatus;
import fr.miage.skull.MesDisquesDTO;
import fr.miage.skull.Phase;
import fr.miage.skull.exception.ConfigurationPartieInvalideException;
import fr.miage.skull.exception.CoupNonAutoriseException;
import fr.miage.skull.exception.DebutDeLaPartieImpossibleException;
import fr.miage.skull.exception.DisqueIndisponibleException;
import fr.miage.skull.exception.EnchereInvalideException;
import fr.miage.skull.exception.GameExceptionHandler;
import fr.miage.skull.exception.GameNotFoundException;
import fr.miage.skull.exception.GlobalExceptionHandler;
import fr.miage.skull.exception.JoueurDejaDansPartieException;
import fr.miage.skull.exception.JoueurElimineException;
import fr.miage.skull.exception.JoueurNonDansPartieException;
import fr.miage.skull.exception.PartieDejaCommenceeException;
import fr.miage.skull.exception.PartiePleineException;
import fr.miage.skull.exception.PasLeTourDuJoueurException;
import fr.miage.skull.exception.RevelationInvalideException;
import fr.miage.skull.security.JoueurAuthentifie;
import fr.miage.skull.service.GameEngineService;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class GameServiceControllerTest {

    private static final String BASE = "/api/v1/games";
    private static final int ALICE = 1;
    private static final long GAME_ID = 5L;
    private static final RequestPostProcessor ALICE_CONNECTEE = requete -> {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                new JoueurAuthentifie((long) ALICE, "alice@test.fr"), null, List.of()));
        return requete;
    };
    private static final GameStateDTO ETAT = new GameStateDTO(GAME_ID, GameStatus.EN_COURS, Phase.PLACEMENT,
            3L, ALICE, 0, new MesDisquesDTO(4, true), null, List.of(), null);
    private static final CoupDTO PLACER_FLEUR = new CoupDTO(CoupType.PLACER_DISQUE, DisqueType.FLEUR, 1, 1, 1);

    private final JsonMapper jsonMapper = new JsonMapper();
    private final GameEngineService gameEngineService = mock(GameEngineService.class);
    private final MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new GameServiceController(gameEngineService))
            .setControllerAdvice(new GameExceptionHandler(), new GlobalExceptionHandler())
            .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
            .build();

    @Test
    void createGameRetourne201EtLEtatDeLaPartie() throws Exception {
        when(gameEngineService.creerPartie(ALICE, "alice", 3L, 4, 1)).thenReturn(ETAT);

        mockMvc.perform(post(BASE).with(ALICE_CONNECTEE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"alice\", \"skinId\": 3, \"nbJoueursMax\": 4, \"nbIA\": 1}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.gameId").value(GAME_ID))
                .andExpect(jsonPath("$.status").value("EN_COURS"))
                .andExpect(jsonPath("$.idJoueurCourant").value(ALICE));
    }

    @Test
    void createGameUtiliseLIdDuJoueurDuJeton() throws Exception {
        when(gameEngineService.creerPartie(anyInt(), anyString(), anyLong(), anyInt(), anyInt())).thenReturn(ETAT);

        mockMvc.perform(post(BASE).with(ALICE_CONNECTEE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"alice\", \"skinId\": 3, \"nbJoueursMax\": 4, \"nbIA\": 1}"))
                .andExpect(status().isCreated());

        verify(gameEngineService).creerPartie(ALICE, "alice", 3L, 4, 1);
    }

    @Test
    void createGameRetourne400SiLeUsernameEstVide() throws Exception {
        mockMvc.perform(post(BASE).with(ALICE_CONNECTEE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"\", \"skinId\": 3, \"nbJoueursMax\": 4, \"nbIA\": 1}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(gameEngineService);
    }

    @Test
    void createGameRetourne400SiMoinsDeTroisJoueurs() throws Exception {
        mockMvc.perform(post(BASE).with(ALICE_CONNECTEE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"alice\", \"skinId\": 3, \"nbJoueursMax\": 2, \"nbIA\": 1}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(gameEngineService);
    }

    @Test
    void createGameRetourne400SiPlusDeSixJoueurs() throws Exception {
        mockMvc.perform(post(BASE).with(ALICE_CONNECTEE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"alice\", \"skinId\": 3, \"nbJoueursMax\": 7, \"nbIA\": 1}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(gameEngineService);
    }

    @Test
    void createGameRetourne400SiLeNombreDIAEstNegatif() throws Exception {
        mockMvc.perform(post(BASE).with(ALICE_CONNECTEE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"alice\", \"skinId\": 3, \"nbJoueursMax\": 4, \"nbIA\": -1}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(gameEngineService);
    }

    @Test
    void createGameRetourne400SiPlusDeCinqIA() throws Exception {
        mockMvc.perform(post(BASE).with(ALICE_CONNECTEE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"alice\", \"skinId\": 3, \"nbJoueursMax\": 6, \"nbIA\": 6}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(gameEngineService);
    }

    @Test
    void createGameRetourne400SiLeCorpsEstAbsent() throws Exception {
        mockMvc.perform(post(BASE).with(ALICE_CONNECTEE).contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(gameEngineService);
    }

    @Test
    void createGameRetourne400SiLaConfigurationEstInvalide() throws Exception {
        when(gameEngineService.creerPartie(ALICE, "alice", 3L, 4, 4)).thenThrow(new ConfigurationPartieInvalideException());

        mockMvc.perform(post(BASE).with(ALICE_CONNECTEE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"alice\", \"skinId\": 3, \"nbJoueursMax\": 4, \"nbIA\": 4}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createGameRetourne400SiLaPartieNePeutPasDebuter() throws Exception {
        when(gameEngineService.creerPartie(ALICE, "alice", 3L, 3, 2)).thenThrow(new DebutDeLaPartieImpossibleException());

        mockMvc.perform(post(BASE).with(ALICE_CONNECTEE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"alice\", \"skinId\": 3, \"nbJoueursMax\": 3, \"nbIA\": 2}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void joinGameRetourne200EtLEtatDeLaPartie() throws Exception {
        when(gameEngineService.rejoindrePartie(GAME_ID, ALICE, "alice", 3L)).thenReturn(ETAT);

        mockMvc.perform(post(BASE + "/5/joindre").with(ALICE_CONNECTEE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"alice\", \"skinId\": 3}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.gameId").value(GAME_ID));

        verify(gameEngineService).rejoindrePartie(GAME_ID, ALICE, "alice", 3L);
    }

    @Test
    void joinGameRetourne400SiLeUsernameEstVide() throws Exception {
        mockMvc.perform(post(BASE + "/5/joindre").with(ALICE_CONNECTEE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \" \", \"skinId\": 3}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(gameEngineService);
    }

    @Test
    void joinGameRetourne400SiLIdDeLaPartieNEstPasNumerique() throws Exception {
        mockMvc.perform(post(BASE + "/abc/joindre").with(ALICE_CONNECTEE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"alice\", \"skinId\": 3}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(gameEngineService);
    }

    @Test
    void joinGameRetourne400SiLaPartieEstInconnue() throws Exception {
        when(gameEngineService.rejoindrePartie(GAME_ID, ALICE, "alice", 3L)).thenThrow(new GameNotFoundException());

        mockMvc.perform(post(BASE + "/5/joindre").with(ALICE_CONNECTEE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"alice\", \"skinId\": 3}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void joinGameRetourne409SiLaPartieEstPleine() throws Exception {
        when(gameEngineService.rejoindrePartie(GAME_ID, ALICE, "alice", 3L)).thenThrow(new PartiePleineException());

        mockMvc.perform(post(BASE + "/5/joindre").with(ALICE_CONNECTEE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"alice\", \"skinId\": 3}"))
                .andExpect(status().isConflict());
    }

    @Test
    void joinGameRetourne409SiLaPartieADejaCommence() throws Exception {
        when(gameEngineService.rejoindrePartie(GAME_ID, ALICE, "alice", 3L)).thenThrow(new PartieDejaCommenceeException());

        mockMvc.perform(post(BASE + "/5/joindre").with(ALICE_CONNECTEE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"alice\", \"skinId\": 3}"))
                .andExpect(status().isConflict());
    }

    @Test
    void joinGameRetourne409SiLeJoueurEstDejaDansLaPartie() throws Exception {
        when(gameEngineService.rejoindrePartie(GAME_ID, ALICE, "alice", 3L)).thenThrow(new JoueurDejaDansPartieException());

        mockMvc.perform(post(BASE + "/5/joindre").with(ALICE_CONNECTEE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"alice\", \"skinId\": 3}"))
                .andExpect(status().isConflict());
    }

    @Test
    void getGameStateRetourne200EtLEtatPourLeJoueurDuJeton() throws Exception {
        when(gameEngineService.getEtat(GAME_ID, ALICE)).thenReturn(ETAT);

        mockMvc.perform(get(BASE + "/5").with(ALICE_CONNECTEE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.gameId").value(GAME_ID))
                .andExpect(jsonPath("$.coupNumero").value(3))
                .andExpect(jsonPath("$.mesDisques.nbDisquesEnMain").value(4));
    }

    @Test
    void getGameStateRetourne400SiLaPartieEstInconnue() throws Exception {
        when(gameEngineService.getEtat(GAME_ID, ALICE)).thenThrow(new GameNotFoundException());

        mockMvc.perform(get(BASE + "/5").with(ALICE_CONNECTEE))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getGameStateRetourne403SiLeJoueurNEstPasDansLaPartie() throws Exception {
        when(gameEngineService.getEtat(GAME_ID, ALICE)).thenThrow(new JoueurNonDansPartieException());

        mockMvc.perform(get(BASE + "/5").with(ALICE_CONNECTEE))
                .andExpect(status().isForbidden());
    }

    @Test
    void getGameStateRetourne400SiLIdDeLaPartieNEstPasNumerique() throws Exception {
        mockMvc.perform(get(BASE + "/abc").with(ALICE_CONNECTEE))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(gameEngineService);
    }

    @Test
    void playMoveRetourne200EtTransmetLeCoupAuService() throws Exception {
        when(gameEngineService.jouerCoup(GAME_ID, ALICE, PLACER_FLEUR)).thenReturn(ETAT);

        mockMvc.perform(post(BASE + "/5/moves").with(ALICE_CONNECTEE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(PLACER_FLEUR)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.gameId").value(GAME_ID));

        verify(gameEngineService).jouerCoup(GAME_ID, ALICE, PLACER_FLEUR);
    }

    @Test
    void playMoveRetourne400SiLeTypeDeCoupEstAbsent() throws Exception {
        mockMvc.perform(post(BASE + "/5/moves").with(ALICE_CONNECTEE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(new CoupDTO(null, null, 1, 1, 1))))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(gameEngineService);
    }

    @Test
    void playMoveRetourne400SiLEnchereNEstPasPositive() throws Exception {
        mockMvc.perform(post(BASE + "/5/moves").with(ALICE_CONNECTEE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(new CoupDTO(CoupType.ENCHERIR, null, 1, 0, 1))))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(gameEngineService);
    }

    @Test
    void playMoveRetourne400SiLeTypeDeCoupEstInconnu() throws Exception {
        mockMvc.perform(post(BASE + "/5/moves").with(ALICE_CONNECTEE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"coupType\": \"TRICHER\", \"slotDisque\": 1, \"encherirNb\": 1, \"revelerPlayerId\": 1}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(gameEngineService);
    }

    @Test
    void playMoveRetourne409SiCeNEstPasLeTourDuJoueur() throws Exception {
        when(gameEngineService.jouerCoup(eq(GAME_ID), eq(ALICE), any())).thenThrow(new PasLeTourDuJoueurException());

        mockMvc.perform(post(BASE + "/5/moves").with(ALICE_CONNECTEE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(PLACER_FLEUR)))
                .andExpect(status().isConflict());
    }

    @Test
    void playMoveRetourne422SiLeCoupNEstPasAutorise() throws Exception {
        when(gameEngineService.jouerCoup(eq(GAME_ID), eq(ALICE), any())).thenThrow(new CoupNonAutoriseException());

        mockMvc.perform(post(BASE + "/5/moves").with(ALICE_CONNECTEE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(PLACER_FLEUR)))
                .andExpect(status().is(422));
    }

    @Test
    void playMoveRetourne422SiLEnchereEstInvalide() throws Exception {
        when(gameEngineService.jouerCoup(eq(GAME_ID), eq(ALICE), any())).thenThrow(new EnchereInvalideException());

        mockMvc.perform(post(BASE + "/5/moves").with(ALICE_CONNECTEE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(PLACER_FLEUR)))
                .andExpect(status().is(422));
    }

    @Test
    void playMoveRetourne422SiLeDisqueEstIndisponible() throws Exception {
        when(gameEngineService.jouerCoup(eq(GAME_ID), eq(ALICE), any())).thenThrow(new DisqueIndisponibleException());

        mockMvc.perform(post(BASE + "/5/moves").with(ALICE_CONNECTEE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(PLACER_FLEUR)))
                .andExpect(status().is(422));
    }

    @Test
    void playMoveRetourne422SiLaRevelationEstInvalide() throws Exception {
        when(gameEngineService.jouerCoup(eq(GAME_ID), eq(ALICE), any())).thenThrow(new RevelationInvalideException());

        mockMvc.perform(post(BASE + "/5/moves").with(ALICE_CONNECTEE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(PLACER_FLEUR)))
                .andExpect(status().is(422));
    }

    @Test
    void playMoveRetourne400SiLeJoueurEstElimine() throws Exception {
        when(gameEngineService.jouerCoup(eq(GAME_ID), eq(ALICE), any())).thenThrow(new JoueurElimineException());

        mockMvc.perform(post(BASE + "/5/moves").with(ALICE_CONNECTEE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(PLACER_FLEUR)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void playMoveRetourne400SiLaPartieEstInconnue() throws Exception {
        when(gameEngineService.jouerCoup(eq(GAME_ID), eq(ALICE), any())).thenThrow(new GameNotFoundException());

        mockMvc.perform(post(BASE + "/5/moves").with(ALICE_CONNECTEE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(PLACER_FLEUR)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void signalerRetourne400SiLaRaisonEstVide() throws Exception {
        mockMvc.perform(post(BASE + "/5/signaler").with(ALICE_CONNECTEE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"joueurSignalerId\": 2, \"gameId\": 5, \"raisonSignalement\": \"\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(gameEngineService);
    }

    @Test
    void signalerRetourne400SiLeJoueurSignaleNEstPasValide() throws Exception {
        mockMvc.perform(post(BASE + "/5/signaler").with(ALICE_CONNECTEE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"joueurSignalerId\": 0, \"gameId\": 5, \"raisonSignalement\": \"triche\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(gameEngineService);
    }
}
