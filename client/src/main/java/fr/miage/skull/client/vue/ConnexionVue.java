package fr.miage.skull.client.vue;

import fr.miage.skull.client.SkullClientApp;
import fr.miage.skull.client.api.ApiClient;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

/** Écran de connexion et d'inscription (PlayerService). */
public class ConnexionVue {

    private final VBox racine = new VBox(12);

    public ConnexionVue(SkullClientApp app, ApiClient api) {
        Label titre = new Label("Skull");
        titre.setStyle("-fx-font-size: 32px; -fx-font-weight: bold;");

        TextField email = new TextField();
        email.setPromptText("Email");
        email.setMaxWidth(280);
        PasswordField motDePasse = new PasswordField();
        motDePasse.setPromptText("Mot de passe");
        motDePasse.setMaxWidth(280);

        Button connexion = new Button("Se connecter");
        connexion.setDefaultButton(true);
        Button inscription = new Button("Créer un compte");
        Label message = new Label();

        connexion.setOnAction(e -> {
            if (!champsRemplis(email, motDePasse, message)) {
                return;
            }
            Ui.info(message, "Connexion...");
            Ui.executer(() -> api.connecter(email.getText().trim(), motDePasse.getText()),
                    session -> app.afficherTableauDeBord(),
                    ex -> Ui.erreur(message, ex.getMessage()));
        });

        inscription.setOnAction(e -> {
            if (!champsRemplis(email, motDePasse, message)) {
                return;
            }
            Ui.executer(() -> {
                        api.inscrire(email.getText().trim(), motDePasse.getText());
                        return null;
                    },
                    ok -> Ui.info(message, "Compte créé, vous pouvez vous connecter."),
                    ex -> Ui.erreur(message, ex.getMessage()));
        });

        HBox boutons = new HBox(10, connexion, inscription);
        boutons.setAlignment(Pos.CENTER);
        racine.getChildren().addAll(titre, email, motDePasse, boutons, message);
        racine.setAlignment(Pos.CENTER);
        racine.setPadding(new Insets(40));
    }

    private boolean champsRemplis(TextField email, PasswordField motDePasse, Label message) {
        if (email.getText().isBlank() || motDePasse.getText().isBlank()) {
            Ui.erreur(message, "Email et mot de passe obligatoires");
            return false;
        }
        return true;
    }

    public Parent getRacine() {
        return racine;
    }
}