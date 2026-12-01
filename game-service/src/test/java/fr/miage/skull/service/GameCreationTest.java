package fr.miage.skull.service;

import fr.miage.skull.GameStatus;
import fr.miage.skull.exception.ConfigurationPartieInvalideException;
import fr.miage.skull.model.Game;
import fr.miage.skull.model.joueur.IJoueur;
import fr.miage.skull.model.joueur.Joueur;
import fr.miage.skull.model.joueur.JoueurIA;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

class GameCreationTest {

    private static final int ALICE = 1;
    private static final int ID_PREMIERE_IA = 1000000;

    private final GameCreation gameCreation = new GameCreation();
    private final IJoueur alice = new Joueur(ALICE, "alice", 3L);

    @Test
    void createPlayerCreeUnJoueurHumainAvecSesInformations() {
        IJoueur joueur = gameCreation.createPlayer(ALICE, "alice", 3L);

        assertThat(joueur).isInstanceOf(Joueur.class);
        assertThat(joueur.getId()).isEqualTo(ALICE);
        assertThat(joueur.getUsername()).isEqualTo("alice");
        assertThat(joueur.getskinId()).isEqualTo(3L);
        assertThat(joueur.estIA()).isFalse();
    }

    @Test
    void createIACreeUneIAAvecUnIdentifiantHorsDeLaPlageDesJoueurs() {
        IJoueur ia = gameCreation.createIA();

        assertThat(ia).isInstanceOf(JoueurIA.class);
        assertThat(ia.estIA()).isTrue();
        assertThat(ia.getId()).isEqualTo(ID_PREMIERE_IA + 1);
        assertThat(ia.getUsername()).isEqualTo("IA 1");
    }

    @Test
    void createIADonneUnIdentifiantDifferentAChaqueIA() {
        IJoueur premiere = gameCreation.createIA();
        IJoueur deuxieme = gameCreation.createIA();

        assertThat(deuxieme.getId()).isEqualTo(premiere.getId() + 1);
        assertThat(deuxieme.getUsername()).isEqualTo("IA 2");
    }

    @Test
    void createGameMetLeCreateurEnPremierPuisLesIA() throws Exception {
        Game game = gameCreation.createGame(alice, 4, 2);

        assertThat(game.getListeJoueurs()).hasSize(3);
        assertThat(game.getListeJoueurs().getFirst()).isSameAs(alice);
        assertThat(game.getListeJoueurs().subList(1, 3)).allMatch(IJoueur::estIA);
        assertThat(game.getStatus()).isEqualTo(GameStatus.EN_ATTENTE_DE_JOUEURS);
        assertThat(game.estComplete()).isFalse();
    }

    @Test
    void createGameSansIANeContientQueLeCreateur() throws Exception {
        Game game = gameCreation.createGame(alice, 3, 0);

        assertThat(game.getListeJoueurs()).containsExactly(alice);
    }

    @Test
    void createGameAvecLeNombreMaximalDIAEstComplete() throws Exception {
        Game game = gameCreation.createGame(alice, 6, 5);

        assertThat(game.getListeJoueurs()).hasSize(6);
        assertThat(game.estComplete()).isTrue();
    }

    @Test
    void createGameAccepteLesLimitesDeTroisEtSixJoueurs() {
        assertThatCode(() -> gameCreation.createGame(alice, 3, 0)).doesNotThrowAnyException();
        assertThatCode(() -> gameCreation.createGame(alice, 6, 0)).doesNotThrowAnyException();
    }

    @Test
    void createGameRefuseMoinsDeTroisJoueurs() {
        assertThatExceptionOfType(ConfigurationPartieInvalideException.class)
                .isThrownBy(() -> gameCreation.createGame(alice, 2, 0));
    }

    @Test
    void createGameRefusePlusDeSixJoueurs() {
        assertThatExceptionOfType(ConfigurationPartieInvalideException.class)
                .isThrownBy(() -> gameCreation.createGame(alice, 7, 0));
    }

    @Test
    void createGameRefuseUnNombreDIANegatif() {
        assertThatExceptionOfType(ConfigurationPartieInvalideException.class)
                .isThrownBy(() -> gameCreation.createGame(alice, 4, -1));
    }

    @Test
    void createGameRefuseAutantDIAQueDePlaces() {
        assertThatExceptionOfType(ConfigurationPartieInvalideException.class)
                .isThrownBy(() -> gameCreation.createGame(alice, 4, 4));
    }
}
