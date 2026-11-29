package fr.miage.skull.client;

import fr.miage.skull.client.api.ApiClient;
import fr.miage.skull.client.vue.ConnexionVue;
import fr.miage.skull.client.vue.PartieVue;
import fr.miage.skull.client.vue.TableauDeBordVue;
import javafx.application.Application;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * Client JavaFX du jeu Skull.
 * Chaque lancement est indépendant (sa propre session), on peut donc ouvrir
 * plusieurs fenêtres pour simuler plusieurs joueurs.
 */
public class SkullClientApp extends Application {

    private final ApiClient api = new ApiClient();
    private Stage stage;
    private PartieVue partieEnCours;

    @Override
    public void start(Stage stage) {
        this.stage = stage;
        stage.setMinWidth(820);
        stage.setMinHeight(560);
        afficherConnexion();
        stage.show();
    }

    public void afficherConnexion() {
        arreterPartie();
        api.deconnecter();
        changerVue(new ConnexionVue(this, api).getRacine(), "Skull - Connexion");
    }

    public void afficherTableauDeBord() {
        arreterPartie();
        changerVue(new TableauDeBordVue(this, api).getRacine(), "Skull - " + api.getSession().email());
    }

    /** Salle d'attente puis plateau : idGame est null tant que le salon n'est pas plein. */
    public void afficherPartie(long idSalon, Long idGame) {
        arreterPartie();
        partieEnCours = new PartieVue(this, api, idSalon, idGame);
        changerVue(partieEnCours.getRacine(), "Skull - " + api.getSession().email() + " - salon " + idSalon);
    }

    private void changerVue(Parent racine, String titre) {
        stage.setTitle(titre);
        if (stage.getScene() == null) {
            stage.setScene(new Scene(racine, 960, 640));
        } else {
            stage.getScene().setRoot(racine);
        }
    }

    private void arreterPartie() {
        if (partieEnCours != null) {
            partieEnCours.arreter();
            partieEnCours = null;
        }
    }

    @Override
    public void stop() {
        arreterPartie();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
