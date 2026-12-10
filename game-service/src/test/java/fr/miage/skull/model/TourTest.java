package fr.miage.skull.model;

import fr.miage.skull.CoupDTO;
import fr.miage.skull.CoupType;
import fr.miage.skull.DisqueType;
import fr.miage.skull.Phase;
import fr.miage.skull.exception.*;
import fr.miage.skull.model.joueur.IJoueur;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TourTest {

    private static final int ALICE = 1;
    private static final int BOB = 2;
    private static final long TOUR_ID = 4L;

    private final Game game = mock(Game.class);

    @Mock
    private IJoueur alice;

    @Mock
    private IJoueur bob;

    private final Tour tour = new Tour(TOUR_ID, game);





    @Test
    void unTourNeufEstEnPhaseDePlacementSansEnchere() {
        assertThat(tour.getPhase()).isEqualTo(Phase.PLACEMENT);
        assertThat(tour.getEnchereEnCours()).isZero();
    }

    @Test
    void setPhaseChangeLaPhase() {
        tour.setPhase(Phase.FIN_CHALLENGE);

        assertThat(tour.getPhase()).isEqualTo(Phase.FIN_CHALLENGE);
    }

    @Test
    void valideCoupAccepteChaqueCoupDansSaPhase() {
        assertThatCode(() -> tour.valideCoup(ALICE, new CoupDTO(CoupType.PLACER_DISQUE, DisqueType.FLEUR, 1, 1, ALICE))).doesNotThrowAnyException();
        assertThatCode(() -> tour.valideCoup(ALICE, new CoupDTO(CoupType.ENCHERIR, DisqueType.FLEUR, 1, 1, ALICE))).doesNotThrowAnyException();

        tour.setPhase(Phase.ENCHERE);
        assertThatCode(() -> tour.valideCoup(ALICE, new CoupDTO(CoupType.ENCHERIR, DisqueType.FLEUR, 1, 1, ALICE))).doesNotThrowAnyException();
        assertThatCode(() -> tour.valideCoup(ALICE, new CoupDTO(CoupType.ENCHERE_PASSE, DisqueType.FLEUR, 1, 1, ALICE))).doesNotThrowAnyException();

        tour.setPhase(Phase.REVELATION);
        assertThatCode(() -> tour.valideCoup(ALICE, new CoupDTO(CoupType.REVELER, DisqueType.FLEUR, 1, 1, ALICE))).doesNotThrowAnyException();

        tour.setPhase(Phase.FIN_CHALLENGE);
        assertThatCode(() -> tour.valideCoup(ALICE, new CoupDTO(CoupType.CHOIX_DISQUE_A_ENLEVER, DisqueType.FLEUR, 1, 1, ALICE))).doesNotThrowAnyException();
    }

    @Test
    void valideCoupRefusePlacerDisqueHorsPhaseDePlacement() {
        tour.setPhase(Phase.ENCHERE);

        assertThatExceptionOfType(CoupNonAutoriseException.class)
                .isThrownBy(() -> tour.valideCoup(ALICE, new CoupDTO(CoupType.PLACER_DISQUE, DisqueType.FLEUR, 1, 1, ALICE)));
    }

    @Test
    void valideCoupRefuseRevelerHorsPhaseDeRevelation() {
        assertThatExceptionOfType(CoupNonAutoriseException.class)
                .isThrownBy(() -> tour.valideCoup(ALICE, new CoupDTO(CoupType.REVELER, DisqueType.FLEUR, 1, 1, ALICE)));
    }

    @Test
    void valideCoupRefuseEncherirEnPhaseDeRevelation() {
        tour.setPhase(Phase.REVELATION);

        assertThatExceptionOfType(CoupNonAutoriseException.class)
                .isThrownBy(() -> tour.valideCoup(ALICE, new CoupDTO(CoupType.ENCHERIR, DisqueType.FLEUR, 1, 1, ALICE)));
    }

    @Test
    void valideCoupRefuseEncherePasseHorsPhaseDEnchere() {
        assertThatExceptionOfType(CoupNonAutoriseException.class)
                .isThrownBy(() -> tour.valideCoup(ALICE, new CoupDTO(CoupType.ENCHERE_PASSE, DisqueType.FLEUR, 1, 1, ALICE)));
    }

    @Test
    void valideCoupRefuseChoixDisqueHorsFinDeChallenge() {
        assertThatExceptionOfType(CoupNonAutoriseException.class)
                .isThrownBy(() -> tour.valideCoup(ALICE, new CoupDTO(CoupType.CHOIX_DISQUE_A_ENLEVER, DisqueType.FLEUR, 1, 1, ALICE)));
    }

    @Test
    void jouerCoupNExecuteRienSiLeCoupNEstPasValide() {
        assertThatExceptionOfType(CoupNonAutoriseException.class)
                .isThrownBy(() -> tour.jouerCoup(ALICE, new CoupDTO(CoupType.ENCHERE_PASSE, DisqueType.FLEUR, 1, 1, ALICE)));

        verifyNoInteractions(game);
    }

    @Test
    void jouerCoupPlacerDisqueDelegueAuPlacement() throws DejaRevelerSesDisquesException {
        when(game.getJoueurParId(ALICE)).thenReturn(alice);
        when(alice.possedeDisqueType(DisqueType.FLEUR)).thenReturn(true);

        tour.jouerCoup(ALICE, new CoupDTO(CoupType.PLACER_DISQUE, DisqueType.FLEUR, 1, 1, ALICE));

        verify(alice).placerDisque(DisqueType.FLEUR);
        verify(game).prochainJoueur();
    }

    @Test
    void jouerCoupEncherePasseDelegueALaPartie() throws DejaRevelerSesDisquesException {
        tour.setPhase(Phase.ENCHERE);

        tour.jouerCoup(ALICE, new CoupDTO(CoupType.ENCHERE_PASSE, DisqueType.FLEUR, 1, 1, ALICE));

        verify(game).encherePasse(ALICE);
        verify(game).prochainJoueur();
    }

    @Test
    void placerDisqueRefuseUnTypeQueLeJoueurNAPas() {
        when(game.getJoueurParId(ALICE)).thenReturn(alice);
        when(alice.possedeDisqueType(DisqueType.SKULL)).thenReturn(false);

        assertThatExceptionOfType(DisqueIndisponibleException.class)
                .isThrownBy(() -> tour.placerDisque(ALICE, DisqueType.SKULL));

        verify(alice, never()).placerDisque(any());
        verify(game, never()).prochainJoueur();
    }

    @Test
    void peutEncherirEstFauxSansDisqueEnPile() {
        when(game.getJoueurParId(ALICE)).thenReturn(alice);
        when(game.getListeJoueurs()).thenReturn(List.of(alice, bob));
        when(alice.getNbDisquePile()).thenReturn(0);
        when(bob.getNbDisquePile()).thenReturn(2);

        assertThat(tour.peutEncherir(ALICE, 1)).isFalse();
    }

    @Test
    void peutEncherirEstVraiJusquAuTotalDesPiles() {
        when(game.getJoueurParId(ALICE)).thenReturn(alice);
        when(game.getListeJoueurs()).thenReturn(List.of(alice, bob));
        when(alice.getNbDisquePile()).thenReturn(1);
        when(bob.getNbDisquePile()).thenReturn(1);

        assertThat(tour.peutEncherir(ALICE, 2)).isTrue();
    }

    @Test
    void peutEncherirEstFauxAuDelaDuTotalDesPiles() {
        when(game.getJoueurParId(ALICE)).thenReturn(alice);
        when(game.getListeJoueurs()).thenReturn(List.of(alice, bob));
        when(alice.getNbDisquePile()).thenReturn(1);
        when(bob.getNbDisquePile()).thenReturn(1);

        assertThat(tour.peutEncherir(ALICE, 3)).isFalse();
    }

    @Test
    void encherirRefuseSiLeJoueurNePeutPasEncherir() {
        when(game.getJoueurParId(ALICE)).thenReturn(alice);
        when(game.getListeJoueurs()).thenReturn(List.of(alice, bob));
        when(alice.getNbDisquePile()).thenReturn(1);
        when(bob.getNbDisquePile()).thenReturn(1);

        assertThatExceptionOfType(CoupNonAutoriseException.class)
                .isThrownBy(() -> tour.encherir(ALICE, 3));

        assertThat(tour.getPhase()).isEqualTo(Phase.PLACEMENT);
        verify(game, never()).prochainJoueur();
    }

    @Test
    void encherirEnPhaseDePlacementOuvreLEnchere() {
        when(game.getJoueurParId(ALICE)).thenReturn(alice);
        when(game.getListeJoueurs()).thenReturn(List.of(alice, bob));
        when(alice.getNbDisquePile()).thenReturn(1);
        when(bob.getNbDisquePile()).thenReturn(1);

        tour.encherir(ALICE, 1);

        assertThat(tour.getPhase()).isEqualTo(Phase.ENCHERE);
        assertThat(tour.getEnchereEnCours()).isEqualTo(1);
        verify(game).prochainJoueur();
    }

    @Test
    void encherirEnPhaseDEnchereGardeLaMemeEnchere() {
        when(game.getJoueurParId(ALICE)).thenReturn(alice);
        when(game.getListeJoueurs()).thenReturn(List.of(alice, bob));
        when(alice.getNbDisquePile()).thenReturn(1);
        when(bob.getNbDisquePile()).thenReturn(1);
        when(game.getJoueurParId(BOB)).thenReturn(bob);
        tour.encherir(ALICE, 1);

        tour.encherir(BOB, 2);

        assertThat(tour.getPhase()).isEqualTo(Phase.ENCHERE);
        assertThat(tour.getEnchereEnCours()).isEqualTo(2);
    }

    @Test
    void encherirEnDessousDeLEnchereCouranteEstInvalide() {
        when(game.getJoueurParId(ALICE)).thenReturn(alice);
        when(game.getListeJoueurs()).thenReturn(List.of(alice, bob));
        when(alice.getNbDisquePile()).thenReturn(1);
        when(bob.getNbDisquePile()).thenReturn(1);
        when(game.getJoueurParId(BOB)).thenReturn(bob);
        tour.encherir(ALICE, 2);

        assertThatExceptionOfType(EnchereInvalideException.class)
                .isThrownBy(() -> tour.encherir(BOB, 1));
    }

    @Test
    void commencerChallengeRefuseUnJoueurQuiNAPasLaMeilleureEnchere() {
        when(game.getJoueurParId(ALICE)).thenReturn(alice);
        when(game.getListeJoueurs()).thenReturn(List.of(alice, bob));
        when(alice.getNbDisquePile()).thenReturn(1);
        when(bob.getNbDisquePile()).thenReturn(1);
        tour.encherir(ALICE, 1);

        assertThatExceptionOfType(CoupNonAutoriseException.class)
                .isThrownBy(() -> tour.commencerChallenge(BOB));
        assertThat(tour.getPhase()).isEqualTo(Phase.ENCHERE);
    }

    @Test
    void commencerChallengePasseEnPhaseDeRevelation() {
        when(game.getJoueurParId(ALICE)).thenReturn(alice);
        when(game.getListeJoueurs()).thenReturn(List.of(alice, bob));
        when(alice.getNbDisquePile()).thenReturn(1);
        when(bob.getNbDisquePile()).thenReturn(1);
        tour.encherir(ALICE, 1);
        tour.commencerChallenge(ALICE);

        assertThat(tour.getPhase()).isEqualTo(Phase.REVELATION);
    }

    @Test
    void commencerChallengeRefuseSiLeChallengeAdejaCommence() {
        when(game.getJoueurParId(ALICE)).thenReturn(alice);
        when(game.getListeJoueurs()).thenReturn(List.of(alice, bob));
        when(alice.getNbDisquePile()).thenReturn(1);
        when(bob.getNbDisquePile()).thenReturn(1);
        tour.encherir(ALICE, 1);
        tour.commencerChallenge(ALICE);

        assertThatExceptionOfType(CoupNonAutoriseException.class)
                .isThrownBy(() -> tour.commencerChallenge(ALICE));
    }

    @Test
    void revelerRefuseHorsPhaseDeRevelation() {
        assertThatExceptionOfType(CoupNonAutoriseException.class)
                .isThrownBy(() -> tour.reveler(ALICE, BOB));
    }

    @Test
    void revelerRefuseUnJoueurQuiNEstPasLeChallenger() {
        when(game.getJoueurParId(ALICE)).thenReturn(alice);
        when(game.getListeJoueurs()).thenReturn(List.of(alice, bob));
        when(alice.getNbDisquePile()).thenReturn(1);
        when(bob.getNbDisquePile()).thenReturn(1);
        tour.encherir(ALICE, 1);
        tour.commencerChallenge(ALICE);

        assertThatExceptionOfType(PasLeTourDuJoueurException.class)
                .isThrownBy(() -> tour.reveler(BOB, BOB));
    }

    @Test
    void revelerSaProprePileQuiAtteintLObjectifGagneLeChallenge() throws DejaRevelerSesDisquesException {
        when(game.getJoueurParId(ALICE)).thenReturn(alice);
        when(game.getListeJoueurs()).thenReturn(List.of(alice, bob));
        when(alice.getNbDisquePile()).thenReturn(1);
        when(bob.getNbDisquePile()).thenReturn(1);
        tour.encherir(ALICE, 1);
        tour.commencerChallenge(ALICE);
        when(alice.getId()).thenReturn(ALICE);
        when(bob.getId()).thenReturn(BOB);
        when(alice.revelerTouteSaPile()).thenReturn(false);

        tour.reveler(ALICE, ALICE);

        verify(game).appliquerResultatChallenge(true, -1, ALICE);
        verify(game).prochainJoueur();
    }

    @Test
    void revelerSaPilePendantUnChallengeEnCoursPasseAuCoupSuivant() throws DejaRevelerSesDisquesException {
        when(game.getJoueurParId(ALICE)).thenReturn(alice);
        when(game.getListeJoueurs()).thenReturn(List.of(alice, bob));
        when(alice.getNbDisquePile()).thenReturn(1);
        when(bob.getNbDisquePile()).thenReturn(1);
        tour.encherir(ALICE, 2);
        tour.commencerChallenge(ALICE);
        when(alice.getId()).thenReturn(ALICE);
        when(bob.getId()).thenReturn(BOB);
        when(alice.revelerTouteSaPile()).thenReturn(false);
        when(game.getTour()).thenReturn(tour);

        tour.reveler(ALICE, ALICE);

        verify(game, never()).appliquerResultatChallenge(anyBoolean(), anyInt(), anyInt());
        verify(game, times(2)).prochainJoueur();
    }

    @Test
    void revelerUnSkullChezUnAutreJoueurPerdLeChallenge() throws DejaRevelerSesDisquesException {
        when(game.getJoueurParId(ALICE)).thenReturn(alice);
        when(game.getListeJoueurs()).thenReturn(List.of(alice, bob));
        when(alice.getNbDisquePile()).thenReturn(1);
        when(bob.getNbDisquePile()).thenReturn(1);
        tour.encherir(ALICE, 2);
        tour.commencerChallenge(ALICE);
        when(alice.getId()).thenReturn(ALICE);
        when(bob.getId()).thenReturn(BOB);
        when(alice.revelerTouteSaPile()).thenReturn(false);
        when(game.getTour()).thenReturn(tour);
        tour.reveler(ALICE, ALICE);
        when(bob.getNbDisquesPilePasRevele()).thenReturn(1L);
        when(bob.revelerDisque()).thenReturn(DisqueType.SKULL);
        when(game.getTour()).thenReturn(null);

        tour.reveler(ALICE, BOB);

        verify(game).appliquerResultatChallenge(false, BOB, ALICE);
    }

    @Test
    void challengeEnCoursEstFauxSiLaPartieAChangeDeTour() {
        when(game.getJoueurParId(ALICE)).thenReturn(alice);
        when(game.getListeJoueurs()).thenReturn(List.of(alice, bob));
        when(alice.getNbDisquePile()).thenReturn(1);
        when(bob.getNbDisquePile()).thenReturn(1);
        tour.encherir(ALICE, 1);
        tour.commencerChallenge(ALICE);
        when(game.getTour()).thenReturn(null);

        assertThat(tour.challengeEnCours()).isFalse();
    }

    @Test
    void challengeEnCoursEstFauxHorsPhaseDeRevelation() {
        when(game.getTour()).thenReturn(tour);

        assertThat(tour.challengeEnCours()).isFalse();
    }

    @Test
    void enleverDisqueSupprimeLeDisqueChoisiChezLeProprietaire() throws DejaRevelerSesDisquesException {
        tour.setPhase(Phase.FIN_CHALLENGE);
        when(game.getdFinChallenge()).thenReturn(new DisqueFinChallenge(List.of(new Disque(DisqueType.SKULL)), ALICE));
        when(game.getJoueurParId(ALICE)).thenReturn(alice);

        tour.jouerCoup(BOB, new CoupDTO(CoupType.CHOIX_DISQUE_A_ENLEVER, null, 1, 1, 1));

        verify(alice).supprimerDisque(DisqueType.SKULL);
        verify(game).finSuppressionDisque();
    }

    @Test
    void enleverDisqueRefuseUnePositionSansDisque() {
        when(game.getdFinChallenge()).thenReturn(new DisqueFinChallenge(List.of(new Disque(DisqueType.FLEUR)), ALICE));

        assertThatExceptionOfType(DisqueIndisponibleException.class)
                .isThrownBy(() -> tour.enleverDisque(BOB, 2));

        verify(game, never()).finSuppressionDisque();
    }

    @Test
    void resultatChallengeDelegueALaPartie() {
        tour.resultatChallenge(true, -1, BOB);

        verify(game).appliquerResultatChallenge(true, -1, BOB);
    }

    @Test
    void prochainJoueurDelegueALaPartie() {
        tour.prochainJoueur();

        verify(game).prochainJoueur();
    }
}
