package fr.miage.skull.model.joueur;

import fr.miage.skull.CoupDTO;
import fr.miage.skull.CoupType;
import fr.miage.skull.DisqueType;
import fr.miage.skull.Phase;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

class JoueurIATest {

    private static final int IA = 1000001;
    private static final int BOB = 2;
    private static final int CAROL = 3;

    private final JoueurIA ia = new JoueurIA(IA, "IA 1");

    @Test
    void uneIAEstUneIAAvecQuatreDisques() {
        assertThat(ia.estIA()).isTrue();
        assertThat(ia.getId()).isEqualTo(IA);
        assertThat(ia.getUsername()).isEqualTo("IA 1");
        assertThat(ia.getNbDisquesMain()).isEqualTo(4);
    }

    @Test
    void enPlacementSansPileLIAPoseUnDisque() {
        CoupDTO coup = ia.genererCoup(Phase.PLACEMENT, 0, Map.of());

        assertThat(coup.coupType()).isEqualTo(CoupType.PLACER_DISQUE);
        assertThat(coup.disqueType()).isIn(DisqueType.FLEUR, DisqueType.SKULL);
    }

    @Test
    void enPlacementSansSkullEnMainLIAPoseUneFleur() {
        ia.supprimerDisque(DisqueType.SKULL);

        CoupDTO coup = ia.genererCoup(Phase.PLACEMENT, 0, Map.of());

        assertThat(coup.coupType()).isEqualTo(CoupType.PLACER_DISQUE);
        assertThat(coup.disqueType()).isEqualTo(DisqueType.FLEUR);
    }

    @Test
    void enPlacementAvecLaMainVideLIAEncheritSaPile() {
        ia.placerDisque(DisqueType.FLEUR);
        ia.placerDisque(DisqueType.FLEUR);
        ia.placerDisque(DisqueType.FLEUR);
        ia.placerDisque(DisqueType.SKULL);

        CoupDTO coup = ia.genererCoup(Phase.PLACEMENT, 0, Map.of());

        assertThat(coup.coupType()).isEqualTo(CoupType.ENCHERIR);
        assertThat(coup.encherirNb()).isEqualTo(4);
    }

    @Test
    void enPlacementAvecUnePileLIAPoseOuEncheritSaPile() {
        ia.placerDisque(DisqueType.FLEUR);

        CoupDTO coup = ia.genererCoup(Phase.PLACEMENT, 0, Map.of());

        assertThat(coup.coupType()).isIn(CoupType.PLACER_DISQUE, CoupType.ENCHERIR);
        if (coup.coupType() == CoupType.ENCHERIR) {
            assertThat(coup.encherirNb()).isEqualTo(1);
        }
    }

    @Test
    void enEnchereSansPileLIAPasse() {
        CoupDTO coup = ia.genererCoup(Phase.ENCHERE, 1, Map.of(IA, 0L, BOB, 3L));

        assertThat(coup.coupType()).isEqualTo(CoupType.ENCHERE_PASSE);
    }

    @Test
    void enEnchereLIAPasseSiElleNePeutPasSurencherir() {
        ia.placerDisque(DisqueType.FLEUR);

        CoupDTO coup = ia.genererCoup(Phase.ENCHERE, 2, Map.of(IA, 1L, BOB, 1L));

        assertThat(coup.coupType()).isEqualTo(CoupType.ENCHERE_PASSE);
    }

    @Test
    void enEnchereAvecUnSkullLIASurencheritDeUnOuPasse() {
        ia.placerDisque(DisqueType.SKULL);

        CoupDTO coup = ia.genererCoup(Phase.ENCHERE, 1, Map.of(IA, 1L, BOB, 2L));

        assertThat(coup.coupType()).isIn(CoupType.ENCHERIR, CoupType.ENCHERE_PASSE);
        if (coup.coupType() == CoupType.ENCHERIR) {
            assertThat(coup.encherirNb()).isEqualTo(2);
        }
    }

    @Test
    void enEnchereSansSkullLIASurencheritDeUnOuPasse() {
        ia.placerDisque(DisqueType.FLEUR);

        CoupDTO coup = ia.genererCoup(Phase.ENCHERE, 1, Map.of(IA, 1L, BOB, 2L));

        assertThat(coup.coupType()).isIn(CoupType.ENCHERIR, CoupType.ENCHERE_PASSE);
        if (coup.coupType() == CoupType.ENCHERIR) {
            assertThat(coup.encherirNb()).isEqualTo(2);
        }
    }

    @Test
    void enRevelationLIARevelDAbordSaProprePile() {
        ia.placerDisque(DisqueType.FLEUR);

        CoupDTO coup = ia.genererCoup(Phase.REVELATION, 1, Map.of(IA, 1L, BOB, 2L));

        assertThat(coup.coupType()).isEqualTo(CoupType.REVELER);
        assertThat(coup.revelerPlayerId()).isEqualTo(IA);
    }

    @Test
    void enRevelationApresSaPileLIARevelUnJoueurQuiADesDisquesCaches() {
        ia.placerDisque(DisqueType.FLEUR);
        ia.revelerTouteSaPile();

        CoupDTO coup = ia.genererCoup(Phase.REVELATION, 2, Map.of(IA, 0L, BOB, 2L, CAROL, 0L));

        assertThat(coup.coupType()).isEqualTo(CoupType.REVELER);
        assertThat(coup.revelerPlayerId()).isEqualTo(BOB);
    }

    @Test
    void enRevelationSansCiblePossibleLIANePeutPasJouer() {
        ia.placerDisque(DisqueType.FLEUR);
        ia.revelerTouteSaPile();

        assertThatExceptionOfType(IllegalArgumentException.class)
                .isThrownBy(() -> ia.genererCoup(Phase.REVELATION, 2, Map.of(IA, 0L, BOB, 0L)));
    }

    @Test
    void enFinDeChallengeLIAChoisitLePremierDisque() {
        CoupDTO coup = ia.genererCoup(Phase.FIN_CHALLENGE, 0, Map.of());

        assertThat(coup.coupType()).isEqualTo(CoupType.CHOIX_DISQUE_A_ENLEVER);
        assertThat(coup.slotDisque()).isEqualTo(1);
    }

    @Test
    void enEnchereAvecDesFleursLIASurencheritEnviron70PourcentDuTemps() {
        ia.placerDisque(DisqueType.FLEUR);

        assertThat(pourcentageSurenchere()).isBetween(65.0, 75.0);
    }

    @Test
    void enEnchereAvecUnSkullLIASurencheritEnviron20PourcentDuTemps() {
        ia.placerDisque(DisqueType.SKULL);

        assertThat(pourcentageSurenchere()).isBetween(15.0, 25.0);
    }

    private double pourcentageSurenchere() {
        int essais = 10_000;
        int surencheres = 0;
        for (int i = 0; i < essais; i++) {
            CoupDTO coup = ia.genererCoup(Phase.ENCHERE, 1, Map.of(IA, 1L, BOB, 2L));
            if (coup.coupType() == CoupType.ENCHERIR) {
                surencheres++;
            }
        }
        return surencheres * 100.0 / essais;
    }
}
