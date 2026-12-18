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
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

/** Écran de connexion et d'inscription (PlayerService). */
public class ConnexionVue {

    // VBox : les éléments sont rangés de haut en bas, avec 12 pixels d'écart
    private final VBox racine = new VBox(12);

    public ConnexionVue(SkullClientApp app, ApiClient api) {
        Label titre = new Label("Skull");
        titre.getStyleClass().add("titre-jeu"); // le style est dans style.css

        // les deux disques du jeu : la fleur et le crâne
        HBox disques = new HBox(16, disque("/fleur-classique.png"), disque("/crane-classique.png"));
        disques.setAlignment(Pos.CENTER);

        // les deux champs de saisie
        TextField email = new TextField();
        email.setPromptText("Email");
        email.setMaxWidth(280);
        PasswordField motDePasse = new PasswordField();
        motDePasse.setPromptText("Mot de passe");
        motDePasse.setMaxWidth(280);

        Button connexion = new Button("Se connecter");
        connexion.setDefaultButton(true); // la touche Entrée clique sur ce bouton
        Button inscription = new Button("Créer un compte");
        Label message = new Label(); // affiche les infos et les erreurs

        // clic sur "Se connecter"
        connexion.setOnAction(e -> {
            if (!champsRemplis(email, motDePasse, message)) {
                return;
            }
            Ui.info(message, "Connexion...");
            // si ça marche on va au tableau de bord, sinon on affiche l'erreur
            Ui.executer(() -> api.connecter(email.getText().trim(), motDePasse.getText()),
                    session -> app.afficherTableauDeBord(),
                    ex -> Ui.erreur(message, ex.getMessage()));
        });

        // clic sur "Créer un compte"
        inscription.setOnAction(e -> {
            if (!champsRemplis(email, motDePasse, message)) {
                return;
            }
            // on vérifie la forme de l'email : du texte, un @, puis du texte, sans espace
            if (!email.getText().trim().matches("[^@\\s]+@[^@\\s]+")) {
                Ui.erreur(message, "L'email n'est pas valide (exemple : nom@domaine.fr)");
                return; // on s'arrête ici, rien n'est envoyé au serveur
            }
            // tout est bon : on demande au PlayerService de créer le compte
            Ui.executer(() -> {
                        api.inscrire(email.getText().trim(), motDePasse.getText());
                        return null;
                    },
                    ok -> Ui.info(message, "Compte créé, vous pouvez vous connecter."),
                    ex -> Ui.erreur(message, ex.getMessage()));
        });

        // on place tout dans la page, centré
        HBox boutons = new HBox(10, connexion, inscription);
        boutons.setAlignment(Pos.CENTER);
        racine.getChildren().addAll(disques, titre, email, motDePasse, boutons, message);
        racine.setAlignment(Pos.CENTER);
        racine.setPadding(new Insets(40));
    }

    /** Charge une image du dossier resources, en 120 x 120 pixels. */
    private ImageView disque(String fichier) {
        return new ImageView(new Image(fichier, 120, 120, true, true));
    }

    /** Vérifie que les deux champs sont remplis, sinon affiche une erreur. */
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