package fr.miage.skull.model;

import fr.miage.skull.CoupDTO;
import fr.miage.skull.CoupType;
import fr.miage.skull.DisqueType;
import fr.miage.skull.FinPartieDTO;
import fr.miage.skull.GameStateDTO;
import fr.miage.skull.GameStatus;
import fr.miage.skull.Phase;
import fr.miage.skull.PlayerGameDTO;
import fr.miage.skull.exception.DebutDeLaPartieImpossibleException;
import fr.miage.skull.exception.JoueurDejaDansPartieException;
import fr.miage.skull.exception.JoueurElimineException;
import fr.miage.skull.exception.JoueurNonDansPartieException;
import fr.miage.skull.exception.PartieDejaCommenceeException;
import fr.miage.skull.exception.PartiePleineException;
import fr.miage.skull.exception.PasLeTourDuJoueurException;
import fr.miage.skull.model.joueur.IJoueur;
import fr.miage.skull.model.joueur.Joueur;
import fr.miage.skull.model.joueur.JoueurIA;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

class GameTest {

    private static final int ALICE = 1;
    private static final int BOB = 2;
    private static final int CAROL = 3;
    private static final int DAVE = 4;
    private static final int IA = 10;
    private static final int INCONNU = 99;

    private final IJoueur alice = new Joueur(ALICE, "alice", 1L);
    private final IJoueur bob = new Joueur(BOB, "bob", 2L);
    private final IJoueur carol = new Joueur(CAROL, "carol", 3L);


    @Test
    void unePartieNeuveEstEnAttenteDeJoueursSansTour() {
        Game game = new Game(List.of(alice, bob, carol), 3);

        assertThat(game.getStatus()).isEqualTo(GameStatus.EN_ATTENTE_DE_JOUEURS);
        assertThat(game.getTour()).isNull();
        assertThat(game.getVainqueurId()).isEqualTo(-1);
        assertThat(game.getSignalements()).isEmpty();
    }

    @Test
    void laListeDeJoueursPasseeAuConstructeurEstCopiee() {
        List<IJoueur> joueurs = new ArrayList<>(List.of(alice, bob));
        Game game = new Game(joueurs, 4);

        game.ajouterJoueur(carol);

        assertThat(joueurs).hasSize(2);
        assertThat(game.getListeJoueurs()).hasSize(3);
    }

    @Test
    void ajouterJoueurAjouteLeJoueurQuandLaPartieEstEnAttenteEtPasPleine() {
        Game game = new Game(List.of(alice, bob), 3);

        game.ajouterJoueur(carol);

        assertThat(game.estJoueur(CAROL)).isTrue();
        assertThat(game.estComplete()).isTrue();
    }

    @Test
    void ajouterJoueurRefuseSiLaPartieEstDejaCommencee() {
        Game game = new Game(List.of(alice, bob), 3);
        game.setStatus(GameStatus.EN_COURS);

        assertThatExceptionOfType(PartieDejaCommenceeException.class)
                .isThrownBy(() -> game.ajouterJoueur(carol));
    }

    @Test
    void ajouterJoueurRefuseSiLeJoueurEstDejaDansLaPartie() {
        Game game = new Game(List.of(alice, bob), 3);

        assertThatExceptionOfType(JoueurDejaDansPartieException.class)
                .isThrownBy(() -> game.ajouterJoueur(new Joueur(ALICE, "alice", 1L)));
    }

    @Test
    void ajouterJoueurRefuseSiLaPartieEstPleine() {
        Game game = new Game(List.of(alice, bob, carol), 3);

        assertThatExceptionOfType(PartiePleineException.class)
                .isThrownBy(() -> game.ajouterJoueur(new Joueur(DAVE, "dave", 4L)));
    }

    @Test
    void estCompleteEstFauxTantQueLeNombreMaximalNEstPasAtteint() {
        Game game = new Game(List.of(alice, bob), 3);

        assertThat(game.estComplete()).isFalse();
    }

    @Test
    void validerDebutPartieRefuseMoinsDeTroisJoueurs() {
        Game game = new Game(List.of(alice, bob), 3);

        assertThatExceptionOfType(DebutDeLaPartieImpossibleException.class)
                .isThrownBy(game::validerDebutPartie);
    }

    @Test
    void validerDebutPartieRefusePlusDeSixJoueurs() {
        List<IJoueur> joueurs = new ArrayList<>();
        for (int id = 1; id <= 7; id++) {
            joueurs.add(new Joueur(id, "j" + id, 1L));
        }
        Game game = new Game(joueurs, 7);

        assertThatExceptionOfType(DebutDeLaPartieImpossibleException.class)
                .isThrownBy(game::validerDebutPartie);
    }

    @Test
    void validerDebutPartieRefuseSiLaPartieNEstPlusEnAttente() {
        Game game = new Game(List.of(alice, bob, carol), 3);
        game.setStatus(GameStatus.EN_COURS);

        assertThatExceptionOfType(DebutDeLaPartieImpossibleException.class)
                .isThrownBy(game::validerDebutPartie);
    }

    @Test
    void validerDebutPartieAccepteTroisJoueursEnAttente() {
        Game game = new Game(List.of(alice, bob, carol), 3);

        assertThatCode(game::validerDebutPartie).doesNotThrowAnyException();
    }

    @Test
    void commencerJeuLanceLaPartieEnPhaseDePlacementAvecLePremierJoueur() throws Exception {
        Game game = new Game(List.of(alice, bob, carol), 3);
        game.commencerJeu();

        assertThat(game.getStatus()).isEqualTo(GameStatus.EN_COURS);
        assertThat(game.getTour().getPhase()).isEqualTo(Phase.PLACEMENT);
        assertThat(game.getCoupNumero()).isZero();
        assertThat(game.getIdJoueurCourant()).isEqualTo(ALICE);
        assertThat(game.getListIdPlayerPasserEnchere()).isEmpty();
    }

    @Test
    void commencerJeuDistribueQuatreDisquesAChaqueJoueur() throws Exception {
        Game game = new Game(List.of(alice, bob, carol), 3);
        game.commencerJeu();

        for (IJoueur joueur : game.getListeJoueurs()) {
            assertThat(joueur.getNbDisquesMain()).isEqualTo(4);
            assertThat(joueur.getNbDisquePile()).isZero();
        }
    }

    @Test
    void commencerJeuRefuseUnePartieDeDeuxJoueurs() {
        Game game = new Game(List.of(alice, bob), 3);

        assertThatExceptionOfType(DebutDeLaPartieImpossibleException.class)
                .isThrownBy(game::commencerJeu);
        assertThat(game.getStatus()).isEqualTo(GameStatus.EN_ATTENTE_DE_JOUEURS);
    }

    @Test
    void commencerJeuFaitJouerLIAJusquAuPremierJoueurHumain() throws Exception {
        Game game = new Game(List.of(new JoueurIA(IA, "ia"), alice, bob), 3);

        game.commencerJeu();

        assertThat(game.getIdJoueurCourant()).isEqualTo(ALICE);
        assertThat(game.getCoupNumero()).isEqualTo(1);
    }

    @Test
    void jouerCoupRefuseUnJoueurAbsentDeLaPartie() throws Exception {
        Game game = new Game(List.of(alice, bob, carol), 3);
        game.commencerJeu();

        assertThatExceptionOfType(JoueurNonDansPartieException.class)
                .isThrownBy(() -> game.jouerCoup(new CoupDTO(CoupType.PLACER_DISQUE, DisqueType.FLEUR, 1, 1, 1), INCONNU));
    }

    @Test
    void jouerCoupRefuseUnJoueurElimine() throws Exception {
        Game game = new Game(List.of(alice, bob, carol), 3);
        game.commencerJeu();
        alice.setElimine(true);

        assertThatExceptionOfType(JoueurElimineException.class)
                .isThrownBy(() -> game.jouerCoup(new CoupDTO(CoupType.PLACER_DISQUE, DisqueType.FLEUR, 1, 1, 1), ALICE));
    }

    @Test
    void jouerCoupRefuseUnJoueurDontCeNEstPasLeTour() throws Exception {
        Game game = new Game(List.of(alice, bob, carol), 3);
        game.commencerJeu();

        assertThatExceptionOfType(PasLeTourDuJoueurException.class)
                .isThrownBy(() -> game.jouerCoup(new CoupDTO(CoupType.PLACER_DISQUE, DisqueType.FLEUR, 1, 1, 1), BOB));
    }

    @Test
    void jouerCoupNeFaitRienSansTourEnCours() throws Exception {
        Game game = new Game(List.of(alice, bob, carol), 3);
        game.setIdJoueurCourant(ALICE);

        game.jouerCoup(new CoupDTO(CoupType.PLACER_DISQUE, DisqueType.FLEUR, 1, 1, 1), ALICE);

        assertThat(game.getCoupNumero()).isZero();
        assertThat(alice.getNbDisquePile()).isZero();
    }

    @Test
    void jouerCoupPlacerDisquePoseLeDisqueEtPasseAuJoueurSuivant() throws Exception {
        Game game = new Game(List.of(alice, bob, carol), 3);
        game.commencerJeu();

        game.jouerCoup(new CoupDTO(CoupType.PLACER_DISQUE, DisqueType.FLEUR, 1, 1, 1), ALICE);

        assertThat(alice.getNbDisquePile()).isEqualTo(1);
        assertThat(alice.getNbDisquesMain()).isEqualTo(3);
        assertThat(game.getIdJoueurCourant()).isEqualTo(BOB);
        assertThat(game.getCoupNumero()).isEqualTo(1);
    }

    @Test
    void prochainJoueurRevientAuPremierApresLeDernier() throws Exception {
        Game game = new Game(List.of(alice, bob, carol), 3);
        game.commencerJeu();

        game.jouerCoup(new CoupDTO(CoupType.PLACER_DISQUE, DisqueType.FLEUR, 1, 1, 1), ALICE);
        game.jouerCoup(new CoupDTO(CoupType.PLACER_DISQUE, DisqueType.FLEUR, 1, 1, 1), BOB);
        game.jouerCoup(new CoupDTO(CoupType.PLACER_DISQUE, DisqueType.FLEUR, 1, 1, 1), CAROL);

        assertThat(game.getIdJoueurCourant()).isEqualTo(ALICE);
    }

    @Test
    void prochainJoueurSauteLesJoueursElimines() throws Exception {
        Game game = new Game(List.of(alice, bob, carol), 3);
        game.commencerJeu();
        bob.setElimine(true);

        game.jouerCoup(new CoupDTO(CoupType.PLACER_DISQUE, DisqueType.FLEUR, 1, 1, 1), ALICE);

        assertThat(game.getIdJoueurCourant()).isEqualTo(CAROL);
    }

    @Test
    void prochainJoueurResteSurLeJoueurCourantSiPersonneNePeutJouer() throws Exception {
        Game game = new Game(List.of(alice, bob, carol), 3);
        game.commencerJeu();
        alice.setElimine(true);
        bob.setElimine(true);
        carol.setElimine(true);

        game.prochainJoueur();

        assertThat(game.getIdJoueurCourant()).isEqualTo(ALICE);
        assertThat(game.getCoupNumero()).isEqualTo(1);
    }

    @Test
    void prochainJoueurEnPhaseDeRevelationNeChangePasLeJoueurCourant() throws Exception {
        Game game = new Game(List.of(alice, bob, carol), 3);
        game.commencerJeu();
        game.getTour().setPhase(Phase.REVELATION);

        game.prochainJoueur();

        assertThat(game.getIdJoueurCourant()).isEqualTo(ALICE);
        assertThat(game.getCoupNumero()).isEqualTo(1);
    }

    @Test
    void encherirFaitPasserLaPartieEnPhaseDEnchere() throws Exception {
        Game game = new Game(List.of(alice, bob, carol), 3);
        game.commencerJeu();
        game.jouerCoup(new CoupDTO(CoupType.PLACER_DISQUE, DisqueType.FLEUR, 1, 1, 1), ALICE);
        game.jouerCoup(new CoupDTO(CoupType.PLACER_DISQUE, DisqueType.FLEUR, 1, 1, 1), BOB);
        game.jouerCoup(new CoupDTO(CoupType.PLACER_DISQUE, DisqueType.FLEUR, 1, 1, 1), CAROL);

        game.jouerCoup(new CoupDTO(CoupType.ENCHERIR, null, 1, 1, 1), ALICE);

        assertThat(game.getTour().getPhase()).isEqualTo(Phase.ENCHERE);
        assertThat(game.getTour().getEnchereEnCours()).isEqualTo(1);
        assertThat(game.getIdJoueurCourant()).isEqualTo(BOB);
    }

    @Test
    void encherePasseEnregistreLeJoueurDansLesJoueursAyantPasse() throws Exception {
        Game game = new Game(List.of(alice, bob, carol), 3);
        game.commencerJeu();
        game.jouerCoup(new CoupDTO(CoupType.PLACER_DISQUE, DisqueType.FLEUR, 1, 1, 1), ALICE);
        game.jouerCoup(new CoupDTO(CoupType.PLACER_DISQUE, DisqueType.FLEUR, 1, 1, 1), BOB);
        game.jouerCoup(new CoupDTO(CoupType.PLACER_DISQUE, DisqueType.FLEUR, 1, 1, 1), CAROL);
        game.jouerCoup(new CoupDTO(CoupType.ENCHERIR, null, 1, 1, 1), ALICE);

        game.jouerCoup(new CoupDTO(CoupType.ENCHERE_PASSE, null, 1, 1, 1), BOB);

        assertThat(game.getListIdPlayerPasserEnchere()).containsExactly(BOB);
        assertThat(game.getIdJoueurCourant()).isEqualTo(CAROL);
    }

    @Test
    void prochainJoueurEnPhaseDEnchereSauteLesJoueursAyantPasse() throws Exception {
        Game game = new Game(List.of(alice, bob, carol), 3);
        game.commencerJeu();
        game.jouerCoup(new CoupDTO(CoupType.PLACER_DISQUE, DisqueType.FLEUR, 1, 1, 1), ALICE);
        game.jouerCoup(new CoupDTO(CoupType.PLACER_DISQUE, DisqueType.FLEUR, 1, 1, 1), BOB);
        game.jouerCoup(new CoupDTO(CoupType.PLACER_DISQUE, DisqueType.FLEUR, 1, 1, 1), CAROL);
        game.jouerCoup(new CoupDTO(CoupType.ENCHERIR, null, 1, 1, 1), ALICE);
        game.jouerCoup(new CoupDTO(CoupType.ENCHERE_PASSE, null, 1, 1, 1), BOB);

        game.jouerCoup(new CoupDTO(CoupType.ENCHERIR, null, 1, 2, 1), CAROL);

        assertThat(game.getIdJoueurCourant()).isEqualTo(ALICE);
    }

    @Test
    void leChallengeCommenceQuandUnSeulJoueurNAPasPasse() throws Exception {
        Game game = new Game(List.of(alice, bob, carol), 3);
        game.commencerJeu();
        game.jouerCoup(new CoupDTO(CoupType.PLACER_DISQUE, DisqueType.FLEUR, 1, 1, 1), ALICE);
        game.jouerCoup(new CoupDTO(CoupType.PLACER_DISQUE, DisqueType.FLEUR, 1, 1, 1), BOB);
        game.jouerCoup(new CoupDTO(CoupType.PLACER_DISQUE, DisqueType.FLEUR, 1, 1, 1), CAROL);
        game.jouerCoup(new CoupDTO(CoupType.ENCHERIR, null, 1, 1, 1), ALICE);
        game.jouerCoup(new CoupDTO(CoupType.ENCHERE_PASSE, null, 1, 1, 1), BOB);

        game.jouerCoup(new CoupDTO(CoupType.ENCHERE_PASSE, null, 1, 1, 1), CAROL);

        assertThat(game.getTour().getPhase()).isEqualTo(Phase.REVELATION);
        assertThat(game.getIdJoueurCourant()).isEqualTo(ALICE);
    }

    @Test
    void appliquerResultatChallengeGagnePourLaPremiereFoisCommenceUnNouveauTour() throws Exception {
        Game game = new Game(List.of(alice, bob, carol), 3);
        game.commencerJeu();
        game.jouerCoup(new CoupDTO(CoupType.PLACER_DISQUE, DisqueType.FLEUR, 1, 1, 1), ALICE);
        game.jouerCoup(new CoupDTO(CoupType.PLACER_DISQUE, DisqueType.FLEUR, 1, 1, 1), BOB);
        game.jouerCoup(new CoupDTO(CoupType.PLACER_DISQUE, DisqueType.FLEUR, 1, 1, 1), CAROL);
        Tour ancienTour = game.getTour();

        game.appliquerResultatChallenge(true, -1, BOB);

        assertThat(bob.getNbVictoire()).isEqualTo(1);
        assertThat(game.getStatus()).isEqualTo(GameStatus.EN_COURS);
        assertThat(game.getTour()).isNotSameAs(ancienTour);
        assertThat(game.getTour().getPhase()).isEqualTo(Phase.PLACEMENT);
        assertThat(game.getIdJoueurCourant()).isEqualTo(BOB);
        assertThat(game.getListIdPlayerPasserEnchere()).isEmpty();
    }

    @Test
    void unNouveauTourRendLesDisquesDeLaPileAChaqueJoueur() throws Exception {
        Game game = new Game(List.of(alice, bob, carol), 3);
        game.commencerJeu();
        game.jouerCoup(new CoupDTO(CoupType.PLACER_DISQUE, DisqueType.FLEUR, 1, 1, 1), ALICE);
        game.jouerCoup(new CoupDTO(CoupType.PLACER_DISQUE, DisqueType.FLEUR, 1, 1, 1), BOB);
        game.jouerCoup(new CoupDTO(CoupType.PLACER_DISQUE, DisqueType.FLEUR, 1, 1, 1), CAROL);

        game.appliquerResultatChallenge(true, -1, ALICE);

        for (IJoueur joueur : game.getListeJoueurs()) {
            assertThat(joueur.getNbDisquePile()).isZero();
            assertThat(joueur.getNbDisquesMain()).isEqualTo(4);
        }
    }

    @Test
    void appliquerResultatChallengeGagnePourLaDeuxiemeFoisTermineLaPartie() throws Exception {
        Game game = new Game(List.of(alice, bob, carol), 3);
        game.commencerJeu();
        alice.ajouterVictoire();

        game.appliquerResultatChallenge(true, -1, ALICE);

        assertThat(game.getStatus()).isEqualTo(GameStatus.TERMINE);
        assertThat(game.getVainqueurId()).isEqualTo(ALICE);
    }

    @Test
    void appliquerResultatChallengePerduPasseEnFinDeChallenge() throws Exception {
        Game game = new Game(List.of(alice, bob, carol), 3);
        game.commencerJeu();
        game.jouerCoup(new CoupDTO(CoupType.PLACER_DISQUE, DisqueType.FLEUR, 1, 1, 1), ALICE);
        game.jouerCoup(new CoupDTO(CoupType.PLACER_DISQUE, DisqueType.FLEUR, 1, 1, 1), BOB);
        game.jouerCoup(new CoupDTO(CoupType.PLACER_DISQUE, DisqueType.FLEUR, 1, 1, 1), CAROL);
        long coupAvant = game.getCoupNumero();

        game.appliquerResultatChallenge(false, CAROL, ALICE);

        assertThat(game.getTour().getPhase()).isEqualTo(Phase.FIN_CHALLENGE);
        assertThat(game.getIdJoueurCourant()).isEqualTo(CAROL);
        assertThat(game.getCoupNumero()).isEqualTo(coupAvant + 1);
        assertThat(game.getdFinChallenge().getDisqueOwner()).isEqualTo(ALICE);
        assertThat(game.getdFinChallenge().getDisquePosition()).hasSize(4);
        assertThat(alice.getNbDisquePile()).isZero();
        assertThat(alice.getNbVictoire()).isZero();
    }

    @Test
    void finSuppressionDisqueCommenceUnNouveauTourAvecLeChallenger() throws Exception {
        Game game = new Game(List.of(alice, bob, carol), 3);
        game.commencerJeu();
        game.appliquerResultatChallenge(false, CAROL, ALICE);

        game.finSuppressionDisque();

        assertThat(game.getTour().getPhase()).isEqualTo(Phase.PLACEMENT);
        assertThat(game.getIdJoueurCourant()).isEqualTo(ALICE);
        assertThat(game.getdFinChallenge()).isNull();
    }

    @Test
    void unNouveauTourElimineLeJoueurSansDisqueEtCommenceAvecLeSuivant() throws Exception {
        Game game = new Game(List.of(alice, bob, carol), 3);
        game.commencerJeu();
        alice.supprimerDisque(DisqueType.FLEUR);
        alice.supprimerDisque(DisqueType.FLEUR);
        alice.supprimerDisque(DisqueType.FLEUR);
        alice.supprimerDisque(DisqueType.SKULL);

        game.appliquerResultatChallenge(true, -1, ALICE);

        assertThat(alice.estElimine()).isTrue();
        assertThat(game.getStatus()).isEqualTo(GameStatus.EN_COURS);
        assertThat(game.getIdJoueurCourant()).isEqualTo(BOB);
    }

    @Test
    void unNouveauTourRemetEnJeuUnJoueurEliminePendantLeTourQuiADesDisques() throws Exception {
        Game game = new Game(List.of(alice, bob, carol), 3);
        game.commencerJeu();
        carol.setElimine(true);

        game.appliquerResultatChallenge(true, -1, ALICE);

        assertThat(carol.estElimine()).isFalse();
    }

    @Test
    void unNouveauTourTermineLaPartieSIlNeResteQuUnJoueurAvecDesDisques() throws Exception {
        Game game = new Game(List.of(alice, bob, carol), 3);
        game.commencerJeu();
        bob.supprimerDisque(DisqueType.FLEUR);
        bob.supprimerDisque(DisqueType.FLEUR);
        bob.supprimerDisque(DisqueType.FLEUR);
        bob.supprimerDisque(DisqueType.SKULL);
        carol.supprimerDisque(DisqueType.FLEUR);
        carol.supprimerDisque(DisqueType.FLEUR);
        carol.supprimerDisque(DisqueType.FLEUR);
        carol.supprimerDisque(DisqueType.SKULL);

        game.appliquerResultatChallenge(true, -1, ALICE);

        assertThat(game.getStatus()).isEqualTo(GameStatus.TERMINE);
        assertThat(game.getVainqueurId()).isEqualTo(ALICE);
        assertThat(game.getTour()).isNull();
    }

    @Test
    void unNouveauTourTermineLaPartieSansVainqueurSiPlusPersonneNADisque() throws Exception {
        Game game = new Game(List.of(alice, bob, carol), 3);
        game.commencerJeu();
        alice.supprimerDisque(DisqueType.FLEUR);
        alice.supprimerDisque(DisqueType.FLEUR);
        alice.supprimerDisque(DisqueType.FLEUR);
        alice.supprimerDisque(DisqueType.SKULL);
        bob.supprimerDisque(DisqueType.FLEUR);
        bob.supprimerDisque(DisqueType.FLEUR);
        bob.supprimerDisque(DisqueType.FLEUR);
        bob.supprimerDisque(DisqueType.SKULL);
        carol.supprimerDisque(DisqueType.FLEUR);
        carol.supprimerDisque(DisqueType.FLEUR);
        carol.supprimerDisque(DisqueType.FLEUR);
        carol.supprimerDisque(DisqueType.SKULL);

        game.appliquerResultatChallenge(true, -1, ALICE);

        assertThat(game.getStatus()).isEqualTo(GameStatus.TERMINE);
        assertThat(game.getVainqueurId()).isEqualTo(-1);
    }

    @Test
    void finirJeuTermineLaPartieAvecLeVainqueur() {
        Game game = new Game(List.of(alice, bob, carol), 3);

        game.finirJeu(BOB);

        assertThat(game.getStatus()).isEqualTo(GameStatus.TERMINE);
        assertThat(game.getVainqueurId()).isEqualTo(BOB);
    }

    @Test
    void getJoueurParIdRetourneLeJoueurOuNull() {
        Game game = new Game(List.of(alice, bob, carol), 3);

        assertThat(game.getJoueurParId(BOB)).isSameAs(bob);
        assertThat(game.getJoueurParId(INCONNU)).isNull();
        assertThat(game.estJoueur(INCONNU)).isFalse();
    }

    @Test
    void getNbPlayerNonElimineNeCompteQueLesJoueursEnJeu() {
        Game game = new Game(List.of(alice, bob, carol), 3);
        bob.setElimine(true);

        assertThat(game.getNbPlayerNonElimine()).isEqualTo(2);
    }

    @Test
    void getEtatPourJoueurIdRefuseUnJoueurAbsentDeLaPartie() {
        Game game = new Game(List.of(alice, bob, carol), 3);

        assertThatExceptionOfType(JoueurNonDansPartieException.class)
                .isThrownBy(() -> game.getEtatPourJoueurId(INCONNU));
    }

    @Test
    void getEtatPourJoueurIdSansTourNADeNiPhaseNiEnchereNiVainqueur() {
        Game game = new Game(List.of(alice, bob, carol), 3);

        GameStateDTO etat = game.getEtatPourJoueurId(ALICE);

        assertThat(etat.status()).isEqualTo(GameStatus.EN_ATTENTE_DE_JOUEURS);
        assertThat(etat.statusCoup()).isNull();
        assertThat(etat.enchereEnCours()).isZero();
        assertThat(etat.vainqueurId()).isNull();
        assertThat(etat.dFinChallengeDTO()).isNull();
    }

    @Test
    void getEtatPourJoueurIdDonneSesDisquesEtLesAutresJoueursSansLui() throws Exception {
        Game game = new Game(List.of(alice, bob, carol), 3);
        game.commencerJeu();
        game.jouerCoup(new CoupDTO(CoupType.PLACER_DISQUE, DisqueType.SKULL, 1, 1, 1), ALICE);

        GameStateDTO etat = game.getEtatPourJoueurId(ALICE);

        assertThat(etat.statusCoup()).isEqualTo(Phase.PLACEMENT);
        assertThat(etat.idJoueurCourant()).isEqualTo(BOB);
        assertThat(etat.mesDisques().nbDisquesEnMain()).isEqualTo(3);
        assertThat(etat.mesDisques().possedeSkull()).isFalse();
        assertThat(etat.playerGames()).extracting(PlayerGameDTO::playerId).containsExactly(BOB, CAROL);
    }

    @Test
    void getEtatPourJoueurIdDonneLEnchereEnCours() throws Exception {
        Game game = new Game(List.of(alice, bob, carol), 3);
        game.commencerJeu();
        game.jouerCoup(new CoupDTO(CoupType.PLACER_DISQUE, DisqueType.FLEUR, 1, 1, 1), ALICE);
        game.jouerCoup(new CoupDTO(CoupType.PLACER_DISQUE, DisqueType.FLEUR, 1, 1, 1), BOB);
        game.jouerCoup(new CoupDTO(CoupType.PLACER_DISQUE, DisqueType.FLEUR, 1, 1, 1), CAROL);
        game.jouerCoup(new CoupDTO(CoupType.ENCHERIR, null, 1, 2, 1), ALICE);

        assertThat(game.getEtatPourJoueurId(BOB).enchereEnCours()).isEqualTo(2);
    }

    @Test
    void getEtatPourJoueurIdDonneLeVainqueurQuandLaPartieEstTerminee() {
        Game game = new Game(List.of(alice, bob, carol), 3);
        game.finirJeu(CAROL);

        assertThat(game.getEtatPourJoueurId(ALICE).vainqueurId()).isEqualTo(CAROL);
    }

    @Test
    void getDisquesDTORetourneNullPourUnJoueurAbsent() {
        Game game = new Game(List.of(alice, bob, carol), 3);

        assertThat(game.getDisquesDTO(INCONNU)).isNull();
    }

    @Test
    void getFinPartieDTONeGardeQueLesHumainsEtMarqueLeVainqueur() {
        Game game = new Game(List.of(alice, bob, new JoueurIA(IA, "ia")), 3);
        game.setIdSalon(5L);
        alice.ajouterVictoire();
        game.finirJeu(ALICE);

        FinPartieDTO fin = game.getFinPartieDTO();

        assertThat(fin.idSalon()).isEqualTo(5L);
        assertThat(fin.participants()).hasSize(2);
        assertThat(fin.participants().get(0).idJoueur()).isEqualTo((long) ALICE);
        assertThat(fin.participants().get(0).score()).isEqualTo(1);
        assertThat(fin.participants().get(0).tuilesRestantes()).isEqualTo(4);
        assertThat(fin.participants().get(0).vainqueur()).isTrue();
        assertThat(fin.participants().get(1).vainqueur()).isFalse();
    }

    @Test
    void quitterRemplaceLeJoueurParUneIAEtLeComptePerdant() throws Exception {
        Game game = new Game(List.of(alice, bob, carol), 3);
        game.setIdSalon(5L);
        game.commencerJeu();

        game.quitter(BOB);

        assertThat(game.getStatus()).isEqualTo(GameStatus.EN_COURS);
        assertThat(game.estJoueur(BOB)).isFalse();
        assertThat(game.getJoueurParId(BOB).estIA()).isTrue();
        assertThat(game.getFinPartieDTO().participants())
                .anyMatch(p -> p.idJoueur() == BOB && !p.vainqueur());
    }

    @Test
    void quitterTermineLaPartieQuandIlNeResteQueDesIA() throws Exception {
        Game game = new Game(List.of(alice, new JoueurIA(IA, "ia"), new JoueurIA(IA + 1, "ia2")), 3);
        game.commencerJeu();

        game.quitter(ALICE);

        assertThat(game.getStatus()).isEqualTo(GameStatus.TERMINE);
        assertThat(game.getVainqueurId()).isEqualTo(-1);
    }
}
