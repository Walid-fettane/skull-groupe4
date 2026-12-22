package fr.miage.skull.service;

import fr.miage.skull.GameStateDTO;
import fr.miage.skull.SalonDTO;
import fr.miage.skull.exception.ConfigurationPartieInvalideException;
import fr.miage.skull.exception.GameNotFoundException;
import fr.miage.skull.exception.SalonNotFoundException;
import fr.miage.skull.model.Salon;
import fr.miage.skull.model.repository.SalonRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import java.util.List;
import java.util.Optional;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatExceptionOfType;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class SalonServiceTest {
    private static final String EN_ATTENTE="EN_ATTENTE";
    private static final String PLEIN = "PLEIN";
    private static final Long CREATEUR = 1L;
    private static final Long JOUEUR_2=2L;
    private static final Long JOUEUR_3=3L;
    private static final Long ID_SALON =10L;
    private static final Long ID_GAME=42L;

    @Mock
    private SalonRepository salonRepository;

    @Mock
    private GameEngineService gameEngineService;

    @InjectMocks
    private SalonService salonService;

    private Salon creerSalon(Long idSalon, int nbMax, int nbAi, String statut, Long... autresJoueurs) {
        Salon salon = new Salon(CREATEUR, nbMax, nbAi, statut);
        ReflectionTestUtils.setField(salon, "idSalon", idSalon);
        salon.getJoueurIds().add(CREATEUR);
        for (Long joueur : autresJoueurs) {
            salon.getJoueurIds().add(joueur);
        }
        return salon;
    }

    private SalonDTO uneDemandeDeCreation(int nbMax, int nbAi) {
        return new SalonDTO(null, CREATEUR, nbMax, nbAi, EN_ATTENTE);
    }

    private void simulerSauvegarde() {
        when(salonRepository.save(any(Salon.class))).thenAnswer(invocation -> {
            Salon salon = invocation.getArgument(0);
            ReflectionTestUtils.setField(salon, "idSalon", ID_SALON);
            return salon;
        });
    }

    private void simulerCreationDePartie() throws Exception {
        GameStateDTO etat = mock(GameStateDTO.class);
        when(etat.gameId()).thenReturn(ID_GAME);
        when(gameEngineService.creerPartie(anyInt(), anyString(), eq(0L), anyInt(), anyInt(), any(Long.class)))
                .thenReturn(etat);
    }

    @Test
    void demarrerPartieNeFaitPasRejoindreLesIAS() throws Exception {
        simulerSauvegarde();
        simulerCreationDePartie();

        salonService.createSalon(uneDemandeDeCreation(3, 2));

        verify(gameEngineService).creerPartie(1, "Joueur 1", 0L, 3, 2, ID_SALON);
        verify(gameEngineService, never()).rejoindrePartie(anyLong(), anyInt(), anyString(), anyLong());
    }

    @Test
    void getAllSalonsRetourneLesSalonsEnAttenteConvertisEnDTO() {
        Salon salon1 = creerSalon(1L, 4, 0, EN_ATTENTE);
        Salon salon2 = creerSalon(2L, 5, 1, EN_ATTENTE);
        when(salonRepository.findByStatus(EN_ATTENTE)).thenReturn(List.of(salon1, salon2));

        List<SalonDTO> resultat = salonService.getAllSalons();

        assertThat(resultat).hasSize(2);
        assertThat(resultat.get(0).getIdSalon()).isEqualTo(1L);
        assertThat(resultat.get(1).getIdSalon()).isEqualTo(2L);
        assertThat(resultat.get(1).getNbAi()).isEqualTo(1);
    }

    @Test
    void getAllSalonsNeDemandeQueLesSalonsEnAttente() {
        when(salonRepository.findByStatus(EN_ATTENTE)).thenReturn(List.of());

        salonService.getAllSalons();

        verify(salonRepository).findByStatus(EN_ATTENTE);
        verify(salonRepository, never()).findAll();
    }

    @Test
    void getAllSalonsRetourneUneListeVideSiAucunSalonEnAttente() {
        when(salonRepository.findByStatus(EN_ATTENTE)).thenReturn(List.of());

        assertThat(salonService.getAllSalons()).isEmpty();
    }

    @Test
    void getSalonByIdRetourneLeSalonConvertiEnDTO() {
        Salon salon = creerSalon(ID_SALON, 4, 1, EN_ATTENTE);
        when(salonRepository.findById(ID_SALON)).thenReturn(Optional.of(salon));

        SalonDTO resultat = salonService.getSalonById(ID_SALON);

        assertThat(resultat.getIdSalon()).isEqualTo(ID_SALON);
        assertThat(resultat.getIdCreateur()).isEqualTo(CREATEUR);
        assertThat(resultat.getNbMaxJoueur()).isEqualTo(4);
        assertThat(resultat.getNbAi()).isEqualTo(1);
        assertThat(resultat.getStatus()).isEqualTo(EN_ATTENTE);
    }

    @Test
    void getSalonByIdRetourneAussiLIdDeLaPartieSiElleEstLancee() {
        Salon salon = creerSalon(ID_SALON, 3, 0, PLEIN);
        salon.setIdGame(ID_GAME);
        when(salonRepository.findById(ID_SALON)).thenReturn(Optional.of(salon));

        SalonDTO resultat = salonService.getSalonById(ID_SALON);

        assertThat(resultat.getIdGame()).isEqualTo(ID_GAME);
        assertThat(resultat.getStatus()).isEqualTo(PLEIN);
    }

    @Test
    void getSalonByIdLeveUneExceptionSiLeSalonEstInconnu() {
        when(salonRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatExceptionOfType(SalonNotFoundException.class)
                .isThrownBy(() -> salonService.getSalonById(99L));
    }

    @Test
    void createSalonRefuseSiLeNombreDIAEtLeCreateurDepasseLaCapacite() {
        SalonDTO demande = uneDemandeDeCreation(3, 3);

        assertThatExceptionOfType(IllegalArgumentException.class)
                .isThrownBy(() -> salonService.createSalon(demande))
                .withMessageContaining("Trop d'IA");

        verifyNoInteractions(salonRepository, gameEngineService);
    }

    @Test
    void createSalonCreeUnSalonEnAttenteAvecLeCreateurCommePremierJoueur() throws Exception {
        simulerSauvegarde();

        SalonDTO resultat = salonService.createSalon(uneDemandeDeCreation(4, 1));

        ArgumentCaptor<Salon> captor = ArgumentCaptor.forClass(Salon.class);
        verify(salonRepository).save(captor.capture());
        Salon salonSauvegarde = captor.getValue();
        assertThat(salonSauvegarde.getIdCreateur()).isEqualTo(CREATEUR);
        assertThat(salonSauvegarde.getJoueurIds()).containsExactly(CREATEUR);
        assertThat(salonSauvegarde.getStatus()).isEqualTo(EN_ATTENTE);

        assertThat(resultat.getIdSalon()).isEqualTo(ID_SALON);
        assertThat(resultat.getStatus()).isEqualTo(EN_ATTENTE);
        assertThat(resultat.getNbMaxJoueur()).isEqualTo(4);
        assertThat(resultat.getNbAi()).isEqualTo(1);
    }

    @Test
    void createSalonNeDemarrePasLaPartieSiLeSalonNEstPasPlein() throws Exception {
        simulerSauvegarde();

        SalonDTO resultat = salonService.createSalon(uneDemandeDeCreation(4, 0));

        verifyNoInteractions(gameEngineService);
        verify(salonRepository, times(1)).save(any(Salon.class));
        assertThat(resultat.getIdGame()).isNull();
    }

    @Test
    void createSalonAutoriseLeNombreMaximalDIA() throws Exception {
        simulerSauvegarde();
        simulerCreationDePartie();

        SalonDTO resultat = salonService.createSalon(uneDemandeDeCreation(3, 2));

        assertThat(resultat.getStatus()).isEqualTo(PLEIN);
    }

    @Test
    void createSalonDemarreLaPartieImmediatementSiLeSalonEstDejaPlein() throws Exception {
        simulerSauvegarde();
        simulerCreationDePartie();

        SalonDTO resultat = salonService.createSalon(uneDemandeDeCreation(3, 2));

        verify(gameEngineService).creerPartie(1, "Joueur 1", 0L, 3, 2, ID_SALON);
        verify(salonRepository, times(2)).save(any(Salon.class));
        assertThat(resultat.getStatus()).isEqualTo(PLEIN);
        assertThat(resultat.getIdGame()).isEqualTo(ID_GAME);
    }

    @Test
    void createSalonPropageLErreurSiLaConfigurationDeLaPartieEstInvalide() throws Exception {
        simulerSauvegarde();
        when(gameEngineService.creerPartie(anyInt(), anyString(), eq(0L), anyInt(), anyInt(), any(Long.class)))
                .thenThrow(new ConfigurationPartieInvalideException());

        SalonDTO demande = uneDemandeDeCreation(3, 2);

        assertThatExceptionOfType(ConfigurationPartieInvalideException.class)
                .isThrownBy(() -> salonService.createSalon(demande));
    }

    @Test
    void joindreSalonLeveUneExceptionSiLeSalonEstInconnu() {
        when(salonRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatExceptionOfType(SalonNotFoundException.class)
                .isThrownBy(() -> salonService.joindreSalon(99L, JOUEUR_2));

        verify(salonRepository, never()).save(any(Salon.class));
    }

    @Test
    void joindreSalonRefuseSiLaPartieEstDejaLancee() {
        Salon salon = creerSalon(ID_SALON, 3, 0, PLEIN, JOUEUR_2, JOUEUR_3);
        when(salonRepository.findById(ID_SALON)).thenReturn(Optional.of(salon));

        assertThatExceptionOfType(IllegalStateException.class)
                .isThrownBy(() -> salonService.joindreSalon(ID_SALON, 4L))
                .withMessageContaining("n'accepte plus de joueurs");

        verify(salonRepository, never()).save(any(Salon.class));
    }

    @Test
    void joindreSalonRefuseSiLeJoueurEstDejaPresent() {
        Salon salon = creerSalon(ID_SALON, 4, 0, EN_ATTENTE, JOUEUR_2);
        when(salonRepository.findById(ID_SALON)).thenReturn(Optional.of(salon));

        assertThatExceptionOfType(IllegalStateException.class)
                .isThrownBy(() -> salonService.joindreSalon(ID_SALON, JOUEUR_2))
                .withMessageContaining("deja present");

        assertThat(salon.getJoueurIds()).containsExactlyInAnyOrder(CREATEUR, JOUEUR_2);
        verify(salonRepository, never()).save(any(Salon.class));
    }

    @Test
    void joindreSalonRefuseSiLeJoueurEstLeCreateur() {
        Salon salon = creerSalon(ID_SALON, 4, 0, EN_ATTENTE);
        when(salonRepository.findById(ID_SALON)).thenReturn(Optional.of(salon));

        assertThatExceptionOfType(IllegalStateException.class)
                .isThrownBy(() -> salonService.joindreSalon(ID_SALON, CREATEUR));
    }

    @Test
    void joindreSalonRefuseSiLeSalonEnAttenteEstDejaPlein() {

        Salon salon = creerSalon(ID_SALON, 3, 2, EN_ATTENTE);
        when(salonRepository.findById(ID_SALON)).thenReturn(Optional.of(salon));

        assertThatExceptionOfType(IllegalStateException.class)
                .isThrownBy(() -> salonService.joindreSalon(ID_SALON, JOUEUR_2))
                .withMessageContaining("plein");

        verify(salonRepository, never()).save(any(Salon.class));
    }

    @Test
    void joindreSalonAjouteLeJoueurSansDemarrerLaPartieSiIlResteDeLaPlace() throws Exception {
        Salon salon = creerSalon(ID_SALON, 4, 0, EN_ATTENTE);
        when(salonRepository.findById(ID_SALON)).thenReturn(Optional.of(salon));
        when(salonRepository.save(salon)).thenReturn(salon);

        SalonDTO resultat = salonService.joindreSalon(ID_SALON, JOUEUR_2);

        assertThat(salon.getJoueurIds()).containsExactlyInAnyOrder(CREATEUR, JOUEUR_2);
        assertThat(resultat.getStatus()).isEqualTo(EN_ATTENTE);
        assertThat(resultat.getIdGame()).isNull();
        verifyNoInteractions(gameEngineService);
        verify(salonRepository).save(salon);
    }

    @Test
    void joindreSalonDemarreLaPartieQuandLeDernierJoueurArrive() throws Exception {
        Salon salon = creerSalon(ID_SALON, 3, 0, EN_ATTENTE, JOUEUR_2);
        when(salonRepository.findById(ID_SALON)).thenReturn(Optional.of(salon));
        when(salonRepository.save(salon)).thenReturn(salon);
        simulerCreationDePartie();

        SalonDTO resultat = salonService.joindreSalon(ID_SALON, JOUEUR_3);

        assertThat(resultat.getStatus()).isEqualTo(PLEIN);
        assertThat(resultat.getIdGame()).isEqualTo(ID_GAME);
        verify(gameEngineService).creerPartie(1, "Joueur 1", 0L, 3, 0, ID_SALON);
        verify(salonRepository).save(salon);
    }

    @Test
    void joindreSalonFaitRejoindreLaPartieATousLesJoueursSaufAuCreateur() throws Exception {
        Salon salon = creerSalon(ID_SALON, 3, 0, EN_ATTENTE, JOUEUR_2);
        when(salonRepository.findById(ID_SALON)).thenReturn(Optional.of(salon));
        when(salonRepository.save(salon)).thenReturn(salon);
        simulerCreationDePartie();

        salonService.joindreSalon(ID_SALON, JOUEUR_3);

        verify(gameEngineService).rejoindrePartie(ID_GAME, 2, "Joueur 2", 0L);
        verify(gameEngineService).rejoindrePartie(ID_GAME, 3, "Joueur 3", 0L);
        verify(gameEngineService, times(2)).rejoindrePartie(eq(ID_GAME), anyInt(), anyString(), eq(0L));
        verify(gameEngineService, never()).rejoindrePartie(eq(ID_GAME), eq(1), anyString(), anyLong());
    }

    @Test
    void joindreSalonNeSauvegardePasSiLeDemarrageDeLaPartieEchoue() throws Exception {
        Salon salon = creerSalon(ID_SALON, 3, 0, EN_ATTENTE, JOUEUR_2);
        when(salonRepository.findById(ID_SALON)).thenReturn(Optional.of(salon));
        when(gameEngineService.creerPartie(anyInt(), anyString(), eq(0L), anyInt(), anyInt(), any(Long.class)))
                .thenThrow(new ConfigurationPartieInvalideException());

        assertThatExceptionOfType(ConfigurationPartieInvalideException.class)
                .isThrownBy(() -> salonService.joindreSalon(ID_SALON, JOUEUR_3));

        verify(salonRepository, never()).save(any(Salon.class));
    }

    @Test
    void joindreSalonPropageLErreurSiLaPartieEstIntrouvablePendantLAjoutDesJoueurs() throws Exception {
        Salon salon = creerSalon(ID_SALON, 3, 0, EN_ATTENTE, JOUEUR_2);
        when(salonRepository.findById(ID_SALON)).thenReturn(Optional.of(salon));
        simulerCreationDePartie();
        when(gameEngineService.rejoindrePartie(eq(ID_GAME), anyInt(), anyString(), eq(0L)))
                .thenThrow(new GameNotFoundException());

        assertThatExceptionOfType(GameNotFoundException.class)
                .isThrownBy(() -> salonService.joindreSalon(ID_SALON, JOUEUR_3));

        verify(salonRepository, never()).save(any(Salon.class));
    }


    @Test
    void quitterSalonLeveUneExceptionSiLeSalonEstInconnu() {
        when(salonRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatExceptionOfType(SalonNotFoundException.class)
                .isThrownBy(() -> salonService.quitterSalon(99L, JOUEUR_2));
    }

    @Test
    void quitterSalonRefuseSiLeJoueurNEstPasDansLeSalon() {
        Salon salon = creerSalon(ID_SALON, 4, 0, EN_ATTENTE);
        when(salonRepository.findById(ID_SALON)).thenReturn(Optional.of(salon));

        assertThatExceptionOfType(IllegalArgumentException.class)
                .isThrownBy(() -> salonService.quitterSalon(ID_SALON, JOUEUR_2))
                .withMessageContaining("n'est pas present");

        verify(salonRepository, never()).save(any(Salon.class));
        verify(salonRepository, never()).delete(any(Salon.class));
    }

    @Test
    void quitterSalonEnAttenteRetireLeJoueurSansLeRemplacerParUneIA() {
        Salon salon = creerSalon(ID_SALON, 4, 0, EN_ATTENTE, JOUEUR_2);
        when(salonRepository.findById(ID_SALON)).thenReturn(Optional.of(salon));

        boolean remplaceParIA = salonService.quitterSalon(ID_SALON, JOUEUR_2);

        assertThat(remplaceParIA).isFalse();
        assertThat(salon.getJoueurIds()).containsExactly(CREATEUR);
        assertThat(salon.getNbAi()).isZero();
        verify(salonRepository, never()).delete(any(Salon.class));
    }

    @Test
    void quitterSalonEnAttenteSupprimeLeSalonQuandLeDernierJoueurPart() {
        Salon salon = creerSalon(ID_SALON, 4, 0, EN_ATTENTE);
        when(salonRepository.findById(ID_SALON)).thenReturn(Optional.of(salon));

        boolean remplaceParIA = salonService.quitterSalon(ID_SALON, CREATEUR);

        assertThat(remplaceParIA).isFalse();
        verify(salonRepository).delete(salon);
    }

    @Test
    void quitterSalonDontLaPartieEstLanceeRemplaceLeJoueurParUneIA() {
        Salon salon = creerSalon(ID_SALON, 3, 0, PLEIN, JOUEUR_2, JOUEUR_3);
        when(salonRepository.findById(ID_SALON)).thenReturn(Optional.of(salon));

        boolean remplaceParIA = salonService.quitterSalon(ID_SALON, JOUEUR_2);

        assertThat(remplaceParIA).isTrue();
        assertThat(salon.getJoueurIds()).containsExactlyInAnyOrder(CREATEUR, JOUEUR_3);
        assertThat(salon.getNbAi()).isEqualTo(1);
        verify(salonRepository).save(salon);
        verify(salonRepository, never()).delete(any(Salon.class));
    }

    @Test
    void quitterSalonDontLaPartieEstLanceeNeSupprimeJamaisLeSalon() {
        Salon salon = creerSalon(ID_SALON, 3, 2, PLEIN);
        when(salonRepository.findById(ID_SALON)).thenReturn(Optional.of(salon));

        boolean remplaceParIA = salonService.quitterSalon(ID_SALON, CREATEUR);

        assertThat(remplaceParIA).isTrue();
        assertThat(salon.getNbAi()).isEqualTo(3);
        verify(salonRepository, never()).delete(any(Salon.class));
    }

    @Test
    void quitterSalonDontLaPartieEstLanceePrevientLeMoteurDeJeu() {
        Salon salon = creerSalon(ID_SALON, 3, 0, PLEIN, JOUEUR_2, JOUEUR_3);
        salon.setIdGame(ID_GAME);
        when(salonRepository.findById(ID_SALON)).thenReturn(Optional.of(salon));

        salonService.quitterSalon(ID_SALON, JOUEUR_2);

        verify(gameEngineService).quitterPartie(ID_GAME, JOUEUR_2.intValue());
    }
}
