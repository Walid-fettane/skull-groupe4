package fr.miage.skull.client;

import fr.miage.skull.client.api.ApiClient;
import fr.miage.skull.client.vue.ConnexionVue;
import fr.miage.skull.client.vue.PartieVue;
import fr.miage.skull.client.vue.TableauDeBordVue;
import javafx.application.Application;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.stage.Stage;

/**
 * Client JavaFX du jeu Skull.
 * Chaque lancement est indépendant (sa propre session), on peut donc ouvrir
 * plusieurs fenêtres pour simuler plusieurs joueurs.
 */
public class SkullClientApp extends Application {

    // un seul ApiClient pour toute l'appli : il garde la session du joueur connecté
    private final ApiClient api = new ApiClient();
    // la fenêtre principale
    private Stage stage;
    // l'écran de jeu ouvert, pour pouvoir arrêter son polling quand on le quitte
    private PartieVue partieEnCours;

    /** Appelée par JavaFX au démarrage : prépare la fenêtre et affiche la connexion. */
    @Override
    public void start(Stage stage) {
        this.stage = stage;
        stage.setMinWidth(820);
        stage.setMinHeight(560);
        // le petit crâne dans la barre de titre et la barre des tâches
        stage.getIcons().add(new Image("/crane-classique.png"));
        afficherConnexion();
        stage.show();
    }

    /** Écran de connexion (on oublie aussi le jeton du joueur précédent). */
    public void afficherConnexion() {
        arreterPartie();
        api.deconnecter();
        changerVue(new ConnexionVue(this, api).getRacine(), "Skull - Connexion");
    }

    /** Tableau de bord : salons, historique, classement, boutique et administration. */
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

    /** Change le contenu de la fenêtre et son titre. */
    private void changerVue(Parent racine, String titre) {
        stage.setTitle(titre);
        if (stage.getScene() == null) {
            // premier écran : on crée la scène une seule fois
            Scene scene = new Scene(racine, 960, 640);
            // toutes les couleurs sont dans src/main/resources/style.css
            scene.getStylesheets().add("/style.css");
            stage.setScene(scene);
        } else {
            // écrans suivants : on remplace juste le contenu, le style reste appliqué
            stage.getScene().setRoot(racine);
        }
    }

    /** Arrête l'écran de jeu s'il y en a un, sinon il continuerait d'interroger le serveur. */
    private void arreterPartie() {
        if (partieEnCours != null) {
            partieEnCours.arreter();
            partieEnCours = null;
        }
    }

    /** Appelée par JavaFX quand on ferme la fenêtre. */
    @Override
    public void stop() {
        arreterPartie();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
