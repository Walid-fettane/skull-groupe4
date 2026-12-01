package fr.miage.skull.model.joueur;

import fr.miage.skull.DisqueDTO;
import fr.miage.skull.DisqueType;
import fr.miage.skull.model.Disque;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class JoueurTest {

    private static final int ALICE = 1;

    private final Joueur joueur = new Joueur(ALICE, "alice", 3L);

    @Test
    void unJoueurNeufATroisFleursEtUnSkullEnMain() {
        assertThat(joueur.getNbDisquesMain()).isEqualTo(4);
        assertThat(joueur.getNbDisqueMain()).isEqualTo(4);
        assertThat(joueur.getDisqueMain().getDisques()).extracting(Disque::getType)
                .containsExactlyInAnyOrder(DisqueType.FLEUR, DisqueType.FLEUR, DisqueType.FLEUR, DisqueType.SKULL);
        assertThat(joueur.getNbDisquePile()).isZero();
    }

    @Test
    void unJoueurNeufGardeSesInformationsEtNEstNiElimineNiIA() {
        assertThat(joueur.getId()).isEqualTo(ALICE);
        assertThat(joueur.getUsername()).isEqualTo("alice");
        assertThat(joueur.getskinId()).isEqualTo(3L);
        assertThat(joueur.estElimine()).isFalse();
        assertThat(joueur.estIA()).isFalse();
        assertThat(joueur.getNbVictoire()).isZero();
        assertThat(joueur.getRand()).isNotNull();
    }

    @Test
    void leConstructeurSansArgumentDonneAussiQuatreDisques() {
        Joueur vide = new Joueur();

        assertThat(vide.getId()).isZero();
        assertThat(vide.getUsername()).isNull();
        assertThat(vide.getNbDisquesMain()).isEqualTo(4);
    }

    @Test
    void placerDisqueDeplaceLeDisqueDeLaMainVersLaPile() {
        joueur.placerDisque(DisqueType.SKULL);

        assertThat(joueur.getNbDisquesMain()).isEqualTo(3);
        assertThat(joueur.getNbDisquePile()).isEqualTo(1);
        assertThat(joueur.possedeDisqueType(DisqueType.SKULL)).isFalse();
        assertThat(joueur.possedeDisqueType(DisqueType.FLEUR)).isTrue();
    }

    @Test
    void doitParierEstFauxTantQuIlResteDesDisquesEnMain() {
        assertThat(joueur.doitParier()).isFalse();
    }

    @Test
    void doitParierEstVraiQuandLaMainEstVide() {
        joueur.placerDisque(DisqueType.FLEUR);
        joueur.placerDisque(DisqueType.FLEUR);
        joueur.placerDisque(DisqueType.FLEUR);
        joueur.placerDisque(DisqueType.SKULL);

        assertThat(joueur.doitParier()).isTrue();
    }

    @Test
    void ajouterVictoireIncrementeLeNombreDeVictoires() {
        joueur.ajouterVictoire();
        joueur.ajouterVictoire();

        assertThat(joueur.getNbVictoire()).isEqualTo(2);
    }

    @Test
    void revelerDisqueRevelLeDernierDisquePose() {
        joueur.placerDisque(DisqueType.FLEUR);
        joueur.placerDisque(DisqueType.SKULL);

        assertThat(joueur.revelerDisque()).isEqualTo(DisqueType.SKULL);
        assertThat(joueur.getNbDisquesPilePasRevele()).isEqualTo(1);
        assertThat(joueur.getNbDisquePile()).isEqualTo(2);
    }

    @Test
    void revelerTouteSaPileSignaleUnSkull() {
        joueur.placerDisque(DisqueType.FLEUR);
        joueur.placerDisque(DisqueType.SKULL);

        assertThat(joueur.revelerTouteSaPile()).isTrue();
        assertThat(joueur.getNbDisquesPilePasRevele()).isZero();
    }

    @Test
    void revelerTouteSaPileSansSkullNeSignaleRien() {
        joueur.placerDisque(DisqueType.FLEUR);

        assertThat(joueur.revelerTouteSaPile()).isFalse();
    }

    @Test
    void recupererDisqueRemetLaPileEnMainFaceCachee() {
        joueur.placerDisque(DisqueType.FLEUR);
        joueur.placerDisque(DisqueType.SKULL);
        joueur.revelerTouteSaPile();

        joueur.recupererDisque();

        assertThat(joueur.getNbDisquePile()).isZero();
        assertThat(joueur.getNbDisquesMain()).isEqualTo(4);
        assertThat(joueur.getDisqueMain().getDisques()).noneMatch(Disque::estRevele);
    }

    @Test
    void supprimerDisqueEnleveLeDisqueDeLaMainSansEliminer() {
        joueur.supprimerDisque(DisqueType.SKULL);

        assertThat(joueur.getNbDisquesMain()).isEqualTo(3);
        assertThat(joueur.possedeDisqueType(DisqueType.SKULL)).isFalse();
        assertThat(joueur.estElimine()).isFalse();
    }

    @Test
    void supprimerLeDernierDisqueElimineLeJoueur() {
        joueur.supprimerDisque(DisqueType.FLEUR);
        joueur.supprimerDisque(DisqueType.FLEUR);
        joueur.supprimerDisque(DisqueType.FLEUR);

        joueur.supprimerDisque(DisqueType.SKULL);

        assertThat(joueur.estElimine()).isTrue();
    }

    @Test
    void supprimerLeDernierDisqueEnMainNEliminePasSIlResteUnePile() {
        joueur.placerDisque(DisqueType.FLEUR);
        joueur.supprimerDisque(DisqueType.FLEUR);
        joueur.supprimerDisque(DisqueType.FLEUR);

        joueur.supprimerDisque(DisqueType.SKULL);

        assertThat(joueur.getNbDisquesMain()).isZero();
        assertThat(joueur.estElimine()).isFalse();
    }

    @Test
    void setElimineEtResetEliminationChangentLEtatDuJoueur() {
        joueur.setElimine(true);
        assertThat(joueur.estElimine()).isTrue();

        joueur.resetElimination();
        assertThat(joueur.estElimine()).isFalse();
    }

    @Test
    void initialiserDisquesRedonneQuatreDisquesEtVideLaPile() {
        joueur.placerDisque(DisqueType.FLEUR);
        joueur.supprimerDisque(DisqueType.SKULL);

        joueur.initialiserDisques();

        assertThat(joueur.getNbDisquesMain()).isEqualTo(4);
        assertThat(joueur.getNbDisquePile()).isZero();
        assertThat(joueur.possedeDisqueType(DisqueType.SKULL)).isTrue();
    }

    @Test
    void getDisquesDTOCacheLeTypeDesDisquesNonRevelesEtMontreLesAutres() {
        joueur.placerDisque(DisqueType.SKULL);
        joueur.placerDisque(DisqueType.FLEUR);
        joueur.revelerDisque();

        List<DisqueDTO> disques = joueur.getDisquesDTO();

        assertThat(disques).containsExactly(
                new DisqueDTO(0, null, false),
                new DisqueDTO(1, DisqueType.FLEUR, true));
    }

    @Test
    void getDisquesDTOEstVideSansPile() {
        assertThat(joueur.getDisquesDTO()).isEmpty();
    }
}
