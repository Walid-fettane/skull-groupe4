package fr.miage.skull.client;

import fr.miage.skull.client.controleur.ConnexionControleur;
import fr.miage.skull.client.modele.Session;
import fr.miage.skull.client.modele.SessionModele;
import fr.miage.skull.client.proxy.PlayerProxy;
import fr.miage.skull.client.vues.ConnexionVue;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class App extends Application {

    private Stage stage;
    private SessionModele sessionModele;
    private PlayerProxy playerProxy;

    @Override
    public void start(Stage stage) {
        this.stage = stage;
        playerProxy = new PlayerProxy(adresse("skull.player.url", "SKULL_PLAYER_URL", "http://localhost:8081"));
        sessionModele = new SessionModele();
        sessionModele.addPropertyChangeListener(evt -> Platform.runLater(this::afficherEcranCourant));

        stage.setMinWidth(820);
        stage.setMinHeight(560);
        stage.getIcons().add(new Image("/crane-classique.png"));
        afficherConnexion();
        stage.show();
    }

    private void afficherEcranCourant() {
        if (sessionModele.getSession() == null) {
            afficherConnexion();
        } else {
            afficherAccueil();
        }
    }

    private void afficherConnexion() {
        ConnexionVue vue = new ConnexionVue();
        new ConnexionControleur(sessionModele, playerProxy, vue);
        changerVue(vue, "Skull - Connexion");
    }

    private void afficherAccueil() {
        Session session = sessionModele.getSession();
        Label texte = new Label("Connecté : " + session.email() + " (id " + session.idJoueur() + ")"
                + (session.admin() ? " - administrateur" : ""));
        Button deconnexion = new Button("Déconnexion");
        deconnexion.setOnAction(e -> sessionModele.deconnecter());
        VBox accueil = new VBox(12, texte, deconnexion);
        accueil.setAlignment(Pos.CENTER);
        changerVue(accueil, "Skull - " + session.email());
    }

    private void changerVue(Parent racine, String titre) {
        stage.setTitle(titre);
        if (stage.getScene() == null) {
            Scene scene = new Scene(racine, 960, 640);
            scene.getStylesheets().add("/style.css");
            stage.setScene(scene);
        } else {
            stage.getScene().setRoot(racine);
        }
    }

    private static String adresse(String propriete, String variable, String parDefaut) {
        String valeur = System.getProperty(propriete);
        if (valeur == null || valeur.isBlank()) {
            valeur = System.getenv(variable);
        }
        return valeur == null || valeur.isBlank() ? parDefaut : valeur;
    }

    public static void main(String[] args) {
        launch(args);
    }
}
