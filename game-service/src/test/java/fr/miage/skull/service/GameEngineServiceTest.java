package fr.miage.skull.service;

import fr.miage.skull.CoupDTO;
import fr.miage.skull.CoupType;
import fr.miage.skull.DisqueType;
import fr.miage.skull.FinPartieDTO;
import fr.miage.skull.GameStateDTO;
import fr.miage.skull.GameStatus;
import fr.miage.skull.MesDisquesDTO;
import fr.miage.skull.Phase;
import fr.miage.skull.SignalementDTO;
import fr.miage.skull.exception.AutoSignalementException;
import fr.miage.skull.exception.ConfigurationPartieInvalideException;
import fr.miage.skull.exception.GameNotFoundException;
import fr.miage.skull.exception.JoueurElimineException;
import fr.miage.skull.exception.JoueurNonDansPartieException;
import fr.miage.skull.exception.PartiePleineException;
import fr.miage.skull.exception.SignalementIAException;
import fr.miage.skull.model.Game;
import fr.miage.skull.model.Salon;
import fr.miage.skull.model.joueur.IJoueur;
import fr.miage.skull.model.repository.SalonRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GameEngineServiceTest {

    private static final int ALICE = 1;
    private static final int BOB = 2;
    private static final long GAME_ID = 1L;
    private static final long GAME_INCONNUE = 99L;
    private static final long SALON_ID = 7L;
    private static final GameStateDTO ETAT = new GameStateDTO(GAME_ID, GameStatus.EN_COURS, Phase.PLACEMENT,
            0L, ALICE, 0, new MesDisquesDTO(4, true), null, List.of(), null);
    private static final CoupDTO COUP = new CoupDTO(CoupType.PLACER_DISQUE, DisqueType.FLEUR, 1, 1, 1);

    private final GameCreation gameCreation = mock(GameCreation.class);
    private final LadderClient ladderClient = mock(LadderClient.class);
    private final Game game = mock(Game.class);
    private final IJoueur alice = mock(IJoueur.class);
    private final IJoueur bob = mock(IJoueur.class);
    private final GameEngineService service = new GameEngineService(gameCreation, ladderClient);

    @Test
    void creerPartieCreeLeCreateurEtLaPartieAvecLaConfigurationDemandee() throws Exception {
        when(gameCreation.createPlayer(ALICE, "alice", 3L)).thenReturn(alice);
        when(gameCreation.createGame(alice, 4, 1)).thenReturn(game);
        when(game.getEtatPourJoueurId(ALICE)).thenReturn(ETAT);

        GameStateDTO etat = service.creerPartie(ALICE, "alice", 3L, 4, 1);

        assertThat(etat).isSameAs(ETAT);
        verify(game).setId(GAME_ID);
        verify(game).setIdSalon(null);
    }

    @Test
    void creerPartieAvecUnSalonEnregistreLIdDuSalon() throws Exception {
        when(gameCreation.createGame(any(), anyInt(), anyInt())).thenReturn(game);

        service.creerPartie(ALICE, "alice", 3L, 4, 1, SALON_ID);

        verify(game).setIdSalon(SALON_ID);
    }

    @Test
    void creerPartieDonneDesIdentifiantsSuccessifs() throws Exception {
        when(gameCreation.createGame(any(), anyInt(), anyInt())).thenReturn(game);

        service.creerPartie(ALICE, "alice", 3L, 4, 1);
        service.creerPartie(BOB, "bob", 3L, 4, 1);

        verify(game).setId(1L);
        verify(game).setId(2L);
    }

    @Test
    void creerPartieNonCompleteNeCommencePasLeJeu() throws Exception {
        when(gameCreation.createGame(any(), anyInt(), anyInt())).thenReturn(game);
        when(game.estComplete()).thenReturn(false);

        service.creerPartie(ALICE, "alice", 3L, 4, 1);

        verify(game, never()).commencerJeu();
    }

    @Test
    void creerPartieCompleteCommenceLeJeu() throws Exception {
        when(gameCreation.createGame(any(), anyInt(), anyInt())).thenReturn(game);
        when(game.estComplete()).thenReturn(true);

        service.creerPartie(ALICE, "alice", 3L, 3, 2);

        verify(game).commencerJeu();
    }

    @Test
    void creerPartiePropageUneConfigurationInvalideSansGarderLaPartie() throws Exception {
        when(gameCreation.createGame(any(), anyInt(), anyInt())).thenThrow(new ConfigurationPartieInvalideException());

        assertThatExceptionOfType(ConfigurationPartieInvalideException.class)
                .isThrownBy(() -> service.creerPartie(ALICE, "alice", 3L, 7, 1));
        assertThatExceptionOfType(GameNotFoundException.class)
                .isThrownBy(() -> service.getEtat(GAME_ID, ALICE));
    }

    @Test
    void creerPartieDejaTermineeAvecUnSalonEnregistreLaFinAuLadder() throws Exception {
        FinPartieDTO fin = new FinPartieDTO(GAME_ID, SALON_ID, List.of());
        when(gameCreation.createGame(any(), anyInt(), anyInt())).thenReturn(game);
        when(game.getId()).thenReturn(GAME_ID);
        when(game.getStatus()).thenReturn(GameStatus.TERMINE);
        when(game.getIdSalon()).thenReturn(SALON_ID);
        when(game.getFinPartieDTO()).thenReturn(fin);

        service.creerPartie(ALICE, "alice", 3L, 3, 2, SALON_ID);

        verify(ladderClient).enregistrerFinPartie(fin);
    }

    @Test
    void creerPartieTermineeSansSalonNEnregistreRienAuLadder() throws Exception {
        when(gameCreation.createGame(any(), anyInt(), anyInt())).thenReturn(game);
        when(game.getStatus()).thenReturn(GameStatus.TERMINE);
        when(game.getIdSalon()).thenReturn(null);

        service.creerPartie(ALICE, "alice", 3L, 3, 2);

        verifyNoInteractions(ladderClient);
    }

    @Test
    void creerPartieEnCoursNEnregistreRienAuLadder() throws Exception {
        when(gameCreation.createGame(any(), anyInt(), anyInt())).thenReturn(game);
        when(game.getStatus()).thenReturn(GameStatus.EN_COURS);

        service.creerPartie(ALICE, "alice", 3L, 3, 2, SALON_ID);

        verifyNoInteractions(ladderClient);
    }

    @Test
    void rejoindrePartieRefuseUnePartieInconnue() {
        assertThatExceptionOfType(GameNotFoundException.class)
                .isThrownBy(() -> service.rejoindrePartie(GAME_INCONNUE, BOB, "bob", 2L));
    }

    @Test
    void rejoindrePartieAjouteLeJoueurSansCommencerSiLaPartieNEstPasComplete() throws Exception {
        when(gameCreation.createGame(any(), anyInt(), anyInt())).thenReturn(game);
        when(game.getId()).thenReturn(GAME_ID);
        service.creerPartie(ALICE, "alice", 3L, 4, 1);
        when(gameCreation.createPlayer(BOB, "bob", 2L)).thenReturn(bob);
        when(game.getEtatPourJoueurId(BOB)).thenReturn(ETAT);

        GameStateDTO etat = service.rejoindrePartie(GAME_ID, BOB, "bob", 2L);

        assertThat(etat).isSameAs(ETAT);
        verify(game).ajouterJoueur(bob);
        verify(game, never()).commencerJeu();
    }

    @Test
    void rejoindrePartieCommenceLeJeuQuandLaPartieDevientComplete() throws Exception {
        when(gameCreation.createGame(any(), anyInt(), anyInt())).thenReturn(game);
        when(game.getId()).thenReturn(GAME_ID);
        when(game.estComplete()).thenReturn(false);
        service.creerPartie(ALICE, "alice", 3L, 3, 1);
        when(game.estComplete()).thenReturn(true);

        service.rejoindrePartie(GAME_ID, BOB, "bob", 2L);

        verify(game).commencerJeu();
    }

    @Test
    void rejoindrePartiePropageLeRefusDeLaPartie() throws Exception {
        when(gameCreation.createGame(any(), anyInt(), anyInt())).thenReturn(game);
        when(game.getId()).thenReturn(GAME_ID);
        service.creerPartie(ALICE, "alice", 3L, 3, 1);
        when(gameCreation.createPlayer(BOB, "bob", 2L)).thenReturn(bob);
        doThrow(new PartiePleineException()).when(game).ajouterJoueur(bob);

        assertThatExceptionOfType(PartiePleineException.class)
                .isThrownBy(() -> service.rejoindrePartie(GAME_ID, BOB, "bob", 2L));
        verify(game, never()).commencerJeu();
    }

    @Test
    void getEtatRefuseUnePartieInconnue() {
        assertThatExceptionOfType(GameNotFoundException.class)
                .isThrownBy(() -> service.getEtat(GAME_INCONNUE, ALICE));
    }

    @Test
    void getEtatRetourneLEtatDeLaPartiePourLeJoueur() throws Exception {
        when(gameCreation.createGame(any(), anyInt(), anyInt())).thenReturn(game);
        when(game.getId()).thenReturn(GAME_ID);
        service.creerPartie(ALICE, "alice", 3L, 4, 1);
        when(game.getEtatPourJoueurId(BOB)).thenReturn(ETAT);

        assertThat(service.getEtat(GAME_ID, BOB)).isSameAs(ETAT);
    }

    @Test
    void jouerCoupRefuseUnePartieInconnue() {
        assertThatExceptionOfType(GameNotFoundException.class)
                .isThrownBy(() -> service.jouerCoup(GAME_INCONNUE, ALICE, COUP));
    }

    @Test
    void jouerCoupJoueLeCoupEtRetourneLeNouvelEtat() throws Exception {
        when(gameCreation.createGame(any(), anyInt(), anyInt())).thenReturn(game);
        when(game.getId()).thenReturn(GAME_ID);
        service.creerPartie(ALICE, "alice", 3L, 4, 1);
        when(game.getEtatPourJoueurId(ALICE)).thenReturn(ETAT);

        GameStateDTO etat = service.jouerCoup(GAME_ID, ALICE, COUP);

        assertThat(etat).isSameAs(ETAT);
        verify(game).jouerCoup(COUP, ALICE);
        verifyNoInteractions(ladderClient);
    }

    @Test
    void jouerCoupPropageLEliminationDuJoueur() throws Exception {
        when(gameCreation.createGame(any(), anyInt(), anyInt())).thenReturn(game);
        when(game.getId()).thenReturn(GAME_ID);
        service.creerPartie(ALICE, "alice", 3L, 4, 1);
        doThrow(new JoueurElimineException()).when(game).jouerCoup(COUP, ALICE);

        assertThatExceptionOfType(JoueurElimineException.class)
                .isThrownBy(() -> service.jouerCoup(GAME_ID, ALICE, COUP));
    }

    @Test
    void jouerCoupQuiTermineLaPartieEnregistreLaFinAuLadder() throws Exception {
        FinPartieDTO fin = new FinPartieDTO(GAME_ID, SALON_ID, List.of());
        when(gameCreation.createGame(any(), anyInt(), anyInt())).thenReturn(game);
        when(game.getId()).thenReturn(GAME_ID);
        when(game.getStatus()).thenReturn(GameStatus.EN_COURS);
        service.creerPartie(ALICE, "alice", 3L, 4, 1, SALON_ID);
        when(game.getStatus()).thenReturn(GameStatus.TERMINE);
        when(game.getIdSalon()).thenReturn(SALON_ID);
        when(game.getFinPartieDTO()).thenReturn(fin);

        service.jouerCoup(GAME_ID, ALICE, COUP);

        verify(ladderClient).enregistrerFinPartie(fin);
    }

    @Test
    void laFinDUnePartieNEstEnregistreeQuUneSeuleFois() throws Exception {
        FinPartieDTO fin = new FinPartieDTO(GAME_ID, SALON_ID, List.of());
        when(gameCreation.createGame(any(), anyInt(), anyInt())).thenReturn(game);
        when(game.getId()).thenReturn(GAME_ID);
        when(game.getStatus()).thenReturn(GameStatus.TERMINE);
        when(game.getIdSalon()).thenReturn(SALON_ID);
        when(game.getFinPartieDTO()).thenReturn(fin);
        service.creerPartie(ALICE, "alice", 3L, 3, 2, SALON_ID);

        service.jouerCoup(GAME_ID, ALICE, COUP);
        service.jouerCoup(GAME_ID, ALICE, COUP);

        verify(ladderClient, times(1)).enregistrerFinPartie(fin);
    }

    /*
    @Test
    void signalerRefuseUnePartieInconnue() {
        SignalementDTO signalement = new SignalementDTO(BOB, GAME_INCONNUE, "triche");

        assertThatExceptionOfType(GameNotFoundException.class)
                .isThrownBy(() -> service.signaler(GAME_INCONNUE, ALICE, signalement));
    }

    @Test
    void signalerRefuseUnSignaleurQuiNEstPasDansLaPartie() throws Exception {
        when(gameCreation.createGame(any(), anyInt(), anyInt())).thenReturn(game);
        when(game.getId()).thenReturn(GAME_ID);
        service.creerPartie(ALICE, "alice", 3L, 4, 1);
        when(game.estJoueur(ALICE)).thenReturn(false);
        SignalementDTO signalement = new SignalementDTO(BOB, GAME_ID, "triche");

        assertThatExceptionOfType(JoueurNonDansPartieException.class)
                .isThrownBy(() -> service.signaler(GAME_ID, ALICE, signalement));
    }

    @Test
    void signalerRefuseDeSeSignalerSoiMeme() throws Exception {
        when(gameCreation.createGame(any(), anyInt(), anyInt())).thenReturn(game);
        when(game.getId()).thenReturn(GAME_ID);
        service.creerPartie(ALICE, "alice", 3L, 4, 1);
        when(game.estJoueur(ALICE)).thenReturn(true);
        SignalementDTO signalement = new SignalementDTO(ALICE, GAME_ID, "triche");

        assertThatExceptionOfType(AutoSignalementException.class)
                .isThrownBy(() -> service.signaler(GAME_ID, ALICE, signalement));
    }

    @Test
    void signalerRefuseUnJoueurSignaleQuiNEstPasDansLaPartie() throws Exception {
        when(gameCreation.createGame(any(), anyInt(), anyInt())).thenReturn(game);
        when(game.getId()).thenReturn(GAME_ID);
        service.creerPartie(ALICE, "alice", 3L, 4, 1);
        when(game.estJoueur(ALICE)).thenReturn(true);
        when(game.getJoueurParId(BOB)).thenReturn(null);
        SignalementDTO signalement = new SignalementDTO(BOB, GAME_ID, "triche");

        assertThatExceptionOfType(JoueurNonDansPartieException.class)
                .isThrownBy(() -> service.signaler(GAME_ID, ALICE, signalement));
    }

    @Test
    void signalerRefuseDeSignalerUneIA() throws Exception {
        when(gameCreation.createGame(any(), anyInt(), anyInt())).thenReturn(game);
        when(game.getId()).thenReturn(GAME_ID);
        service.creerPartie(ALICE, "alice", 3L, 4, 1);
        when(game.estJoueur(ALICE)).thenReturn(true);
        when(game.getJoueurParId(BOB)).thenReturn(bob);
        when(bob.estIA()).thenReturn(true);
        SignalementDTO signalement = new SignalementDTO(BOB, GAME_ID, "triche");

        assertThatExceptionOfType(SignalementIAException.class)
                .isThrownBy(() -> service.signaler(GAME_ID, ALICE, signalement));
    }

    @Test
    void signalerAccepteUnJoueurHumainDeLaPartie() throws Exception {
        when(gameCreation.createGame(any(), anyInt(), anyInt())).thenReturn(game);
        when(game.getId()).thenReturn(GAME_ID);
        service.creerPartie(ALICE, "alice", 3L, 4, 1);
        when(game.estJoueur(ALICE)).thenReturn(true);
        when(game.getJoueurParId(BOB)).thenReturn(bob);
        when(bob.estIA()).thenReturn(false);
        SignalementDTO signalement = new SignalementDTO(BOB, GAME_ID, "triche");

        assertThatCode(() -> service.signaler(GAME_ID, ALICE, signalement)).doesNotThrowAnyException();
    }*/

    @Test
    void laNumerotationReprendApresLaDernierePartieConnue() throws Exception {
        Salon salon = new Salon(1L, 3, 2, "PLEIN");
        salon.setIdGame(12L);
        SalonRepository salonRepository = mock(SalonRepository.class);
        when(salonRepository.findAll()).thenReturn(List.of(salon));
        when(gameCreation.createGame(any(), anyInt(), anyInt())).thenReturn(game);

        service.reprendreNumerotation(salonRepository);
        service.creerPartie(ALICE, "alice", 3L, 4, 1);

        verify(game).setId(13L);
    }
}
