package fr.miage.skull.controlleur;

import fr.miage.skull.SalonDTO;
import fr.miage.skull.exception.ConfigurationPartieInvalideException;
import fr.miage.skull.exception.GlobalExceptionHandler;
import fr.miage.skull.exception.SalonNotFoundException;
import fr.miage.skull.security.JoueurAuthentifie;
import fr.miage.skull.service.SalonService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import java.util.List;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class SalonControllerTest {

    private static final String BASE = "/api/v1/salons";
    private static final String EN_ATTENTE = "EN_ATTENTE";
    private static final String PLEIN = "PLEIN";

    @Mock
    private SalonService salonService;

    @InjectMocks
    private SalonController salonController;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(salonController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
                .build();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    /** Simule un joueur authentifié par JWT (le filtre place l'idJoueur comme principal). */
    private static RequestPostProcessor joueur(long idJoueur) {
        return requete -> {
            SecurityContextHolder.getContext().setAuthentication(
                    new UsernamePasswordAuthenticationToken(
                            new JoueurAuthentifie(idJoueur, "joueur" + idJoueur + "@test.fr"), null, List.of()));
            return requete;
        };
    }

    private SalonDTO unSalon(Long id, int nbMax, int nbAi, String statut) {
        return new SalonDTO(id, 1L, nbMax, nbAi, statut);
    }

    /** Corps JSON d'une demande de création (ajoute ici les champs obligatoires de ton SalonDTO). */
    private String json(long idCreateur, int nbMax, int nbAi) {
        return String.format(
                "{\"idCreateur\": %d, \"nbMaxJoueur\": %d, \"nbAi\": %d, \"status\": \"EN_ATTENTE\"}",
                idCreateur, nbMax, nbAi);
    }

    @Test
    void getAllSalonsRetourne200EtLaListeDesSalons() throws Exception {
        when(salonService.getAllSalons()).thenReturn(List.of(
                unSalon(1L, 4, 0, EN_ATTENTE),
                unSalon(2L, 5, 1, EN_ATTENTE)));

        mockMvc.perform(get(BASE))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].idSalon").value(1))
                .andExpect(jsonPath("$[1].nbMaxJoueur").value(5))
                .andExpect(jsonPath("$[1].nbAi").value(1));
    }

    @Test
    void getAllSalonsRetourne200EtUneListeVideSiAucunSalon() throws Exception {
        when(salonService.getAllSalons()).thenReturn(List.of());

        mockMvc.perform(get(BASE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void getSalonByIdRetourne200EtLeSalon() throws Exception {
        when(salonService.getSalonById(5L)).thenReturn(unSalon(5L, 4, 1, EN_ATTENTE));

        mockMvc.perform(get(BASE + "/5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idSalon").value(5))
                .andExpect(jsonPath("$.idCreateur").value(1))
                .andExpect(jsonPath("$.nbMaxJoueur").value(4))
                .andExpect(jsonPath("$.status").value(EN_ATTENTE));
    }

    @Test
    void getSalonByIdRetourne400SiLIdNEstPasNumerique() throws Exception {
        mockMvc.perform(get(BASE + "/abc"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(salonService);
    }

    @Test
    void getSalonByIdRetourne404SiLeSalonEstInconnu() throws Exception {
        when(salonService.getSalonById(99L)).thenThrow(new SalonNotFoundException(99L));

        mockMvc.perform(get(BASE + "/99"))
                .andExpect(status().isNotFound());
    }


    @Test
    void createSalonRetourne201EtLeSalonCree() throws Exception {
        when(salonService.createSalon(any(SalonDTO.class))).thenReturn(unSalon(7L, 4, 1, EN_ATTENTE));

        mockMvc.perform(post(BASE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(1, 4, 1)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idSalon").value(7))
                .andExpect(jsonPath("$.status").value(EN_ATTENTE));
    }

    @Test
    void createSalonTransmetLaDemandeAuService() throws Exception {
        when(salonService.createSalon(any(SalonDTO.class))).thenReturn(unSalon(7L, 4, 1, EN_ATTENTE));

        mockMvc.perform(post(BASE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(1, 4, 1)))
                .andExpect(status().isCreated());

        ArgumentCaptor<SalonDTO> captor = ArgumentCaptor.forClass(SalonDTO.class);
        verify(salonService).createSalon(captor.capture());
        assertThat(captor.getValue().getIdCreateur()).isEqualTo(1L);
        assertThat(captor.getValue().getNbMaxJoueur()).isEqualTo(4);
        assertThat(captor.getValue().getNbAi()).isEqualTo(1);
    }

    @Test
    void createSalonRetourneLIdDeLaPartieSiLeSalonEstDirectementPlein() throws Exception {
        SalonDTO plein = unSalon(8L, 3, 2, PLEIN);
        plein.setIdGame(42L);
        when(salonService.createSalon(any(SalonDTO.class))).thenReturn(plein);

        mockMvc.perform(post(BASE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(1, 3, 2)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value(PLEIN))
                .andExpect(jsonPath("$.idGame").value(42));
    }

    @ParameterizedTest
    @ValueSource(ints = {3, 6})
    void createSalonAccepteLesLimitesDeCapacite(int nbMax) throws Exception {
        when(salonService.createSalon(any(SalonDTO.class))).thenReturn(unSalon(7L, nbMax, 0, EN_ATTENTE));

        mockMvc.perform(post(BASE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(1, nbMax, 0)))
                .andExpect(status().isCreated());
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 0, 2, 7, 100})
    void createSalonRetourne400SiLaCapaciteEstHorsLimites(int nbMax) throws Exception {
        mockMvc.perform(post(BASE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(1, nbMax, 0)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(salonService);
    }

    @Test
    void createSalonRetourne400SiLeCorpsEstAbsent() throws Exception {
        mockMvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(salonService);
    }

    @Test
    void createSalonRetourne400SiLeJsonEstInvalide() throws Exception {
        mockMvc.perform(post(BASE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ pas du json"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(salonService);
    }

    @Test
    void createSalonRetourne415SiLeContentTypeNEstPasDuJson() throws Exception {
        mockMvc.perform(post(BASE)
                        .contentType(MediaType.TEXT_PLAIN)
                        .content(json(1, 4, 1)))
                .andExpect(status().isUnsupportedMediaType());

        verifyNoInteractions(salonService);
    }

    @Test
    void createSalonRetourne400SiTropDIA() throws Exception {
        when(salonService.createSalon(any(SalonDTO.class)))
                .thenThrow(new IllegalArgumentException("Trop d'IA pour la capacité du salon"));

        mockMvc.perform(post(BASE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(1, 3, 3)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createSalonRetourne400SiLaConfigurationDeLaPartieEstInvalide() throws Exception {
        when(salonService.createSalon(any(SalonDTO.class)))
                .thenThrow(new ConfigurationPartieInvalideException());

        mockMvc.perform(post(BASE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(1, 3, 2)))
                .andExpect(status().isBadRequest());
    }


    @Test
    void joindreSalonRetourne200EtLeSalonMisAJour() throws Exception {
        when(salonService.joindreSalon(5L, 2L)).thenReturn(unSalon(5L, 4, 0, EN_ATTENTE));

        mockMvc.perform(put(BASE + "/5/players/me").with(joueur(2L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idSalon").value(5))
                .andExpect(jsonPath("$.status").value(EN_ATTENTE));

        verify(salonService).joindreSalon(5L, 2L);
    }

    @Test
    void joindreSalonRetourneLIdDeLaPartieQuandLeSalonDevientPlein() throws Exception {
        SalonDTO plein = unSalon(5L, 3, 0, PLEIN);
        plein.setIdGame(42L);
        when(salonService.joindreSalon(5L, 3L)).thenReturn(plein);

        mockMvc.perform(put(BASE + "/5/players/me").with(joueur(3L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(PLEIN))
                .andExpect(jsonPath("$.idGame").value(42));
    }



    @Test
    void joindreSalonRetourne400SiLIdDuSalonNEstPasNumerique() throws Exception {
        mockMvc.perform(put(BASE + "/abc/players/me").with(joueur(2L)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(salonService);
    }

    @Test
    void joindreSalonRetourne404SiLeSalonEstInconnu() throws Exception {
        when(salonService.joindreSalon(99L, 2L)).thenThrow(new SalonNotFoundException(99L));

        mockMvc.perform(put(BASE + "/99/players/me").with(joueur(2L)))
                .andExpect(status().isNotFound());
    }

    @Test
    void joindreSalonRetourne409SiLeSalonEstPlein() throws Exception {
        when(salonService.joindreSalon(5L, 2L))
                .thenThrow(new IllegalStateException("Ce salon est plein, essayez un autre"));

        mockMvc.perform(put(BASE + "/5/players/me").with(joueur(2L)))
                .andExpect(status().isConflict());
    }

    @Test
    void joindreSalonRetourne409SiLeJoueurEstDejaPresent() throws Exception {
        when(salonService.joindreSalon(5L, 2L))
                .thenThrow(new IllegalStateException("Joueur est deja present dans le salon"));

        mockMvc.perform(put(BASE + "/5/players/me").with(joueur(2L)))
                .andExpect(status().isConflict());
    }


    @Test
    void quitterSalonRetourne200EtUnMessageSiLeJoueurEstRemplaceParUneIA() throws Exception {
        when(salonService.quitterSalon(5L, 2L)).thenReturn(true);

        mockMvc.perform(delete(BASE + "/5/players/me").with(joueur(2L)))
                .andExpect(status().isOk())
                // on évite de comparer le « é » pour ne pas dépendre de l'encodage de la réponse
                .andExpect(content().string(containsString("IA")));

        verify(salonService).quitterSalon(5L, 2L);
    }

    @Test
    void quitterSalonRetourne204SansContenuSiLeSalonEstEnAttente() throws Exception {
        when(salonService.quitterSalon(5L, 2L)).thenReturn(false);

        mockMvc.perform(delete(BASE + "/5/players/me").with(joueur(2L)))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));
    }



    @Test
    void quitterSalonRetourne404SiLeSalonEstInconnu() throws Exception {
        when(salonService.quitterSalon(99L, 2L)).thenThrow(new SalonNotFoundException(99L));

        mockMvc.perform(delete(BASE + "/99/players/me").with(joueur(2L)))
                .andExpect(status().isNotFound());
    }

    @Test
    void quitterSalonRetourne400SiLeJoueurNEstPasDansLeSalon() throws Exception {
        when(salonService.quitterSalon(5L, 77L))
                .thenThrow(new IllegalArgumentException("Ce joueur n'est pas present dans le salon"));

        mockMvc.perform(delete(BASE + "/5/players/me").with(joueur(77L)))
                .andExpect(status().isBadRequest());
    }

}