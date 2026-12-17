package fr.miage.skull.client.vue;

import com.fasterxml.jackson.databind.JsonNode;
import fr.miage.skull.client.api.ApiClient;
import fr.miage.skull.client.api.ApiException;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/**
 * Onglet Boutique (MarketService).
 * Pour débloquer une apparence, le joueur doit résoudre un calcul. Elle devient alors disponible pour tous.
 */
public class BoutiqueVue {

    private final ApiClient api;
    private final VBox racine = new VBox(10);

    // une carte par apparence
    private final FlowPane cartes = new FlowPane(12, 12);

    // la ligne du calcul, cachée tant qu'on n'achète rien
    private final Label calcul = new Label();
    private final TextField reponse = new TextField();
    private final HBox zoneCalcul = new HBox(10);

    private final Label message = new Label();

    // numéro de l'achat en cours, donné par le service
    private long idAchat;

    public BoutiqueVue(ApiClient api) {
        this.api = api;

        ScrollPane centre = new ScrollPane(cartes);
        centre.setFitToWidth(true);
        cartes.setPadding(new Insets(10));
        VBox.setVgrow(centre, Priority.ALWAYS);

        Button valider = new Button("Valider");
        valider.setOnAction(e -> valider());
        reponse.setOnAction(e -> valider()); // la touche Entrée valide aussi
        reponse.setPromptText("résultat");
        reponse.setPrefWidth(90);
        calcul.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");
        zoneCalcul.getChildren().addAll(calcul, reponse, valider);
        zoneCalcul.setAlignment(Pos.CENTER_LEFT);
        zoneCalcul.setVisible(false);

        Button rafraichir = new Button("Rafraîchir");
        rafraichir.setOnAction(e -> charger());

        racine.getChildren().addAll(centre, zoneCalcul, message, rafraichir);
        racine.setPadding(new Insets(10));
        charger();
    }

    /** Demande la liste des apparences au MarketService. */
    private void charger() {
        Ui.executer(api::apparences, this::afficherApparences, this::afficherErreur);
    }

    /** Affiche une carte pour chaque apparence reçue. */
    private void afficherApparences(JsonNode liste) {
        cartes.getChildren().clear();
        for (JsonNode apparence : liste) {
            cartes.getChildren().add(carte(apparence));
        }
    }

    /** Une carte : le nom, la culture, les 2 images et le statut (ou le bouton Acheter). */
    private VBox carte(JsonNode apparence) {
        Label nom = new Label(apparence.path("nom").asText());
        nom.setStyle("-fx-font-size: 14px; -fx-font-weight: bold;");
        Label culture = new Label(apparence.path("culture").asText());
        HBox images = new HBox(8, image(apparence.path("imageFleur").asText()),
                image(apparence.path("imageCrane").asText()));

        VBox carte = new VBox(6, nom, culture, images);
        if ("DISPONIBLE".equals(apparence.path("statut").asText())) {
            Label disponible = new Label("Disponible");
            Ui.info(disponible, "Disponible");
            carte.getChildren().add(disponible);
        } else {
            Button acheter = new Button("Acheter");
            acheter.setOnAction(e -> acheter(apparence.path("idApparence").asLong()));
            carte.getChildren().add(acheter);
        }
        carte.setPadding(new Insets(10));
        carte.setStyle("-fx-border-color: #bbbbbb; -fx-border-radius: 6;"
                + " -fx-background-radius: 6; -fx-background-color: white;");
        return carte;
    }

    /** Charge une image du MarketService. Le dernier true = en arrière-plan, pour ne pas bloquer la fenêtre. */
    private ImageView image(String nomFichier) {
        return new ImageView(new Image(api.urlImage(nomFichier), 90, 90, true, true, true));
    }

    /** Commence un achat : le service renvoie un calcul à résoudre, par exemple "7 x 8". */
    private void acheter(long idApparence) {
        Ui.executer(() -> api.commencerAchat(idApparence),
                achat -> {
                    idAchat = achat.path("idAchat").asLong();
                    calcul.setText(achat.path("operation").asText() + " = ?");
                    reponse.clear();
                    message.setText("");
                    zoneCalcul.setVisible(true);
                    reponse.requestFocus(); // le joueur peut taper tout de suite
                },
                this::afficherErreur);
    }

    /** Envoie la réponse. C'est le service qui dit si elle est juste, pas le client. */
    private void valider() {
        int resultat;
        try {
            resultat = Integer.parseInt(reponse.getText().trim());
        } catch (NumberFormatException e) {
            Ui.erreur(message, "Entrez un nombre");
            return;
        }
        Ui.executer(() -> api.validerAchat(idAchat, resultat),
                achat -> {
                    zoneCalcul.setVisible(false);
                    Ui.info(message, "Bravo, apparence débloquée pour tous les joueurs !");
                    charger(); // la carte passe à "Disponible"
                },
                e -> {
                    // 422 = mauvaise réponse : cet achat est terminé, il faut en recommencer un
                    if (e instanceof ApiException erreur && erreur.getStatut() == 422) {
                        zoneCalcul.setVisible(false);
                        Ui.erreur(message, "Mauvaise réponse, cliquez sur Acheter pour réessayer");
                    } else {
                        afficherErreur(e);
                    }
                });
    }

    private void afficherErreur(Exception e) {
        Ui.erreur(message, e.getMessage());
    }

    public Parent getRacine() {
        return racine;
    }
}