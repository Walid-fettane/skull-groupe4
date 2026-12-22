package fr.miage.skull.client.vues;

import fr.miage.skull.client.controleur.ConnexionControleur;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

public class ConnexionVue extends BorderPane {

    private ConnexionControleur controleur;

    private final TextField email = new TextField();
    private final PasswordField motDePasse = new PasswordField();
    private final Label message = new Label();

    public ConnexionVue() {
        initUI();
    }

    public void setControleur(ConnexionControleur controleur) {
        this.controleur = controleur;
    }

    private void initUI() {
        Label titre = new Label("Skull");
        titre.getStyleClass().add("titre-jeu");

        HBox disques = new HBox(16, disque("/fleur-classique.png"), disque("/crane-classique.png"));
        disques.setAlignment(Pos.CENTER);

        email.setPromptText("Email");
        email.setMaxWidth(280);
        motDePasse.setPromptText("Mot de passe");
        motDePasse.setMaxWidth(280);

        Button connexion = new Button("Se connecter");
        connexion.setDefaultButton(true);
        connexion.setOnAction(e -> controleur.connecter(email.getText(), motDePasse.getText()));

        Button inscription = new Button("Créer un compte");
        inscription.setOnAction(e -> controleur.inscrire(email.getText(), motDePasse.getText()));

        HBox boutons = new HBox(10, connexion, inscription);
        boutons.setAlignment(Pos.CENTER);

        VBox centre = new VBox(12, disques, titre, email, motDePasse, boutons, message);
        centre.setAlignment(Pos.CENTER);
        centre.setPadding(new Insets(40));
        setCenter(centre);
    }

    public void afficherInfo(String texte) {
        Platform.runLater(() -> {
            message.setStyle("-fx-text-fill: -couleur-info;");
            message.setText(texte);
        });
    }

    public void afficherErreur(String texte) {
        Platform.runLater(() -> {
            message.setStyle("-fx-text-fill: -couleur-erreur;");
            message.setText(texte);
        });
    }

    private ImageView disque(String fichier) {
        return new ImageView(new Image(fichier, 120, 120, true, true));
    }
}
